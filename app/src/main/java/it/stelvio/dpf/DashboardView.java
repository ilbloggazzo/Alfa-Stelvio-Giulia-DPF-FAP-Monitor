package it.stelvio.dpf;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.view.*;
import android.util.SparseArray;
import android.os.Handler;
import android.os.Looper;

/** Projection dashboard. No connection or ECU writes. */
public final class DashboardView extends View {
    private static final int FILTER=R.drawable.aa_filter, GAUGE=R.drawable.ic_car_monitor,
        TEMP=R.drawable.ic_car_temp, CLOCK=R.drawable.ic_car_history, CHART=R.drawable.ic_nav_stats,
        MOTOR=R.drawable.ic_nav_motor, BAT=R.drawable.ic_battery_outline, DROP=R.drawable.ic_adblue,
        OIL=R.drawable.aa_oil, ALERT=R.drawable.ic_nav_error, LINK=R.drawable.ic_settings_link,
        GEAR=R.drawable.ic_nav_settings;
    private static final int[] HOME_PICS={FILTER,GAUGE,TEMP,GAUGE,CLOCK,FILTER,OIL,MOTOR,TEMP,BAT,OIL};
    private static final int[] NAV={FILTER,CHART,MOTOR,ALERT,GEAR};
    private static final int[][] PICS={{FILTER,GAUGE,TEMP,GAUGE,CLOCK,FILTER},
        {FILTER,CHART,CLOCK,GAUGE,TEMP,CLOCK},{OIL,BAT,DROP,MOTOR,TEMP,BAT},
        {ALERT,MOTOR,CLOCK,ALERT,CHART,LINK},{LINK,ALERT,OIL,GAUGE,GEAR,MOTOR}};
    private static final int MUTED=0xffadb2bc,GREEN=0xff47da98,BLUE=0xff58b7ff;
    private float[] history=new float[5];
    private long started;
    private int direction,old;
    private String[][] previous;
    private float[] priorHistory;
    private final Paint brush=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final SparseArray<Drawable> art=new SparseArray<>();
    private final SharedPreferences prefs;
    private final Handler timer=new Handler(Looper.getMainLooper());
    private String[] names;
    private static final int WHITE=0xfffafbff;
    private int index;

    private String[][] cells;

    private float bar;
    private Bitmap models;
    private final Bitmap stelvio;
    private AutoPalette palette=new AutoPalette(true,0);
    private int finishIndex=-1;
    private final Rect source=new Rect();
    private final RectF target=new RectF();
    private final Paint imagePaint=new Paint(Paint.FILTER_BITMAP_FLAG);
    private String model,blueLabel,blueText,batteryLabel,batteryText;
    private void drawVehicle(Canvas c,float x,float y,float width){
        if(finishIndex==0 && "Stelvio".equals(model) && stelvio!=null){
            float u=width/116;
            target.set(x-102*u,y-32*u,x+122*u,y+32*u);
            c.drawBitmap(stelvio,null,target,imagePaint);
            return;
        }
        if(models==null)return;
        int half=models.getHeight()/2;
        int offset="Giulia".equals(model)?half:0;
        source.set(0,offset,models.getWidth(),offset+half);
        target.set(x,y-width/4,x+width,y+width/4);
        c.drawBitmap(models,source,target,imagePaint);
    }
    private boolean running;
    private final Runnable tick=new Runnable(){
        public void run(){if(running){refresh();timer.postDelayed(this,1000L);}}
    };
    public DashboardView(Context c){
        super(c);

        stelvio=BitmapFactory.decodeResource(c.getResources(),R.drawable.aa_stelvio,null);

        prefs=c.getSharedPreferences(MonitorService.PREF,0);
        // The entire dashboard is one focus target. Highlight only the current tab.
        setDefaultFocusHighlightEnabled(false);
        setFocusable(true);setFocusableInTouchMode(true);setClickable(true);
        refresh();
    }
    private final ProjectionGap gap=new ProjectionGap();
    private String phase;
    private final Runnable redraw=()->{if(running)refresh();};
    private final Runnable expire=()->{if(running)refresh();};
    private final SharedPreferences.OnSharedPreferenceChangeListener observer=(store,key)->{
        if(running && (AppLanguage.KEY.equals(key)||HomeTiles.key(true).equals(key)||HomeTiles.key(false).equals(key)||"oil_read".equals(key)||"model".equals(key)||AlfaTheme.key(store).equals(key)||"connected".equals(key)||"updated".equals(key)||"aa_first_miss".equals(key)
                ||"soc_time".equals(key)||"metrics_updated".equals(key)||"pressure_updated".equals(key)
                ||"km_time".equals(key)||"clog_updated".equals(key))){
            timer.removeCallbacks(redraw);timer.postDelayed(redraw,80L);
        }
    };
    void start(){stop();running=true;prefs.registerOnSharedPreferenceChangeListener(observer);tick.run();}
    void stop(){running=false;prefs.unregisterOnSharedPreferenceChangeListener(observer);timer.removeCallbacks(tick);timer.removeCallbacks(redraw);timer.removeCallbacks(expire);gap.clear();phase=null;}
    private void refresh(){
        names=new String[]{tr("FAP"),lang("Statistiche","Stats"),lang("Motore","Engine"),lang("Errori","Faults"),lang("Impostazioni","Settings")};
        java.util.Map<String,?> snapshot=prefs.getAll();
        long now=System.currentTimeMillis();
        boolean alive=MonitorService.alive;
        CarDashboard d=new CarDashboard(snapshot,alive,now);
        CarDashboard prior=running?gap.previous(snapshot,d,now):null;
        boolean held=prior!=null && index==0;
        boolean engineHeld=running&&ProjectionGap.engineGap(snapshot,alive,now);
        MotorReadings readings=new MotorReadings(snapshot,alive,engineHeld,now);
        timer.removeCallbacks(expire);
        if(prior!=null||engineHeld)timer.postDelayed(expire,5000L-(now-(Long)snapshot.get("aa_first_miss")));
        if(running){
            String next=prior!=null?"22380B mancante":d.state==CarDashboard.State.WAITING?"attesa":
                d.state==CarDashboard.State.STOPPED?"servizio fermo":
                d.state==CarDashboard.State.INCOMPLETE?"dati parziali":"letture valide";
            if(!next.equals(phase)){
                phase=next;
                Object stamp=snapshot.get("updated");
                ConnectionLog.add(prefs,"Android Auto "+BuildConfig.VERSION_NAME+" · "+next+" · connected="+snapshot.get("connected")
                    +" · eta ms="+(stamp instanceof Long?Long.toString(now-(Long)stamp):"-")+" · "+snapshot.get("status"));
            }
        }
        {
            model="Giulia".equals(snapshot.get("model"))?"Giulia":"Stelvio";
            int chosen=AlfaTheme.index(prefs);
            if(finishIndex!=chosen){
                palette=new AutoPalette(chosen==0,AlfaTheme.night[chosen]);
                BitmapFactory.Options opts=new BitmapFactory.Options();opts.inSampleSize=2;
                models=BitmapFactory.decodeResource(getResources(),AlfaLook.cars[chosen],opts);
                finishIndex=chosen;
            }
            ExtraSensors.TankReading tank=readings.tank;
            blueLabel=tank.valid()&&!tank.recent?lang("AdBlue · ultimo dato","AdBlue · last reading"):"AdBlue";
            blueText=tank.enabled?tank.value().replace("%"," %").replace("  %"," %"):lang("Disattivato","Off");
            double charge=readings.charge;
            batteryLabel=engineHeld?lang("Batt. prec.","Prev. batt."):lang("Batteria","Battery");
            boolean enabled=readings.batteryEnabled;
            batteryText=!enabled?lang("Disattivata","Off"):Double.isFinite(charge)?String.format(java.util.Locale.ITALIAN,"%.0f %%",charge):"— %";
        }
        history=new float[5];cells=tiles(d,snapshot,now,alive,readings);
        if(engineHeld&&index==2){
            for(int i:new int[]{0,1,3,4,5})
                if(!cells[i][1].startsWith("—")&&!cells[i][1].equals(lang("Disattivato","Off")))
                    cells[i][2]=lang("Ultimi dati","Last readings");
        }
        if(held){
            String label=lang("Ultimi dati","Last readings");
            cells[0][1]=prior.clog;cells[1][1]=label;cells[2][1]=prior.temp;
            cells[3][1]=prior.pressure;cells[4][1]=prior.distance;cells[5][1]=prior.progress;
            for(int j=0;j<6;j++)cells[j][2]=label;
            cells[1][2]=prior.state==CarDashboard.State.REGEN?prior.duration:lang("In attesa","Waiting");
        }
        if(index==0){
            if(engineHeld)for(int j:new int[]{6,7,8,9,10})
                if(!cells[j][1].startsWith("—")&&!cells[j][1].equals(lang("Disattivato","Off")))cells[j][2]=lang("Ultimi dati","Last readings");
            cells=HomeTiles.arrange(cells,HomeTiles.load(snapshot,readings.oilEnabled),!held&&d.state==CarDashboard.State.REGEN);
        }
        StringBuilder desc=new StringBuilder(names[index]);
        if(index==0)desc.append(", ").append(model).append(", ").append(blueLabel).append(" ").append(blueText).append(", ").append(batteryLabel).append(" ").append(batteryText);
        for(String[] pair: cells)desc.append(", ").append(pair[0]).append(" ").append(pair[1]);
        setContentDescription(desc.toString());
        invalidate();
    }
    private void select(int tab){
        int next=(tab+5)%5;
        if(next==index)return;
        old=index;previous=cells;priorHistory=history;
        direction=tab>index?1:-1;started=android.os.SystemClock.uptimeMillis();
        index=next;refresh();
    }
    boolean navigate(int key){
        switch(key){
            case KeyEvent.KEYCODE_DPAD_LEFT: case KeyEvent.KEYCODE_DPAD_UP:
            case KeyEvent.KEYCODE_NAVIGATE_PREVIOUS:select(index-1);return true;
            case KeyEvent.KEYCODE_DPAD_RIGHT: case KeyEvent.KEYCODE_DPAD_DOWN:
            case KeyEvent.KEYCODE_NAVIGATE_NEXT:select(index+1);return true;
            default:return false;
        }
    }
    @Override public boolean onKeyDown(int code,KeyEvent e){return navigate(code)||super.onKeyDown(code,e);}
    @Override public boolean onGenericMotionEvent(MotionEvent e){
        if(e.getActionMasked()==MotionEvent.ACTION_SCROLL){
            float delta=e.getAxisValue(MotionEvent.AXIS_SCROLL);
            if(delta==0)delta=e.getAxisValue(MotionEvent.AXIS_VSCROLL);
            if(delta!=0){select(index+(delta>0?-1:1));return true;}
        }
        return super.onGenericMotionEvent(e);
    }
    private float x0,y0;
    @Override public boolean onTouchEvent(MotionEvent e){
        if(e.getActionMasked()==MotionEvent.ACTION_DOWN){x0=e.getX();y0=e.getY();}
        if(e.getActionMasked()==MotionEvent.ACTION_UP && getWidth()>0){
            float dx=e.getX()-x0;
            if(Math.abs(dx)>getWidth()*.13f)select(index+(dx<0?1:-1));
            else if(y0>=getHeight()-bar&&e.getY()>=getHeight()-bar){select(Math.max(0,Math.min(4,(int)(5*e.getX()/getWidth()))));performClick();}
        }
        return true;
    }
    @Override public boolean performClick(){super.performClick();return true;}
    private void label(Canvas c,String s,float x,float mid,float size,float width,int color,boolean bold){
        brush.setTypeface(bold?Typeface.DEFAULT_BOLD:Typeface.DEFAULT);
        brush.setColor(color);brush.setTextSize(size);
        float w=brush.measureText(s);
        if(w>width)brush.setTextSize(size*width/w);
        c.drawText(s,x,mid-(brush.ascent()+brush.descent())/2,brush);
    }
    private String shortStatus(CarDashboard d){
        switch(d.state){
            case STOPPED:return lang("Inattivo","Inactive");
            case WAITING:return lang("In attesa","Waiting");
            case INCOMPLETE:return lang("Dati parziali","Partial data");
            case CHECKING:return lang("In verifica","Checking");
            default:return tr(d.status());
        }
    }
    private String tr(String s){return AppLanguage.tr(prefs,s);}
    private String lang(String it,String en){return AppLanguage.english(prefs)?en:tr(it);}
    private static double number(String value){
        try{return Double.parseDouble(value.replace("%","").replace("km","").trim().replace(',','.'));}
        catch(Exception ex){return Double.NaN;}
    }
    private String[][] tiles(CarDashboard d,java.util.Map<String,?> all,long now,boolean alive,MotorReadings readings){
        boolean linked=alive&&Boolean.TRUE.equals(all.get("connected"));
        boolean normal=d.state==CarDashboard.State.NORMAL, regen=d.state==CarDashboard.State.REGEN;
        String link=normal||regen?lang("Connessa","Connected"):shortStatus(d);
        boolean oil=Boolean.TRUE.equals(all.get("oil_read"));
        String off=lang("Disattivato","Off"),phone=lang("Configura sul telefono","Configure on phone");
        if(index==1){
            long since=prefs.getLong("profile_since",0);
            String raw=prefs.getString(CycleStats.KEY,"");
            int count=0,n=0;double sum=0,seconds=0,peak=Double.NEGATIVE_INFINITY;
            for(CycleStats.Entry e:CycleStats.parse(raw)){
                if(e.start<since||e.partial||!"end".equals(e.outcome))continue;
                count++;seconds+=e.seconds();
                if(Double.isFinite(e.peak))peak=Math.max(peak,e.peak);
                if(e.km>0&&e.km<3000){if(n<5)history[n]=(float)e.km;sum+=e.km;n++;}
            }
            double[] range=normal?ProStats.estimate(raw,since,number(d.distance)):null;
            String observed=lang("Cicli completi osservati","Full observed cycles");
            return new String[][]{
                {lang("Prossima rigenerazione","Next regeneration"),range==null?"— km":fmt("%.0f–%.0f km",range[0],range[1]),lang("Stima su almeno 5 cicli","Estimate from 5+ cycles")},
                {lang("Ultime rigenerazioni","Recent regenerations"),n>0?"":"—",lang("Distanze in km","Distances in km")},
                {lang("Cicli osservati","Observed cycles"),""+count,observed},
                {lang("Distanza media","Average distance"),n>0?fmt("%.0f km",sum/n):"— km",lang("Tra i cicli","Between cycles")},
                {lang("Temperatura massima","Peak temperature"),Double.isFinite(peak)?fmt("%.0f °C",peak):"— °C",observed},
                {lang("Durata media","Mean duration"),count>0?fmt("%.1f min",seconds/count/60):"— min",observed}};
        }
        if(index==2){

            String extra=readings.extraEnabled?lang("Sensore aggiuntivo","Extra sensor"):lang("Sensori disattivati","Sensors off");
            return new String[][]{
                {lang("Pressione olio","Oil pressure"),oil?readings.pressure:off,
                 oil?lang("Sperimentale · livello ","Experimental · level ")+readings.level:phone},
                {lang("Batteria auto","Car battery"),batteryText,lang("Stato di carica IBS","IBS state of charge")},
                {lang("Livello AdBlue","AdBlue level"),blueText,blueLabel},
                {lang("Regime motore","Engine speed"),readings.rpm,extra},
                {lang("Liquido refrigerante","Coolant"),readings.coolant,extra},
                {lang("Tensione OBD","OBD voltage"),readings.volts,lang("Alimentazione lettore","Adapter supply")}};
        }
        if(index==3){
            long stamp=prefs.getLong("dtc_scan_time",0);
            boolean valid=stamp>0&&ExtraSensors.tankProfile(all).equals(all.get("dtc_scan_profile"));
            String report=valid?lang("Ultima scansione","Last scan"):lang("Nessuna scansione","No scan");
            return new String[][]{
                {lang("Diagnostica OBD","OBD diagnostics"),valid?lang("Report salvato","Saved report"):lang("In attesa","Waiting"),lang("Sul telefono in sosta","On phone while parked")},
                {lang("DTC confermati","Confirmed DTCs"),valid?tr(prefs.getString("dtc_summary_0","—")):"—",report},
                {lang("DTC in attesa","Pending DTCs"),valid?tr(prefs.getString("dtc_summary_1","—")):"—",report},
                {lang("DTC permanenti","Permanent DTCs"),valid?tr(prefs.getString("dtc_summary_2","—")):"—",report},
                {lang("Ultimo report","Last report"),valid?new java.text.SimpleDateFormat("dd/MM/yy HH:mm",java.util.Locale.ITALY).format(new java.util.Date(stamp)):"—",report},
                {lang("Stato ECU","ECU status"),link,lang("Monitoraggio FAP","DPF monitoring")}};
        }
        if(index==4){
            String mode=prefs.getString("transport","ble");
            boolean audio=prefs.getBoolean("priority_audio",true),vib=prefs.getBoolean("priority_vibration",true);
            return new String[][]{
                {lang("Connessione OBD","OBD link"),AdapterConfig.classic(mode)?"Bluetooth":AdapterConfig.wifi(mode)?"Wi-Fi":"BLE",linked?lang("Collegato","Connected"):lang("Non collegato","Disconnected")},
                {lang("Avvisi prioritari","Priority alerts"),audio||vib?lang("Attivi","On"):off,audio&&vib?lang("Audio e vibrazione","Audio and vibration"):audio?tr("Audio"):vib?lang("Vibrazione","Vibration"):phone},
                {"Oil Monitor",oil?lang("Sperimentale","Experimental"):off,phone},
                {lang("Frequenza lettura","Reading rate"),tr(PollSchedule.profile(PollSchedule.values(all))),phone},
                {lang("Tema","Theme"),AlfaTheme.names[Math.max(0,finishIndex)],lang("Interfaccia notturna","Night interface")},
                {lang("Versione app","App version"),BuildConfig.VERSION_NAME,"Android Auto"}};
        }
        return new String[][]{
            {lang("Intasamento FAP","DPF soot load"),d.clog,lang("Dato ECU","ECU reading")},
            {lang("Stato rigenerazione","Regeneration"),normal?lang("Inattiva","Inactive"):regen?tr("In corso"):shortStatus(d),regen?tr("Tempo trascorso")+"  "+d.duration:normal?lang("Monitoraggio attivo","Monitoring active"):lang("Monitoraggio FAP","DPF monitoring")},
            {lang("Temperatura FAP","DPF temperature"),d.temp,lang("Temperatura rilevata","Temperature reading")},
            {lang("Pressione differenziale","Differential pressure"),d.pressure,lang("Filtro antiparticolato","Particulate filter")},
            {lang("Ultima rigenerazione","Last regeneration"),d.distance,lang("Distanza dall’ultimo ciclo","Since last cycle")},
            {lang("Avanzamento ciclo","Cycle progress"),d.progress,normal?lang("Nessun ciclo in corso","No cycle detected"):lang("Avanzamento ECU","ECU progress")},
            {tr("Pressione olio"),oil?readings.pressure:off,tr("Oil Monitor · sperimentale")},
            {tr("Regime motore"),readings.extraEnabled?readings.rpm:off,readings.extraEnabled?tr("Sensore aggiuntivo"):phone},
            {tr("Liquido refrigerante"),readings.extraEnabled?readings.coolant:off,readings.extraEnabled?tr("Sensore aggiuntivo"):phone},
            {tr("Tensione OBD"),readings.volts,tr("Alimentazione lettore")},
            {tr("Livello olio ECU"),oil?readings.level:off,tr("Oil Monitor · sperimentale")}};
    }
    private String fmt(String pattern,Object... args){return String.format(AppLanguage.locale(prefs),pattern,args);}
    private void box(Canvas c,float x,float y,float w,float h,float r,int color){
        if(w<=0||h<=0)return;
        brush.setColor(color);c.drawRoundRect(x,y,x+w,y+h,r,r,brush);
    }
    private void icon(Canvas c,int id,float x,float y,float size,int color){
        Drawable d=art.get(id);
        if(d==null){d=getContext().getDrawable(id).mutate();art.put(id,d);}
        d.setTint(color);float r=size/2;
        d.setBounds(Math.round(x-r),Math.round(y-r),Math.round(x+r),Math.round(y+r));d.draw(c);
    }
    private void center(Canvas c,String s,float x,float y,float size,float width,int color,boolean bold){
        brush.setTypeface(bold?Typeface.DEFAULT_BOLD:Typeface.DEFAULT);brush.setTextSize(size);
        float len=Math.min(width,brush.measureText(s));
        label(c,s,x-len/2,y,size,width,color,bold);
    }
    private void header(Canvas c,float w,float u){
        icon(c,R.drawable.ic_dpf,36*u,41*u,57*u,palette.accent);
        float start=72*u;
        label(c,"Alfa "+model,start,27*u,29*u,w-592*u,WHITE,true);
        label(c,"DPF / FAP Monitor",start,57*u,17*u,w-592*u,WHITE,false);
        box(c,start,73*u,110*u,3*u,1*u,palette.accent);
        float a=w-504*u,b=w-375*u;
        label(c,blueLabel,a,21*u,17*u,115*u,MUTED,false);
        label(c,blueText,a,53*u,25*u,112*u,BLUE,true);
        label(c,batteryLabel,b,21*u,17*u,89*u,MUTED,false);
        label(c,batteryText,b,53*u,25*u,89*u,WHITE,true);
        drawVehicle(c,w-143.05f*u,41*u,136*u);
    }
    private void page(Canvas c,int tab,String[][] data,float[] hist,float w,float h,float u){
        float cw=(w-22*u)/2,ch=(h-156*u)/3;
        for(int i=0;i<6;i++){
            float x=7*u+i%2*(cw+8*u),y=84*u+i/2*(ch+6*u),l=x+61*u,room=cw-74*u;
            String[] row=data[i];
            int id=tab==0?Integer.parseInt(row[3]):i;
            boolean cycle=tab==0&&"1".equals(row[4]);
            boolean hot=cycle&&(id==HomeTiles.STATE||id==HomeTiles.PROGRESS);
            boolean highlight=!cycle&&i==0;
            boolean meter=tab==0&&id==HomeTiles.CLOG;
            boolean big=tab==0&&id==HomeTiles.PROGRESS&&Double.isFinite(number(row[1]));
            int orange=0xffff963e;
            float edge=hot?2*u:highlight?1.8f*u:u;
            box(c,x,y,cw,ch,15*u,hot?orange:highlight?palette.border:0xff41454e);
            box(c,x+edge,y+edge,cw-2*edge,ch-2*edge,14*u,hot?0xff211207:0xff000000);
            icon(c,tab==0?HOME_PICS[id]:PICS[tab][i],x+31*u,y+.48f*ch,36*u,hot?orange:highlight?palette.accent:WHITE);
            int color=row[1].startsWith("—")?MUTED:hot?orange:tab==2&&i==2?BLUE:((tab==0&&id==HomeTiles.STATE&&row[1].equals(lang("Inattiva","Inactive")))||
              (tab==3&&i==5&&row[1].equals(lang("Connessa","Connected")))||(tab==4&&i==1&&row[1].equals(lang("Attivi","On"))))?GREEN:WHITE;
            label(c,row[0],l,y+.207f*ch,18*u,room,WHITE,true);
            if(big){
                boolean stale=row[2].equals(tr("Ultimi dati"));
                float width=room-9*u,top=y+ch*.75f;
                double amount=Math.max(0,Math.min(100,number(row[1])));
                label(c,row[1],l,y+ch*.51f,34*u,stale?room*.56f:room,color,true);
                if(stale)label(c,row[2],l+room*.59f,y+ch*.51f,14*u,room*.4f,MUTED,false);
                box(c,l,top,width,13*u,6.5f*u,hot?0xff56321d:0xff30343c);
                box(c,l,top,width*(float)amount/100,13*u,6.5f*u,hot?orange:stale?MUTED:palette.accent);
                continue;
            }
            if(tab==1&&i==1&&hist[0]>0){
                float max=1;int n=0;
                for(float k:hist)if(k>0){max=Math.max(k,max);n++;}
                float step=room/5;
                for(int j=0;j<n;j++){
                    float v=hist[n-1-j],height=ch*.22f*v/max,cx=l+step*(j+.5f);
                    box(c,cx-step*.28f,y+.72f*ch-height,step*.56f,height,3*u,j==n-1?palette.accent:0xff858994);
                    center(c,fmt("%.0f",v),cx,y+.395f*ch,11*u,step-2*u,WHITE,false);
                }
            }else label(c,row[1],l,y+.52f*ch,28*u,room,color,true);
            label(c,row[2],l,y+.815f*ch,15*u,room-(meter?110*u:0),MUTED,false);
            if(meter){
                double v=number(row[1]);float left=l+room-101*u,top=y+.815f*ch-3*u;
                box(c,left,top,100*u,6*u,3*u,0xff363940);
                if(v>0)box(c,left,top,(float)Math.min(100,v)*u,6*u,3*u,palette.accent);
            }
        }
    }
    @Override protected void onDraw(Canvas c){
        float w=getWidth(),h=getHeight();
        if(w<80||h<60)return;
        c.drawColor(0xff000000);
        float u=Math.min(w/766f,h/466f);
        bar=51*u;header(c,w,u);
        float f=(android.os.SystemClock.uptimeMillis()-started)/235f;
        if(previous!=null&&f<1){
            float offset=direction*w*(1-f)*(1-f);
            c.save();c.translate(offset-direction*w,0);page(c,old,previous,priorHistory,w,h,u);c.restore();
            c.save();c.translate(offset,0);page(c,index,cells,history,w,h,u);c.restore();
            postInvalidateOnAnimation();
        }else{previous=null;page(c,index,cells,history,w,h,u);}
        float top=h-bar,step=(w-12*u)/5;
        box(c,2*u,top-3*u,w-4*u,49*u,12*u,0xff41454e);
        box(c,3*u,top-2*u,w-6*u,47*u,11*u,0xff000000);
        for(int i=0;i<5;i++){
            float x=6*u+i*step,cy=top+21*u;
            if(i==index){
                box(c,x+3*u,top+u,step-6*u,41*u,10*u,isFocused()?palette.accent:palette.idle);
                float rim=isFocused()?2*u:u;
                box(c,x+3*u+rim,top+u+rim,step-6*u-2*rim,41*u-2*rim,10*u-rim,palette.fill);
            }
            if(i>0)box(c,x,top+9*u,u,25*u,0,0xff383a40);
            brush.setTypeface(i==index?Typeface.DEFAULT_BOLD:Typeface.DEFAULT);
            brush.setTextSize(15*u);
            float len=Math.min(step-44*u,brush.measureText(names[i]));
            float left=x+(step-len-29*u)/2;
            icon(c,NAV[i],left+11*u,cy,22*u,WHITE);
            label(c,names[i],left+29*u,cy,15*u,len,WHITE,i==index);
        }
    }
}
