package it.stelvio.dpf;
import android.app.*;
import android.content.*;
import android.location.*;
import android.os.*;
import android.content.pm.ServiceInfo;
import android.content.pm.PackageManager;
import android.Manifest;
import java.util.Locale;

final class ParkingTracker implements LocationListener, SharedPreferences.OnSharedPreferenceChangeListener {
    final MonitorService host;
    final SharedPreferences p;
    final LocationManager lm;
    final Handler h=new Handler(Looper.getMainLooper());
    boolean linked,watching,closed;
    Location last,candidate;
    long lostAt;
    String car;
    final Runnable confirm=this::save;
    ParkingTracker(MonitorService s,SharedPreferences prefs){
        host=s;p=prefs;lm=s.getSystemService(LocationManager.class);
        p.registerOnSharedPreferenceChangeListener(this);
    }
    static boolean fine(Context c){return c.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED;}
    static boolean allowed(Context c){
        return fine(c)&&(Build.VERSION.SDK_INT<29||c.checkSelfPermission(Manifest.permission.ACCESS_BACKGROUND_LOCATION)==PackageManager.PERMISSION_GRANTED);
    }
    boolean enabled(){return !closed && p.getBoolean("park_auto",false)&&allowed(host);}
    void foreground(boolean gps){
        Notification n=host.notification("monitor","Monitoraggio FAP",gps?"Parcheggio automatico · GPS attivo":"Monitoraggio OBD",true);
        if(Build.VERSION.SDK_INT>=29)host.startForeground(1,n,ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE|(gps?ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION:0));
        else host.startForeground(1,n);
    }
    void start(){
        if(!enabled()||watching||lm==null)return;
        try{
            foreground(true);watching=true;
            lm.requestLocationUpdates(LocationManager.GPS_PROVIDER,5000L,0,this,Looper.getMainLooper());
        }catch(RuntimeException e){stop();ConnectionLog.add(p,"Parcheggio · GPS non disponibile");}
    }
    void stop(){
        h.removeCallbacks(confirm);candidate=null;last=null;
        if(watching){
            watching=false;
            try{lm.removeUpdates(this);}catch(RuntimeException ignored){}
            if(!closed)try{foreground(false);}catch(RuntimeException ignored){}
        }
    }
    void cancelSession(){linked=false;stop();}
    void close(){closed=true;p.unregisterOnSharedPreferenceChangeListener(this);stop();}
    public void onSharedPreferenceChanged(SharedPreferences sp,String key){
        if("park_auto".equals(key)||"model".equals(key)){
            stop();if(linked){car=p.getString("model","Stelvio");start();}
        }
    }
    void connected(){
        if(closed)return;
        linked=true;candidate=null;h.removeCallbacks(confirm);
        car=p.getString("model","Stelvio");start();
    }
    public void onLocationChanged(Location l){
        if(!enabled()){stop();return;}
        if(!watching || !l.hasAccuracy() || l.getAccuracy()>45)return;
        if(linked)last=new Location(l);
        else if(candidate!=null&&ParkingRule.moved(l.hasSpeed()?l.getSpeed():0,l.distanceTo(candidate),l.getAccuracy())){
            stop();ConnectionLog.add(p,"Parcheggio annullato · spostamento rilevato");
        }
    }
    public void onStatusChanged(String provider,int status,Bundle extras){}
    public void onProviderEnabled(String provider){}
    public void onProviderDisabled(String provider){last=null;}
    void lost(){
        linked=false;
        if(!enabled()||!watching){stop();return;}
        long age=last==null?-1:(SystemClock.elapsedRealtimeNanos()-last.getElapsedRealtimeNanos())/1000000L;
        if(last==null||!ParkingRule.usable(age,last.getAccuracy(),last.hasSpeed()?last.getSpeed():-1)){
            stop();ConnectionLog.add(p,"Parcheggio ignorato · GPS assente, impreciso o veicolo in movimento");return;
        }
        candidate=last;lostAt=System.currentTimeMillis()-age;
        long delay=ParkingRule.waitMs(p.getBoolean("park_confirm",true),p.getBoolean("eco_wait",false),p.getBoolean("auto",false));
        if(delay==0)save();else h.postDelayed(confirm,delay);
    }
    void save(){
        Location fix=candidate;stop();
        if(fix==null||linked||!enabled()||p.getBoolean("connected",false)||!car.equals(p.getString("model","Stelvio")))return;
        String pos=String.format(Locale.US,"%.6f,%.6f",fix.getLatitude(),fix.getLongitude());
        host.getSharedPreferences("private_parking",0).edit().putString(car,pos).putLong(car+"_at",lostAt)
            .putInt(car+"_accuracy",Math.round(fix.getAccuracy())).apply();
        ConnectionLog.add(p,"Parcheggio · posizione salvata sul telefono");
        host.parkingVoice(car);
        if(!p.getBoolean("park_notify",true))return;
        try{
            NotificationManager nm=host.getSystemService(NotificationManager.class);
            nm.createNotificationChannel(new NotificationChannel("parking",AppLanguage.tr(p,"Parcheggio"),NotificationManager.IMPORTANCE_DEFAULT));
            int flags=PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT;
            PendingIntent show=PendingIntent.getActivity(host,701,new Intent(host,ParkingActivity.class),flags);
            PendingIntent walk=PendingIntent.getActivity(host,702,ParkingActivity.map(pos,true),flags);
            nm.notify(701,new Notification.Builder(host,"parking").setSmallIcon(R.drawable.ic_dpf)
                .setContentTitle(car+" · "+AppLanguage.tr(p,"posizione salvata")).setContentText(AppLanguage.tr(p,"Possibile parcheggio")+" · "+ConnectionLog.date(lostAt))
                .setVisibility(Notification.VISIBILITY_PRIVATE).setLocalOnly(true).setContentIntent(show)
                .addAction(new Notification.Action.Builder(R.drawable.ic_dpf,AppLanguage.tr(p,"Portami all’auto"),walk).build())
                .setAutoCancel(true).build());
        }catch(RuntimeException ignored){ConnectionLog.add(p,"Parcheggio · notifica non disponibile");}
    }
}
