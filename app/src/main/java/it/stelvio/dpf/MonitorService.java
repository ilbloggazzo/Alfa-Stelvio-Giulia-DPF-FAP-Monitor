package it.stelvio.dpf;
import android.app.*;
import android.bluetooth.*;
import android.bluetooth.le.*;
import android.content.*;
import android.os.*;
import androidx.car.app.connection.CarConnection;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.Observer;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.text.DateFormat;
import java.util.*;
import java.util.concurrent.*;

public class MonitorService extends Service {
    static final String PREF="monitor", STOP="it.stelvio.dpf.STOP";
    
    static volatile boolean alive=false;
    private volatile boolean running=false;
    private volatile String origin="Riavvio servizio";
    private volatile ElmTransport socket;
    private Thread worker;
    private volatile long commandSince=0;
    private volatile ElmTransport commandSocket;
    private long lastFailureNotice=0;
    private synchronized void logAlert(String title,String detail){
        String eventKey=AlertEvents.key(title);
        if("alert_start".equals(eventKey)||"alert_end".equals(eventKey))
            ConnectionLog.add(prefs,eventKey+" · "+AppLanguage.tr(prefs,title)+" · "+detail);
        String row=ConnectionLog.date(System.currentTimeMillis())+" · "+title+" · "+detail;prefs.edit().putString("alert_log",AlertEvents.append(prefs.getString("alert_log",""),row,80)).apply();}
    private String lastMonitorBody="";
    private final MonitorPresence presence=new MonitorPresence();
    private final Runnable expireNotice=this::refreshMonitorNotice;
    private int foregroundId;
    static volatile boolean vehicleSession;
    static void ensureWaitingChannel(NotificationManager manager,SharedPreferences p){
        NotificationChannel wait=new NotificationChannel(MonitorPresence.WAIT,
            AppLanguage.tr(p,"Notifica di attesa OBD"),NotificationManager.IMPORTANCE_LOW);
        wait.setShowBadge(false);
        manager.createNotificationChannel(wait);
    }
    private void foreground(int id,Notification n){
        if(Build.VERSION.SDK_INT>=29)startForeground(id,n,android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE);
        else startForeground(id,n);
        foregroundId=id;
    }
    private synchronized void enteredVehicle(){
        if(!running)return;
        main.removeCallbacks(expireNotice);
        presence.connected();
        vehicleSession=true;
    }
    private synchronized void leftVehicle(){
        if(!running)return;
        presence.lost(SystemClock.elapsedRealtime());
        main.removeCallbacks(expireNotice);
        main.postDelayed(expireNotice,MonitorPresence.GRACE_MS);
    }
    private final Runnable watchdog=new Runnable(){public void run(){if(!running)return;ElmTransport stuck=commandSocket;if(stuck!=null&&ProStats.stalled(commandSince,SystemClock.elapsedRealtime())){ConnectionLog.add(prefs,"Watchdog: chiusura trasporto bloccato");stuck.close();}refreshMonitorNotice();main.postDelayed(this,5000);}};
    
    private PowerManager.WakeLock wake;
    private SharedPreferences prefs;
    private NotificationManager nm;
    private AlertOutput outputs;
    private LiveData<Integer> carType; private Observer<Integer> carObserver;
    private final Object retryLock=new Object(); private boolean retryNow;
    private final Regen regen=new Regen();
    private final CycleStats cycle=new CycleStats();
    private ParkingTracker parking;
    void parkingVoice(String model){
        if(outputs!=null&&prefs.getBoolean("park_voice",false))
            outputs.play(String.format(AppLanguage.locale(prefs),AppLanguage.tr(prefs,"Posizione della %s salvata"),model),false,true,false,message->{});
    }
    private final Handler main=new Handler(Looper.getMainLooper());
    @Override public void onCreate(){super.onCreate();prefs=getSharedPreferences(PREF,0);nm=getSystemService(NotificationManager.class);
        ensureWaitingChannel(nm,prefs);
        nm.createNotificationChannel(new NotificationChannel("monitor",AppLanguage.tr(prefs,"Monitoraggio OBD"),NotificationManager.IMPORTANCE_LOW));
        nm.createNotificationChannel(new NotificationChannel("connection_info",AppLanguage.tr(prefs,"Connessione automatica Vgate"),NotificationManager.IMPORTANCE_DEFAULT));
        AlertChannel.ensure(nm,prefs);outputs=new AlertOutput(this);parking=new ParkingTracker(this,prefs);
        carType=new CarConnection(this).getType();carObserver=type->{boolean projected=type!=null&&type==CarConnection.CONNECTION_TYPE_PROJECTION;boolean before=prefs.getBoolean("car_projected",false);prefs.edit().putBoolean("car_projected",projected).apply();if(projected&&!before&&prefs.getBoolean("auto",false)){synchronized(retryLock){retryNow=true;retryLock.notifyAll();}}};
        carType.observeForever(carObserver);
        wake=getSystemService(PowerManager.class).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK,"stelvio:monitor");wake.setReferenceCounted(false);
    }
    Notification notification(String channel,String title,String body,boolean ongoing){
        PendingIntent open=PendingIntent.getActivity(this,0,new Intent(this,MainActivity.class),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
        Notification.Builder b=new Notification.Builder(this,channel).setLocalOnly(AlertChannel.phoneOnly(prefs)).setSmallIcon(R.drawable.ic_dpf).setContentTitle(AppLanguage.tr(prefs,NoticeText.title(title))).setContentText(AppLanguage.tr(prefs,NoticeText.body(title,body))).setStyle(new Notification.BigTextStyle().bigText(AppLanguage.tr(prefs,NoticeText.body(title,body)))).setContentIntent(open).setOngoing(ongoing).setOnlyAlertOnce(ongoing);
        if(ongoing){PendingIntent stop=PendingIntent.getService(this,1,new Intent(this,MonitorService.class).setAction(STOP),PendingIntent.FLAG_IMMUTABLE);b.addAction(new Notification.Action.Builder(null,AppLanguage.tr(prefs,"Interrompi"),stop).build());}else b.setAutoCancel(true);
        return b.build();
    }
    @Override public int onStartCommand(Intent intent,int flags,int id){
        if(intent!=null && STOP.equals(intent.getAction())){prefs.edit().putBoolean("auto",false).putBoolean("armed",false).apply();running=false;close();stopSelf();return START_NOT_STICKY;}
        if(running){if(intent!=null&&"Presenza Vgate".equals(intent.getStringExtra("origin"))){synchronized(retryLock){retryNow=true;retryLock.notifyAll();}}return START_STICKY;}
        origin=intent==null?"Riavvio servizio":intent.getStringExtra("origin");if(origin==null)origin="Avvio servizio";
        String addr=prefs.getString("address","");if(addr.isEmpty()||!prefs.getBoolean("armed",false)){stopSelf();return START_NOT_STICKY;}
        Notification initial=notification(MonitorPresence.WAIT,"Connessione OBD","Connessione all’interfaccia OBD in corso.",true);
        foreground(MonitorPresence.WAIT_ID,initial);
        running=true;alive=true;prefs.edit().remove("dtc_request").putBoolean("dtc_busy",false).putString("dtc_status","Nessuna operazione in corso · avvia una nuova scansione").remove("session_summary").putInt("quality_good",0).putInt("quality_bad",0).apply();ConnectionLog.add(prefs,"Servizio avviato: "+origin);status("Connessione in corso",false);
        worker=new Thread(()->loop(addr),"elm-worker");worker.start();main.postDelayed(watchdog,5000);return START_STICKY;
    }
    private void status(String s,boolean connected){status(s,connected,false);}
    private void status(String s,boolean connected,boolean keepDiagnosticLink){status(s,connected,keepDiagnosticLink,false);}
    private void status(String s,boolean connected,boolean keepDiagnosticLink,boolean firstMiss){
        if(!running)return;
        SharedPreferences.Editor ed=prefs.edit().putString("status",s).putBoolean("running",true).putBoolean("connected",connected).putLong("heartbeat",System.currentTimeMillis());
        if(connected && !prefs.contains("display_session"))
            ed.putString("display_profile",ExtraSensors.tankProfile(prefs.getAll())).putLong("display_session",prefs.getLong("last_connection",0));
        if(!connected&&!firstMiss)ed.remove("display_profile").remove("display_session");
        if(firstMiss)ed.putLong("aa_first_miss",System.currentTimeMillis());
        else ed.remove("aa_first_miss");
        if(!connected){
            ed.remove("oil_can_request").putBoolean("oil_can_busy",false).putBoolean("adblue_live",false)
                .remove("updated").remove("metrics_updated").remove("pressure_updated").remove("km_time").remove("clog_updated");
            // Keep the real timestamps over one failed poll only. Disconnected views still hide them.
            if(!firstMiss)ed.remove("volts_time").remove("soc_time").remove("rpm_time").remove("coolant_time")
                .remove("oil_time").remove("oil_status_time").remove("oil_pump_time").remove("oil_can_time").remove("oil_detail_time");
        }
        ed.apply();if(!connected){if(!keepDiagnosticLink)resetDiagnosticLink();DpfWidget.update(this);}refreshMonitorNotice();}
    private synchronized void refreshMonitorNotice(){
        if(!running)return;
        CarDashboard dash=new CarDashboard(prefs.getAll(),alive,System.currentTimeMillis());
        String title=NoticeText.monitorTitle(dash.state);
        String body=dash.state==CarDashboard.State.WAITING?NoticeText.waitingBody(prefs.getString("status",dash.status()),prefs.getBoolean("connected",false)):AppLanguage.tr(prefs,"FAP")+" "+dash.clog+" · "+AppLanguage.tr(prefs,"Avanzamento: ")+dash.progress+"\n"+AppLanguage.tr(prefs,"Temperatura: ")+dash.temp+(dash.state==CarDashboard.State.REGEN?" · "+AppLanguage.tr(prefs,"Durata osservata: ")+dash.duration:"");
        String noticeKey=AppLanguage.index(prefs)+"|"+title+"\n"+body+"\n"+AlertChannel.phoneOnly(prefs);
        boolean active=presence.active(SystemClock.elapsedRealtime());
        vehicleSession=active;
        int id=active?MonitorPresence.LIVE_ID:MonitorPresence.WAIT_ID;
        if(id==foregroundId&&noticeKey.equals(lastMonitorBody))return;
        Notification n=notification(active?MonitorPresence.LIVE:MonitorPresence.WAIT,title,body,true);
        if(id!=foregroundId){
            try{foreground(id,n);}
            catch(RuntimeException e){
                ConnectionLog.add(prefs,"Cambio notifica OBD: "+e.getClass().getSimpleName());
                return;
            }
        }else nm.notify(id,n);
        lastMonitorBody=noticeKey;
    }
    private void close(){ElmTransport x=socket;socket=null;if(x!=null)x.close();}
    private void sleep(long ms)throws InterruptedException{Thread.sleep(ms);}
    private String cmd(ElmTransport s,String c)throws Exception{commandSocket=s;commandSince=SystemClock.elapsedRealtime();try{return s.command(c);}finally{commandSince=0;commandSocket=null;}}
    private String listenOilCan(ElmTransport s)throws Exception{
        commandSocket=s;commandSince=SystemClock.elapsedRealtime();
        try{return s.listenOilCan();}finally{commandSince=0;commandSocket=null;}
    }
    private void init(ElmTransport s)throws Exception{
        MonitorProtocol.initialize(command->cmd(s,command),()->sleep(300));
    }
    private double read(ElmTransport s,String pid,int n,double factor,double offset)throws Exception{return Decoder.read(cmd(s,pid),pid,n,factor,offset);}
    private boolean oilAutoAllowed(long epoch,String profile){
        java.util.Map<String,?> snapshot=prefs.getAll();
        return running&&!MainActivity.diagnosticsVisible&&OilProbe.automaticWindow(snapshot)
            &&epoch==prefs.getLong("oil_epoch",0)&&profile.equals(ExtraSensors.tankProfile(snapshot));
    }
    private void blockOilAuto(String reason){
        prefs.edit().putBoolean("oil_auto_blocked",true).putString("oil_auto_fault",reason).remove("oil_can_time").apply();
        ConnectionLog.add(prefs,"Oil Monitor automatico sospeso: "+reason);
    }
    private void loop(String addr){
        while(running){
            String classicPhase=""; boolean seenAdapter=false; int good=0,bad=0; boolean lowVoltage=false; int lowCount=0; boolean highAnnounced=false; boolean sessionValid=false; boolean lostWhileRunning=false;  boolean resumeAfterDiagnostic=false; boolean oilRecoveryPending=false;
            DpfReady dpfReady=new DpfReady(); SessionSummary trip=new SessionSummary(); boolean predictionAnnounced=false;
            try{
                status("Connessione ELM327…",false);
                String mode=prefs.getString("transport","ble"); ElmTransport s;
                if(AdapterConfig.wifi(mode))s=new StreamElm(this,addr);
                else {
                    BluetoothManager bm=getSystemService(BluetoothManager.class);BluetoothAdapter a=bm.getAdapter();if(a==null||!a.isEnabled())throw new IOException("Bluetooth non attivo");
                    if(!AdapterConfig.classic(mode)&&!present(a,addr)){status("In attesa dell’adattatore BLE · automatico",false);throw new IOException("Adattatore BLE non rilevato");}
                    if(AdapterConfig.classic(mode)){
                        classicPhase="Collegamento Bluetooth SPP";
                        try{a.cancelDiscovery();}catch(SecurityException ignored){}
                        s=new StreamElm(a.getRemoteDevice(addr),message->ConnectionLog.add(prefs,message));
                    }else s=new BleElm(this,a.getRemoteDevice(addr));
                }
                seenAdapter=true;socket=s;if(!running){close();break;}
                s.connect();
                wake.acquire(120000);if(!classicPhase.isEmpty()){classicPhase="Inizializzazione ELM327";ConnectionLog.add(prefs,"SPP: avvio inizializzazione ELM327");}init(s);if(!classicPhase.isEmpty()){classicPhase="Lettura ECU/FAP";ConnectionLog.add(prefs,"SPP: inizializzazione ELM327 riuscita; lettura ECU");}regen.gap();prefs.edit().putLong("dtc_link_session",System.currentTimeMillis()).remove("dtc_link_time").putBoolean("dtc_fap_active",false).apply();int missing=0;int sample=0;int extraIndex=0;EngineSensors engine=new EngineSensors();
                String previousTask="inizializzazione";int recoveredFap=0,failedFap=0,checkedFap=0;
                PollSchedule poll=new PollSchedule();long lastAdblueAttempt=-300000L;boolean adblueDirect=AdblueQuery.INITIAL_DIRECT;long oilEpoch=-1L,lastOilAuto=-1L;
                OilProbe.Recovery recovery=new OilProbe.Recovery();boolean pressureReceived=false;
                OilProbe.Details details=new OilProbe.Details();long nextOilRetry=0;boolean missingPressureLogged=false;
                double clog=Double.NaN,temp=Double.NaN,km=Double.NaN,pressure=Double.NaN;
                while(running){
                    long currentOilEpoch=prefs.getLong("oil_epoch",0);if(currentOilEpoch!=oilEpoch){oilEpoch=currentOilEpoch;recovery.reset();pressureReceived=false;details.reset();lastOilAuto=-1L;nextOilRetry=0;missingPressureLogged=false;prefs.edit().remove("oil_can_request").remove("oil_time").remove("oil_status_time").remove("oil_pump_time").remove("oil_can_time").remove("oil_detail_time").apply();}
                    int[] intervals=PollSchedule.values(prefs.getAll());poll.configure(intervals);
                    if(!wake.isHeld())wake.acquire(120000);
                    FapCheck.Read retryFap=null;
                    if(sessionValid && missing==0 && !MainActivity.diagnosticsVisible && prefs.getLong("dtc_request",0)==0){
                        retryFap=()->{
                            sleep(500);
                            if(!running||MainActivity.diagnosticsVisible||prefs.getLong("dtc_request",0)!=0)return null;
                            return cmd(s,"22380B");
                        };
                    }
                    FapCheck check=new FapCheck(()->cmd(s,"22380B"),retryFap);
                    if(!running)break;
                    double progress=check.progress;
                    if(sessionValid && (check.second!=null||!Double.isFinite(progress))){
                        if(Double.isFinite(progress))recoveredFap++;else failedFap++;
                        String note=check.trace(previousTask);
                        prefs.edit().putString("last_fap_gap",ConnectionLog.date(System.currentTimeMillis())+" · "+note+
                            " · recuperi "+recoveredFap+" · letture fallite "+failedFap).apply();
                        ConnectionLog.add(prefs,note);
                    }
                    if(sessionValid && (previousTask.startsWith("010C ")||previousTask.startsWith("0105 ")||previousTask.startsWith("AdBlue "))){
                        String result=!Double.isFinite(progress)?"NO DATA o risposta non valida":check.second==null?"OK":"OK al secondo tentativo";
                        prefs.edit().putString("after_sensor_fap",ConnectionLog.date(System.currentTimeMillis())+
                            " · "+previousTask+" → 22380B "+result+" · controlli "+(++checkedFap)+
                            " · recuperi FAP totali "+recoveredFap+" · errori FAP totali "+failedFap).apply();
                    }
                    previousTask="FAP";
                    if(!Double.isFinite(progress)||progress<0||progress>100){recovery.reset();details.reset();if(oilRecoveryPending){blockOilAuto("Dato FAP assente dopo acquisizione");oilRecoveryPending=false;resumeAfterDiagnostic=true;}bad++;prefs.edit().putInt("quality_good",good).putInt("quality_bad",bad).apply();regen.missedSample();
                        // Preserve the open cycle and its timestamps until actual transport loss.
                        clog=Double.NaN;temp=Double.NaN;km=Double.NaN;pressure=Double.NaN;sample=0;poll.reset();status("Centralina: dato rigenerazione non disponibile",false,true,missing==0 && sessionValid && prefs.getBoolean("connected",false));
                        // Diagnostics can remain usable with ignition on and engine off even when the proprietary FAP PID is absent.
                        boolean diagnosticReply=false;
                        if(MainActivity.diagnosticsVisible && regen.confirmed!=1){
                            double diagnosticRpm=ExtraSensors.mode01(cmd(s,"010C"),"0C",2,.25,0);
                            diagnosticReply=diagnosticRpm==0.0;
                            if(Double.isNaN(diagnosticRpm))diagnosticReply=DtcDiagnostics.functionalEngineStopped(command->cmd(s,command));
                            if(diagnosticReply){markDiagnosticLink(false);if(prefs.getLong("dtc_request",0)>0){resumeAfterDiagnostic=true;handleDiagnostic(s,false);poll.reset();}}
                        }
                        if(!diagnosticReply){prefs.edit().remove("dtc_link_time").putBoolean("dtc_can_clear",false).apply();if(++missing>=3)throw new IOException("PID senza risposta");}else missing=0;
                        sleep(missing==1 && sessionValid ? 1000 : 3000);continue;}
                    if(missing>0 && regen.confirmed==1)ConnectionLog.add(prefs,"FAP · 22380B OK · ciclo mantenuto");
                    missing=0;good++;prefs.edit().putInt("quality_good",good).putInt("quality_bad",bad).apply();long now=System.currentTimeMillis();
                    if(!sessionValid){sessionValid=true;enteredVehicle();main.post(parking::connected);boolean hidden=!MainActivity.visible;String detail=origin+(hidden?" · interfaccia non visibile":" · interfaccia visibile");SharedPreferences.Editor ed=prefs.edit().putLong("last_connection",now).putString("last_connection_detail",detail);if(hidden)ed.putLong("last_background_connection",now);ed.apply();ConnectionLog.add(prefs,"Prima risposta ECU: "+detail);if(hidden&&prefs.getBoolean("connection_notice",false))nm.notify(77,notification("connection_info","Stelvio DPF connesso","Prima risposta ECU ricevuta in background.",false));}String event=regen.update(progress,now);markDiagnosticLink(regen.confirmed==1||regen.last==1);
                    if(event.equals("start")||event.equals("detected")){cycle.begin(now,km,event.equals("detected"));cycle.clogStart=Double.NaN; prefs.edit().remove("temp_trace").remove("cycle_initial").remove("cycle_peak").apply();}
                    if(regen.confirmed==1)cycle.observe(now,Double.NaN);
                    sample++;
                    boolean transition=event.equals("start")||event.equals("detected")||event.equals("end");
                    // Preserve the main loop pause and check progress first. All intervals are minimums, not deadlines.
                    boolean refreshTemp=poll.due(0,SystemClock.elapsedRealtime())||transition;
                    boolean refreshPressure=poll.due(6,SystemClock.elapsedRealtime())||transition;
                    boolean refreshMetrics=refreshTemp||refreshPressure;
                    boolean refreshDistance=poll.due(1,SystemClock.elapsedRealtime())||transition;
                    boolean refreshClog=poll.due(7,SystemClock.elapsedRealtime())||transition||!Double.isFinite(clog)||!dpfReady.isAnnounced();
                    if(refreshClog){poll.mark(7,SystemClock.elapsedRealtime());clog=read(s,"2218E4",2,1000.0/65535,0); }
                    if(!running)break;
                    if(oilRecoveryPending){
                        if(!Double.isFinite(clog)||clog<0||clog>1000){blockOilAuto("Intasamento FAP non disponibile dopo acquisizione");resumeAfterDiagnostic=true;}
                        else if(pressureReceived&&prefs.getBoolean("oil_retry_used",false)&&oilEpoch==prefs.getLong("oil_epoch",0)){
                            prefs.edit().remove("oil_retry_used").remove("oil_retry_stage").apply();
                            ConnectionLog.add(prefs,"Oil Monitor: pressione ricevuta e ripresa FAP confermata");
                        }
                        pressureReceived=false;
                        oilRecoveryPending=false;
                    }
                    if(resumeAfterDiagnostic&&Double.isFinite(clog)&&clog>=0&&clog<=1000){resumeAfterDiagnostic=false;ConnectionLog.add(prefs,"Dopo diagnosi: letture FAP confermate");}
                    if(cycle.start!=0&&!event.equals("end")&&!Double.isFinite(cycle.clogStart)&&Double.isFinite(clog))cycle.clogStart=clog;
                    SharedPreferences.Editor sampleEditor=prefs.edit().putLong("cycle_start",cycle.start).putBoolean("regen_active",regen.confirmed==1).putString("progress",format(progress,"%" )).putString("clog",format(clog,"%" )).putLong("updated",System.currentTimeMillis());if(refreshClog)sampleEditor.putLong("clog_updated",System.currentTimeMillis());sampleEditor.apply();
                    status(!Double.isFinite(clog)?"ECU collegata · intasamento FAP non disponibile":regen.confirmed==1?"Possibile rigenerazione in corso":regen.confirmed==0?"Monitoraggio attivo · ciclo non rilevato":"Verifica stato in corso",true);
                    boolean justReady=dpfReady.accept(progress,clog);
                    if(Double.isFinite(clog)&&clog>=0&&clog<=1000)UsageAnalytics.monitored(this);
                    if(justReady){trip.begin(now,prefs.getString("model","Stelvio"));}
                    if(refreshClog&&dpfReady.isAnnounced()&&Double.isFinite(clog)&&clog>=0&&clog<=1000){trip.sample(now,clog,Double.NaN);prefs.edit().putString("session_summary",trip.summary()).apply();}
                    boolean startAlert=(event.equals("start")||event.equals("detected"))&&prefs.getBoolean("alert_start",true);
                    boolean endAlert=event.equals("end")&&prefs.getBoolean("alert_end",true);
                    if(justReady&&!startAlert&&!endAlert)confirmDpf(true);
                    // Audio output serializes the connection and regeneration alerts; notify immediately.
                    if(event.equals("start")||event.equals("detected")){
                        String message=event.equals("start")?"Avvio rilevato dal parametro ECU.":"Rigenerazione probabilmente già in corso.";
                        alert("Possibile rigenerazione FAP",message);
                    }
                    if(event.equals("end")){cycle.clogEnd=clog;alert("Ciclo non più rilevato","Avanzamento tornato inattivo: completamento da verificare.");saveCycle(cycle.finish(true,now));if(trip.start>0)trip.cycles++;}
                    if(justReady&&(startAlert||endAlert))confirmDpf(true);
                    if(prefs.getLong("dtc_request",0)>0){recovery.reset();details.reset();prefs.edit().remove("oil_time").remove("oil_status_time").remove("oil_pump_time").remove("oil_can_time").remove("oil_detail_time").apply();resumeAfterDiagnostic=true;handleDiagnostic(s,regen.confirmed==1||regen.last==1);poll.reset();clog=Double.NaN;temp=Double.NaN;km=Double.NaN;pressure=Double.NaN;sample=0;refreshMonitorNotice();DpfWidget.update(this);continue;}
                    if(refreshTemp&&running){
                        poll.mark(0,SystemClock.elapsedRealtime());temp=read(s,"2218DE",2,0.02,-40);
                        if(trip.start>0&&Double.isFinite(temp)){trip.observeTemperature(temp);prefs.edit().putString("session_summary",trip.summary()).apply();}
                        if(regen.confirmed==1){cycle.observe(System.currentTimeMillis(),temp);if(Double.isFinite(temp)){String trace=prefs.getString("temp_trace","")+temp+",";String[] points=trace.split(",");if(points.length>60)trace=String.join(",",java.util.Arrays.copyOfRange(points,points.length-60,points.length))+",";prefs.edit().putString("temp_trace",trace).apply();}}
                        prefs.edit().putString("cycle_initial",format(cycle.clogStart,"%")).putString("cycle_peak",format(cycle.peak,"°C")).apply();
                        if(running)prefs.edit().putString("temp",format(temp,"°C")).putLong("metrics_updated",System.currentTimeMillis()).apply();
                    }
                    if(refreshPressure&&running){poll.mark(6,SystemClock.elapsedRealtime());pressure=read(s,"2218E2",2,1,0);if(Double.isFinite(pressure))pressure=((int)pressure)&255;if(running)prefs.edit().putString("pressure",format(pressure,"mbar")).putLong("pressure_updated",System.currentTimeMillis()).apply();
                    }
                    if(refreshDistance&&running){poll.mark(1,SystemClock.elapsedRealtime());km=read(s,"223807",3,0.1,0);prefs.edit().putString("km",format(km,"km")).putLong("km_time",System.currentTimeMillis()).apply();}
                    // One ordinary read per eligible FAP pass. Keep the CAN capture on its own timer.
                    java.util.Map<String,?> oilState=prefs.getAll();
                    boolean healthyFap=running&&dpfReady.isAnnounced()&&sample>=2&&regen.confirmed==0&&event.equals("idle")
                        &&Double.isFinite(clog)&&clog>=0&&clog<=1000&&!MainActivity.diagnosticsVisible
                        &&oilEpoch==prefs.getLong("oil_epoch",0);
                    if(recovery.ready(oilState,healthyFap,SystemClock.elapsedRealtime())){
                        // Keep backoff across reconnects until both pressure and FAP have responded.
                        long stableSeconds=OilProbe.Recovery.waitMs(oilState)/1000L;
                        int stage=Math.min(2,OilProbe.Recovery.stage(oilState)+1);
                        prefs.edit().putBoolean("oil_retry_used",true).putInt("oil_retry_stage",stage)
                            .remove("oil_auto_blocked").remove("oil_auto_fault").apply();
                        recovery.reset();
                        nextOilRetry=0;lastOilAuto=-1L;missingPressureLogged=false;
                        ConnectionLog.add(prefs,"Oil Monitor: riabilitato dopo "+stableSeconds+" s di letture FAP stabili");
                    }
                    if(!OilProbe.detailWindow(oilState)||MainActivity.diagnosticsVisible||regen.confirmed!=0||!event.equals("idle")){
                        details.reset();
                    }else if(running&&dpfReady.isAnnounced()&&sample>=2&&Double.isFinite(clog)&&clog>=0&&clog<=1000&&oilEpoch==prefs.getLong("oil_epoch",0)){
                        String car=ExtraSensors.tankProfile(oilState);
                        if(details.due(SystemClock.elapsedRealtime(),car)){
                            previousTask="olio "+details.request();
                            String reply=cmd(s,details.request());
                            java.util.Map<String,?> after=prefs.getAll();
                            if(!running||MainActivity.diagnosticsVisible||!OilProbe.detailWindow(after)||oilEpoch!=prefs.getLong("oil_epoch",0)||!car.equals(ExtraSensors.tankProfile(after))){
                                details.reset();
                            }else if(details.accept(reply,SystemClock.elapsedRealtime())){
                                prefs.edit().putString("oil_level",details.level()).putString("oil_degrade",details.degrade())
                                    .putString("oil_since",details.since()).putString("oil_next",details.remaining())
                                    .putString("oil_detail_profile",car).putLong("oil_detail_epoch",oilEpoch)
                                    .putLong("oil_detail_time",System.currentTimeMillis()).putString("oil_detail_trace",details.report()).apply();
                            }
                        }
                    }
                    if(running&&dpfReady.isAnnounced()&&regen.confirmed==0&&event.equals("idle")&&sample>=2&&prefs.getBoolean("adblue_read",true)&&SystemClock.elapsedRealtime()-lastAdblueAttempt>=intervals[6]){
                        // Standard 01 85; only when idle, in place of an optional sensor slot. Restore FAP configuration.
                        previousTask="AdBlue 0185"+(adblueDirect?" DA01":" DB33");
                        lastAdblueAttempt=SystemClock.elapsedRealtime();
                        String tankProfile=ExtraSensors.tankProfile(prefs.getAll());
                        StringBuilder adblueTrace=new StringBuilder();
                        double level=Double.NaN;
                        try {
                            level=AdblueQuery.read(command->cmd(s,command),adblueDirect,line->adblueTrace.append(line).append("\n"));
                            adblueTrace.append(Double.isFinite(level)?"Livello valido: "+level+" %":"Nessun livello valido da ECU 01");
                        } finally {
                            long at=System.currentTimeMillis();
                            SharedPreferences.Editor ed=prefs.edit().putString("adblue_trace",adblueTrace.toString()).putLong("adblue_attempt_time",at);
                            // Publish the diagnostic and the successful sample together. A failed poll never erases a good sample in this session.
                            if(running&&Double.isFinite(level)&&tankProfile.equals(ExtraSensors.tankProfile(prefs.getAll())))ed.putString("adblue",String.format(Locale.ITALIAN,"%.2f %%",level)).putLong("adblue_time",at).putString("adblue_profile",tankProfile).putBoolean("adblue_live",true);
                            else ed.putBoolean("adblue_live",false);
                            ed.apply();
                        }
                        if(!Double.isFinite(level))adblueDirect=!adblueDirect;
                    }else if(running&&dpfReady.isAnnounced()&&regen.confirmed==0&&event.equals("idle")&&sample>=2&&Double.isFinite(clog)&&clog>=0&&clog<=1000&&OilProbe.automaticWindow(prefs.getAll())&&SystemClock.elapsedRealtime()>=nextOilRetry&&!MainActivity.diagnosticsVisible&&prefs.getLong("dtc_request",0)==0&&!engine.deferOil(prefs.getBoolean("extra_sensors",false),prefs.getBoolean("battery_read",true)&&prefs.getBoolean("battery_soc",true),poll,SystemClock.elapsedRealtime())&&OilProbe.autoDue(lastOilAuto,SystemClock.elapsedRealtime(),OilProbe.autoInterval(prefs.getAll()))){
                        previousTask="Oil Monitor CAN";
                        engine.oilTurn();
                        String profile=ExtraSensors.tankProfile(prefs.getAll());
                        long epoch=prefs.getLong("oil_epoch",0);
                        lastOilAuto=SystemClock.elapsedRealtime();
                        if(oilAutoAllowed(epoch,profile)){
                            long started=SystemClock.elapsedRealtime();
                            StringBuilder trace=new StringBuilder("Acquisizione automatica CAN (sperimentale)\n");
                            prefs.edit().putBoolean("oil_can_busy",true).putString("oil_can_note","Acquisizione automatica in corso").apply();
                            try{
                                String rawProgress=cmd(s,"22380B");
                                double currentProgress=OilProbe.did("22380B",rawProgress,2,100.0/65535);
                                trace.append("22380B : ").append(OilProbe.trace(rawProgress)).append('\n');
                                if(oilAutoAllowed(epoch,profile)&&Double.isFinite(currentProgress)&&(currentProgress<=0.1||currentProgress>=99.9)){
                                    // A scheduled CAN capture is not a disconnect. Keep original FAP timestamps until fresh replies or expiry.
                                    String[] rawCan={null};
                                    pressureReceived=false;
                                    oilRecoveryPending=true;
                                    OilProbe.capture(command->cmd(s,command),()->{rawCan[0]=listenOilCan(s);return rawCan[0];},()->sleep(300),line->trace.append(line).append('\n'),()->oilAutoAllowed(epoch,profile)&&SystemClock.elapsedRealtime()-started<OilProbe.AUTO_WINDOW_MS);
                                    // Always refresh primary FAP values and require two normal progress samples before the next capture.
                                    poll.resetFap();clog=Double.NaN;temp=Double.NaN;km=Double.NaN;pressure=Double.NaN;sample=0;
                                    OilProbe.CanSample oil=OilProbe.sample(rawCan[0]);
                                    trace.append("Pressione candidata: ").append(OilProbe.formatted(oil.pressure,"bar",1)).append('\n');
                                    trace.append("Temperatura candidata: ").append(OilProbe.formatted(oil.temperature,"°C",0)).append('\n');
                                    trace.append("Durata passaggio CAN/FAP: ").append(SystemClock.elapsedRealtime()-started).append(" ms\n");
                                    if(oilAutoAllowed(epoch,profile)){
                                        if(SystemClock.elapsedRealtime()-started>OilProbe.AUTO_WINDOW_MS){
                                            blockOilAuto("Passaggio CAN/FAP troppo lungo");
                                        }else if(oil.frames==0||!Double.isFinite(oil.pressure)){
                                            long retry=missingPressureLogged?OilProbe.RETRY_MS:OilProbe.autoInterval(prefs.getAll());
                                            nextOilRetry=SystemClock.elapsedRealtime()+retry;
                                            ConnectionLog.add(prefs,"Oil Monitor: campione assente, nuovo tentativo dopo almeno "+retry/1000+" s");
                                            SharedPreferences.Editor miss=prefs.edit().putString("oil_can_note","Pressione CAN non disponibile");
                                            if(SampleGap.keep(prefs.getLong("oil_can_time",0),System.currentTimeMillis(),missingPressureLogged,true))
                                                miss.putBoolean("oil_can_gap",true);
                                            else miss.remove("oil_can_time").remove("oil_can_gap");
                                            miss.apply();
                                            missingPressureLogged=true;
                                        }else{
                                            pressureReceived=true;missingPressureLogged=false;
                                            java.util.Map<String,?> old=prefs.getAll();
                                            prefs.edit().remove("oil_can_gap").putString("oil_can_value",OilProbe.formatted(oil.pressure,"bar",1))
                                                .putString("oil_can_temp",OilProbe.formatted(oil.temperature,"°C",0))
                                                .putString("oil_min",OilProbe.formatted(oil.min,"bar",1)).putString("oil_max",OilProbe.formatted(oil.max,"bar",1))
                                                .putString("oil_profile",profile).putLong("oil_sample_epoch",epoch).putLong("oil_can_time",System.currentTimeMillis()).putBoolean("oil_can_auto_sample",true)
                                                .putString("oil_history_profile",profile)
                                                .putString("oil_pressure_history",OilProbe.appendPoint(OilProbe.history(old,"oil_pressure_history"),oil.pressure))
                                                .putString("oil_temperature_history",OilProbe.appendPoint(OilProbe.history(old,"oil_temperature_history"),oil.temperature))
                                                .putString("oil_can_note","Campione automatico · sperimentale").apply();
                                        }
                                    }
                                    continue;
                                }else{
                                    trace.append("Acquisizione rinviata: stato FAP o abilitazione non confermati\n");
                                    prefs.edit().putString("oil_can_note","Acquisizione rinviata · priorità FAP").apply();
                                    continue;
                                }
                            }catch(Exception e){
                                trace.append("Errore: ").append(e.getClass().getSimpleName()).append(" ").append(e.getMessage());
                                blockOilAuto("Errore di comunicazione CAN/FAP");oilRecoveryPending=false;resumeAfterDiagnostic=true;throw e;
                            }finally{
                                lastOilAuto=SystemClock.elapsedRealtime();
                                prefs.edit().putBoolean("oil_can_busy",false).putLong("oil_attempt_time",System.currentTimeMillis()).putString("oil_trace",trace.toString()).apply();
                            }
                        }
                     }else if(running&&regen.allowExtras()&&dpfReady.isAnnounced()&&(prefs.getBoolean("extra_sensors",false)||prefs.getBoolean("battery_read",true))){
                        boolean extras=prefs.getBoolean("extra_sensors",false);
                        int index=engine.choose(extras,prefs.getBoolean("battery_read",true)&&prefs.getBoolean("battery_soc",true),poll,SystemClock.elapsedRealtime());
                        if(!extras && index<0 && refreshMetrics){
                            for(int k=0;k<2;k++){
                                int candidate=(extraIndex++ & 1);
                                if(candidate==1 && !(prefs.getBoolean("battery_read",true)&&prefs.getBoolean("battery_soc",true)))continue;
                                if(poll.due(2+candidate,SystemClock.elapsedRealtime())){index=candidate==0?0:3;break;}
                            }
                        }
                        if(index>=0){
                        poll.mark(index==0?2:index==3?3:index==1?4:5,SystemClock.elapsedRealtime());
                        String key=index==0?"volts":index==1?"rpm":index==2?"coolant":"soc";
                        String unit=index==0?"V":index==1?"rpm":index==2?"°C":"%";
                        previousTask=index==1?"010C RPM":index==2?"0105 refrigerante":index==0?"ATRV":"2219BD IBS";
                        double val;
                        if(index==1||index==2){
                            String route=engine.directFor(index==1)?" DA10":" DB33";
                            previousTask+=route;
                            StringBuilder trace=new StringBuilder(ConnectionLog.date(System.currentTimeMillis())).append(route).append(" ");
                            try{
                                val=engine.read(command->cmd(s,command),index==1,trace);
                                trace.append(Double.isFinite(val)?format(val,unit):"nessun valore valido");
                            }finally{prefs.edit().putString(key+"_trace",trace.toString()).apply();}
                        }else val=index==0?ExtraSensors.voltage(cmd(s,"ATRV")):ExtraSensors.soc(cmd(s,"2219BD"));
                        SharedPreferences.Editor extraEditor=prefs.edit();
                        long readAt=System.currentTimeMillis();
                        if(Double.isFinite(val)){
                            extraEditor.putString(key,format(val,unit)).putLong(key+"_time",readAt).remove(key+"_gap");
                        }else if((index==1||index==2) && SampleGap.keep(prefs.getLong(key+"_time",0),readAt,prefs.getBoolean(key+"_gap",false),false)){
                            extraEditor.putBoolean(key+"_gap",true);
                        }else extraEditor.putString(key,"—").remove(key+"_time").remove(key+"_gap");
                        extraEditor.apply();
                        if(index==0&&Double.isFinite(val)){double threshold=prefs.getInt("low_voltage_tenths",115)/10.0;if(val<threshold)lowCount++;else{lowCount=0;if(val>threshold+.5)lowVoltage=false;}if(lowCount>=2&&!lowVoltage&&prefs.getBoolean("low_voltage_alert",false)&&dpfReady.isAnnounced()&&event.equals("idle")){lowVoltage=true;alert("Tensione OBD bassa","Due campioni sotto soglia: verifica la batteria, non è una diagnosi.");}}
                        }
                    }
                    if(Double.isFinite(clog)&&clog<85)highAnnounced=false;
                    if(dpfReady.isAnnounced()&&!justReady&&!highAnnounced&&regen.confirmed==0&&Double.isFinite(clog)&&clog>=90&&prefs.getBoolean("high_clog_alert",false)&&event.equals("idle")){highAnnounced=true;alert("Intasamento FAP elevato","Soglia informativa 90% del parametro ECU, non una diagnosi.");}
                    if(event.equals("end"))predictionAnnounced=false;
                    if(refreshMetrics&&!predictionAnnounced&&!justReady&&event.equals("idle")&&dpfReady.isAnnounced()&&prefs.getBoolean("prediction_alert",false)){
                        double[] range=ProStats.estimate(prefs.getString(CycleStats.KEY,""),prefs.getLong("profile_since",0),km);
                        if(range!=null&&range[1]<=30){predictionAnnounced=true;alert("Possibile rigenerazione vicina","Stima empirica: entro circa 30 km. Non è una previsione ECU.");}
                    }
                    refreshMonitorNotice();DpfWidget.update(this);sleep(intervals[1]);
                }
            }catch(Exception e){if(running&&oilRecoveryPending){blockOilAuto("Ripresa FAP non riuscita");resumeAfterDiagnostic=true;}if(running&&!classicPhase.isEmpty())ConnectionLog.add(prefs,"SPP: "+classicPhase+" — "+(e.getMessage()==null?e.getClass().getSimpleName():e.getMessage()));if(running&&seenAdapter&&!dpfReady.isAnnounced()&&prefs.getBoolean("failure_notice",false)&&SystemClock.elapsedRealtime()-lastFailureNotice>120000){lastFailureNotice=SystemClock.elapsedRealtime();alert("Lettura FAP non disponibile","Tentativo di comunicazione OBD non riuscito; nuova ricerca automatica.");}lostWhileRunning=running&&dpfReady.isAnnounced();if(running)status("In attesa: "+(e.getMessage()==null?"connessione non disponibile":e.getMessage()),false);}
            finally{resetDiagnosticLink();if(trip.start>0){String row=ConnectionLog.date(trip.start)+" · "+trip.summary();prefs.edit().putString("session_history",AlertEvents.append(prefs.getString("session_history",""),row,40)).remove("session_summary").apply();}CycleStats.Entry interrupted=cycle.finish(false,System.currentTimeMillis());saveCycle(interrupted);close();regen.gap();if(wake.isHeld())wake.release();if(sessionValid){leftVehicle();if(running&&!resumeAfterDiagnostic&&!oilRecoveryPending)main.post(parking::lost);else main.post(parking::cancelSession);prefs.edit().putLong("last_disconnect",System.currentTimeMillis()).apply();ConnectionLog.add(prefs,"Sessione ECU interrotta");}origin="Riconnessione automatica";if(lostWhileRunning&&(interrupted!=null?prefs.getBoolean("alert_interrupted",prefs.getBoolean("loss_alert",true)):prefs.getBoolean("loss_alert",true)))alert(interrupted!=null?"Possibile rigenerazione interrotta":"Comunicazione centralina interrotta","Può dipendere anche dallo spegnimento dell’auto. Nuovo tentativo automatico.");}
            // A diagnostic recovery gets one prompt reconnect even in manual monitoring mode.
            if(running&&!prefs.getBoolean("auto",false)&&!resumeAfterDiagnostic){main.post(()->{
                if(parking.candidate!=null||prefs.getBoolean("park_auto",false)&&prefs.getBoolean("park_voice",false))
                    main.postDelayed(()->{
                        if(!running)return;
                        if(!prefs.getBoolean("auto",false))stopSelf();
                        else {worker=new Thread(()->loop(addr),"elm-worker");worker.start();}
                    },38000);
                else stopSelf();
            });break;}
            if(running)try{synchronized(retryLock){if(!retryNow)retryLock.wait(resumeAfterDiagnostic?1500:(prefs.getBoolean("eco_wait",false)?60000:30000));retryNow=false;}}catch(InterruptedException ignored){}
        }
    }
    private void markDiagnosticLink(boolean active){prefs.edit().putLong("dtc_link_time",System.currentTimeMillis()).putBoolean("dtc_fap_active",active).apply();}
    private void resetDiagnosticLink(){prefs.edit().remove("dtc_link_session").remove("dtc_link_time").remove("dtc_fap_active").putBoolean("dtc_can_clear",false).apply();cancelPendingDiagnostic();}
    private void cancelPendingDiagnostic(){
        if(prefs.getLong("dtc_request",0)>0||prefs.getBoolean("dtc_busy",false))prefs.edit().remove("dtc_request").putBoolean("dtc_busy",false).putString("dtc_status","Diagnosi interrotta o annullata; nuova scansione necessaria.").apply();
    }
    private void archiveDiagnostic(String report)throws Exception{
        org.json.JSONArray old;
        try{old=new org.json.JSONArray(prefs.getString("dtc_history_v2","[]"));}catch(Exception e){old=new org.json.JSONArray();}
        org.json.JSONArray next=new org.json.JSONArray();next.put(report);for(int i=0;i<Math.min(old.length(),19);i++)next.put(old.getString(i));
        if(!prefs.edit().putString("dtc_history_v2",next.toString()).commit())throw new IOException("Impossibile salvare il report diagnostico");
    }
    private void publishDiagnostic(DtcDiagnostics.Scan scan,String snapshot,String note,String profile,long session)throws Exception{
        long time=System.currentTimeMillis();String report=ConnectionLog.date(time)+" · "+prefs.getString("model","Stelvio")+"\n"+note+"\n\n"+scan.report()+"\n\n"+snapshot;
        archiveDiagnostic(report);
        if(scan.motorStored||scan.motorPending)markDiagnosticLink(false);
        prefs.edit().putString("dtc_result",report).putString("dtc_rows",String.join("\n\n",scan.rows)).putString("dtc_summary_0",scan.summary(0)).putString("dtc_summary_1",scan.summary(1)).putString("dtc_summary_2",scan.summary(2)).putString("dtc_snapshot",snapshot).putLong("dtc_scan_time",time).putLong("dtc_scan_session",session).putString("dtc_scan_profile",profile).putBoolean("dtc_can_clear",scan.hasClearableMotor()).apply();
    }
    private void handleDiagnostic(ElmTransport s,boolean active)throws Exception{
        long requested=prefs.getLong("dtc_request",0),session=prefs.getLong("dtc_request_session",0),epoch=prefs.getLong("dtc_request_epoch",-1);String profile=prefs.getString("dtc_request_profile",""),kind=prefs.getString("dtc_kind","scan");
        if(requested<=0)return;
        prefs.edit().remove("dtc_request").putBoolean("dtc_busy",true).apply();
        boolean clear="clear".equals(kind);long now=System.currentTimeMillis();
        java.util.function.BooleanSupplier allowed=()->running&&socket==s&&MainActivity.diagnosticsVisible&&epoch==MainActivity.diagnosticsEpoch&&!active&&session>0&&session==prefs.getLong("dtc_link_session",0)&&profile.equals(ExtraSensors.tankProfile(prefs.getAll()))&&System.currentTimeMillis()>=requested&&System.currentTimeMillis()-requested<90000;
        boolean attempted=false, diagnosticStarted=false, operationFailed=false;
        try{
            if(active||now<requested||now-requested>30000||!allowed.getAsBoolean()){
                prefs.edit().putString("dtc_status",active?"Richiesta annullata: rigenerazione rilevata. Attendi la fine del ciclo.":"Richiesta annullata: sessione diagnostica cambiata, schermata chiusa o richiesta scaduta. Riprova.").apply();return;
            }
            diagnosticStarted=true;
            DtcDiagnostics.Exchange exchange=command->cmd(s,command);
            if(clear){
                // Never let an old scan or a missing optional DTC mode silently disable the UI.
                // Re-read the current ECU on the same transport, before any erase request.
                prefs.edit().putBoolean("dtc_can_clear",false).putString("dtc_status","Nuova scansione prima della cancellazione…").apply();
                DtcDiagnostics.Scan before=DtcDiagnostics.scan(exchange,allowed);
                String snapshot="Freeze Frame non richiesto: nessun DTC motore confermato/in attesa disponibile.";
                if(before.hasClearableMotor()&&allowed.getAsBoolean())snapshot=DtcDiagnostics.freeze(exchange,allowed);
                publishDiagnostic(before,snapshot,"Scansione prima della cancellazione",profile,session);
                if(!allowed.getAsBoolean()){prefs.edit().putString("dtc_status","Cancellazione non eseguita: sessione cambiata o richiesta scaduta. Nessun comando 04 inviato.").apply();return;}
                if(!before.hasClearableMotor()){
                    String why=before.motorStored&&before.motorPending?"Nessun DTC motore cancellabile restituito.":"Nessun DTC motore cancellabile confermato dalle risposte disponibili (scansione parziale o senza risposta motore).";
                    prefs.edit().putString("dtc_status","Cancellazione non eseguita: "+why+" Consulta il report grezzo. Nessun comando 04 inviato.").apply();return;
                }
                archiveDiagnostic("PRIMA DELLA CANCELLAZIONE\n"+prefs.getString("dtc_result",""));
                prefs.edit().putBoolean("dtc_can_clear",false).putString("dtc_status","Verifica motore spento e velocità zero…").apply();
                final long clearStart=System.currentTimeMillis();
                attempted=true;
                String outcome=DtcDiagnostics.clear(exchange,()->allowed.getAsBoolean()&&System.currentTimeMillis()>=clearStart&&System.currentTimeMillis()-clearStart<30000,mark->{if(!prefs.edit().putString("dtc_status",mark).commit())throw new IllegalStateException("Registro non salvato; comando non inviato");});
                archiveDiagnostic(ConnectionLog.date(System.currentTimeMillis())+" · "+outcome);
                prefs.edit().putString("dtc_status",outcome).putString("dtc_result",prefs.getString("dtc_result","")+"\n\nEsito cancellazione:\n"+outcome).apply();
                if(!allowed.getAsBoolean()||outcome.startsWith("Cancellazione non eseguita"))return;
                DtcDiagnostics.Scan after=DtcDiagnostics.scan(exchange,allowed);
                String verified=after.motorStored&&after.motorPending?(after.motorClearable==0?"Verifica: nessun DTC motore confermato/in attesa restituito; i permanenti possono restare.":"Verifica: restano "+after.motorClearable+" occorrenze motore confermate/in attesa."):"Verifica motore incompleta: impossibile confermare lo stato dei guasti.";
                verified+="\nECU OBD-II rispondenti: confermati "+after.summary(0)+", in attesa "+after.summary(1)+", permanenti "+after.summary(2)+".";
                publishDiagnostic(after,"Freeze Frame successivo non richiesto.",outcome+"\n"+verified,profile,session);
                prefs.edit().putString("dtc_status",outcome+"\n"+verified).apply();
            }else{
                prefs.edit().putString("dtc_status","Scansione OBD in corso · attendi su questa schermata…").apply();
                DtcDiagnostics.Scan scan=DtcDiagnostics.scan(exchange,allowed);
                String snapshot="Freeze Frame non richiesto: nessun DTC motore confermato/in attesa disponibile.";
                if(scan.motorClearable>0&&allowed.getAsBoolean()){
                    try{snapshot=DtcDiagnostics.freeze(exchange,allowed);}
                    catch(Exception failure){publishDiagnostic(scan,"Freeze Frame non acquisito: comunicazione interrotta.","Scansione DTC prima dell'interruzione",profile,session);throw failure;}
                }else if(scan.motorClearable>0){snapshot="Freeze Frame non acquisito: richiesta scaduta o schermata chiusa.";}
                publishDiagnostic(scan,snapshot,"Scansione OBD",profile,session);
                prefs.edit().putString("dtc_status","Scansione terminata · consulta i risultati (solo ECU rispondenti).").apply();
            }
        }catch(DtcDiagnostics.Cancelled e){
            prefs.edit().putBoolean("dtc_can_clear",false).putString("dtc_status",attempted?"Verifica cancellazione interrotta; consulta lo storico e ripeti la sola scansione.":"Diagnosi annullata; monitoraggio FAP ripristinato.").apply();
        }catch(Exception e){
            operationFailed=true;
            prefs.edit().putBoolean("dtc_can_clear",false).putString("dtc_status",(attempted?"Operazione di cancellazione non confermata; nessun tentativo automatico. ":"Diagnosi interrotta; ")+"esegui una nuova scansione. "+e.getClass().getSimpleName()).apply();
            throw e; // if the adapter did not restore its previous state, force normal reconnect
        }finally{
            try{
                if(diagnosticStarted&&running&&socket==s){
                    if(!operationFailed){
                        status("Ripristino monitoraggio FAP…",false,true);
                        ConnectionLog.add(prefs,"Dopo diagnosi: reinizializzazione ELM327");
                        try{init(s);ConnectionLog.add(prefs,"Dopo diagnosi: configurazione FAP ripristinata; attesa letture");}
                        catch(Exception e){ConnectionLog.add(prefs,"Dopo diagnosi: ripristino non riuscito; nuova connessione automatica");throw e;}
                    }else{ConnectionLog.add(prefs,"Dopo diagnosi: errore comunicazione; nuova connessione automatica");}
                }
            }finally{prefs.edit().putBoolean("dtc_busy",false).apply();}
        }
    }
    private boolean present(BluetoothAdapter a,String addr)throws Exception{
        BluetoothLeScanner scanner=a.getBluetoothLeScanner();if(scanner==null)return false;
        CountDownLatch found=new CountDownLatch(1);ScanCallback cb=new ScanCallback(){@Override public void onScanResult(int t,ScanResult r){found.countDown();}};
        try{scanner.startScan(Collections.singletonList(new ScanFilter.Builder().setDeviceAddress(addr).build()),new ScanSettings.Builder().setScanMode(ScanSettings.SCAN_MODE_LOW_POWER).build(),cb);return found.await(15,TimeUnit.SECONDS);}finally{try{scanner.stopScan(cb);}catch(Exception ignored){}}
    }
    private static String format(double v,String unit){return Double.isFinite(v)?String.format(Locale.ITALIAN,"%.1f %s",v,unit):"—";}
    private void confirmDpf(boolean allowVoice){
        if(!running)return;
        long now=System.currentTimeMillis();boolean hidden=!MainActivity.visible;
        SharedPreferences.Editor ed=prefs.edit().putLong("last_dpf_ready",now).putString("last_dpf_ready_detail",hidden?"Interfaccia non visibile":"Interfaccia visibile");
        if(hidden)ed.putLong("last_dpf_ready_background",now);
        ed.apply();ConnectionLog.add(prefs,"Lettura FAP confermata: "+(hidden?"app non visibile":"app visibile"));
        if(!prefs.getBoolean("dpf_connection_sound",true)){logAlert("Lettura FAP confermata","Avviso disattivato");return;}
        logAlert("Lettura FAP confermata","Notifica e audio richiesti");
        nm.notify(78,notification(AlertChannel.ID,"Monitoraggio FAP attivo","Centralina raggiungibile: intasamento e avanzamento FAP ricevuti.",false));
        main.post(()->{if(running&&outputs!=null)outputs.playConnection(allowVoice&&prefs.getBoolean("connection_voice",true)&&prefs.getBoolean("voice",true),result->{prefs.edit().putString("dpf_connection_audio_result",result).apply();logAlert("Lettura FAP confermata",result);});});
    }
    private void alert(String title,String message){if(!running)return;String key=AlertEvents.key(title);if(!key.isEmpty()&&!prefs.getBoolean(key,true)){logAlert(title,"Avviso disattivato");return;}logAlert(title,"Notifica / avvisi richiesti · voice="+prefs.getBoolean("voice",true));boolean vibration=prefs.getBoolean("vibrate",true),direct=prefs.getBoolean("vibration_direct",false)||prefs.getBoolean("priority_vibration",true);if(AlertEvents.disconnectOnly(title)){nm.notify(2,notification(vibration&&!direct?AlertChannel.EXIT_HAPTIC:AlertChannel.ID,title,message,false));if(vibration&&direct)main.post(()->{if(running&&outputs!=null){String result=outputs.playDisconnectVibration();prefs.edit().putString("audio_result",result).apply();logAlert(title,result);}});else logAlert(title,vibration?"Doppia vibrazione nativa richiesta, nessun audio.":"Vibrazione disattivata, nessun audio.");return;}nm.notify(2,notification(AlertChannel.select(vibration,direct),title,message,false));main.post(()->{if(running&&outputs!=null)outputs.play(title,prefs.getBoolean("sound",true),prefs.getBoolean("voice",true),vibration&&direct,result->{prefs.edit().putString("audio_result",result).apply();logAlert(title,result);});});}
    private void saveCycle(CycleStats.Entry entry){if(entry==null)return;String line=DateFormat.getDateTimeInstance().format(new Date(entry.end))+" · "+(entry.seconds()/60)+" min "+(entry.seconds()%60)+" s · "+(entry.outcome.equals("end")?"fine osservata, non confermata":"possibile interruzione / dati persi")+(entry.partial?" · inizio non osservato":"")+(Double.isFinite(entry.peak)?" · max "+format(entry.peak,"°C"):"")+(Double.isFinite(entry.clogStart)?" · primo intasamento "+format(entry.clogStart,"%"):"")+(Double.isFinite(entry.clogEnd)?" · ultimo intasamento "+format(entry.clogEnd,"%"):"");String old=prefs.getString("history","");String[] lines=(line+"\n"+old).split("\n");StringBuilder b=new StringBuilder();for(int i=0;i<Math.min(50,lines.length);i++)b.append(lines[i]).append('\n');prefs.edit().putString("history",b.toString()).putString(CycleStats.KEY,CycleStats.append(prefs.getString(CycleStats.KEY,""),entry)).apply();}
    @Override public IBinder onBind(Intent i){return null;}
    @Override public void onDestroy(){synchronized(this){running=false;alive=false;vehicleSession=false;main.removeCallbacks(expireNotice);}if(parking!=null)parking.close();resetDiagnosticLink();main.removeCallbacks(watchdog);ConnectionLog.add(prefs,"Servizio arrestato");close();if(worker!=null)worker.interrupt();if(wake!=null&&wake.isHeld())wake.release();if(carType!=null&&carObserver!=null)carType.removeObserver(carObserver);if(outputs!=null){outputs.close();outputs=null;}prefs.edit().putBoolean("running",false).putBoolean("connected",false).putBoolean("car_projected",false).putString("status","Monitoraggio arrestato").putBoolean("adblue_live",false).remove("oil_can_request").putBoolean("oil_can_busy",false).remove("oil_time").remove("oil_status_time").remove("oil_pump_time").remove("oil_can_time").remove("oil_detail_time").remove("updated").apply();DpfWidget.update(this);stopForeground(STOP_FOREGROUND_REMOVE);super.onDestroy();}
}
