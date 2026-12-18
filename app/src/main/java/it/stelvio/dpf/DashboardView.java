package it.stelvio.dpf;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.view.*;
import android.util.SparseArray;
import android.os.Handler;
import android.os.Looper;

/** The phone and the projection use exactly the same renderer. No connection or ECU writes. */
public final class DashboardView extends View {
    private static final String[] IDS={"fap","stats","engine","info"};
    private final Paint brush=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final SparseArray<Drawable> art=new SparseArray<>();
    private final SharedPreferences prefs;
    private final Handler timer=new Handler(Looper.getMainLooper());
    private final String[] names;
    private static final int RED=0xffff5361, WHITE=0xfffafbff;
    private int index;
    private String activeTab=IDS[0];
    private String[][] cells;
    private int[] icons;
    private float bar;
    private final Bitmap models;
    private final Rect source=new Rect();
    private final RectF target=new RectF();
    private final Paint imagePaint=new Paint(Paint.FILTER_BITMAP_FLAG);
    private final Drawable drop;
    private String model,blueLabel,blueText,batteryLabel,batteryText;
    private double charge;
    private void drawVehicle(Canvas c,float x,float y,float width){
        if(models==null)return;
        int half=models.getHeight()/2;
        int offset="Giulia".equals(model)?half:0;
        source.set(0,offset,models.getWidth(),offset+half);
        target.set(x,y-width/4,x+width,y+width/4);
        c.drawBitmap(models,source,target,imagePaint);
    }
    private void drawDrop(Canvas c,float x,float y,float u){
        drop.setBounds(Math.round(x-22*u),Math.round(y-22*u),Math.round(x+22*u),Math.round(y+22*u));
        drop.draw(c);
    }
    private boolean running;
    private final Runnable tick=new Runnable(){
        public void run(){if(running){refresh();timer.postDelayed(this,5000L);}}
    };
    public DashboardView(Context c){
        super(c);
        BitmapFactory.Options opts=new BitmapFactory.Options();
        opts.inSampleSize=2;
        models=BitmapFactory.decodeResource(c.getResources(),R.drawable.fap_models,opts);
        drop=c.getDrawable(R.drawable.ic_adblue).mutate();
        drop.setTint(0xff55bcff);
        prefs=c.getSharedPreferences(MonitorService.PREF,0);
        names=new String[]{"FAP",lang("Statistiche","Stats"),lang("Motore","Engine"),lang("Altro","More")};
        setFocusable(true);setFocusableInTouchMode(true);setClickable(true);
        refresh();
    }
    void start(){stop();running=true;tick.run();}
    void stop(){running=false;timer.removeCallbacks(tick);}
    private void refresh(){
        java.util.Map<String,?> snapshot=prefs.getAll();
        long now=System.currentTimeMillis();
        boolean alive=MonitorService.alive;
        CarDashboard d=new CarDashboard(snapshot,alive,now);
        if(index==0){
            model="Giulia".equals(snapshot.get("model"))?"Giulia":"Stelvio";
            ExtraSensors.TankReading tank=new ExtraSensors.TankReading(snapshot,alive,now);
            blueLabel=tank.valid()&&!tank.recent?lang("AdBlue · ultimo dato","AdBlue · last reading"):"AdBlue";
            blueText=tank.enabled?tank.value().replace("%"," %").replace("  %"," %"):lang("Disattivato","Off");
            charge=d.batteryPercent;
            batteryLabel=lang("Batteria","Battery");
            boolean enabled=!Boolean.FALSE.equals(snapshot.get("battery_read"))&&!Boolean.FALSE.equals(snapshot.get("battery_soc"));
            batteryText=!enabled?lang("Disattivata","Off"):Double.isFinite(charge)?String.format(java.util.Locale.ITALIAN,"%.0f %%",charge):"— %";
        }
        cells=tiles(d);icons=tileIcons();
        StringBuilder desc=new StringBuilder(names[index]);
        if(index==0)desc.append(", ").append(model).append(", ").append(blueLabel).append(" ").append(blueText).append(", ").append(batteryLabel).append(" ").append(batteryText);
        for(String[] pair: cells)desc.append(", ").append(pair[0]).append(" ").append(pair[1]);
        setContentDescription(desc.toString());
        invalidate();
    }
    private void select(int tab){
        index=(tab+4)%4;activeTab=IDS[index];refresh();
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
            else if(y0>=getHeight()-bar&&e.getY()>=getHeight()-bar){select(Math.max(0,Math.min(3,(int)(4*e.getX()/getWidth()))));performClick();}
        }
        return true;
    }
    @Override public boolean performClick(){super.performClick();return true;}
    private void header(Canvas c,float w,float u){
        float third=w/3, cy=55*u;
        float photoW=164*u, left=15*u;
        drawVehicle(c,left,cy,photoW);
        label(c,model,left+photoW+8*u,cy,26*u,third-left-photoW-14*u,WHITE,true);
        brush.setColor(0xff333841);
        for(int i=1;i<=2;i++)
            c.drawRoundRect(i*third-1*u,25*u,i*third+1*u,85*u,u,u,brush);
        float ax=third+third*.145f, bx=2*third+third*.145f;
        drawDrop(c,ax,cy,u);
        float room=third*.855f-48*u;
        label(c,blueLabel,ax+39*u,34*u,21*u,room,0xffcbd3df,false);
        label(c,blueText,ax+39*u,71*u,34*u,room,WHITE,true);
        int color=Double.isFinite(charge)?0xff58daad:0xff9caab9;
        brush.setColor(color);
        c.drawRoundRect(bx-24*u,cy-14*u,bx+20*u,cy+14*u,5*u,5*u,brush);
        c.drawRoundRect(bx+21*u,cy-6*u,bx+25*u,cy+6*u,2*u,2*u,brush);
        brush.setColor(0xff0e1014);
        c.drawRoundRect(bx-21*u,cy-11*u,bx+17*u,cy+11*u,3*u,3*u,brush);
        if(charge>0 && Double.isFinite(charge)){
            brush.setColor(color);
            c.drawRoundRect(bx-18*u,cy-8*u,bx+(-18+32*(float)Math.min(100,charge)/100)*u,cy+8*u,2*u,2*u,brush);
        }
        label(c,batteryLabel,bx+39*u,34*u,21*u,room,0xffcbd3df,false);
        label(c,batteryText,bx+39*u,71*u,34*u,room,WHITE,true);
    }
    private void label(Canvas c,String s,float x,float mid,float size,float width,int color,boolean bold){
        brush.setTypeface(bold?Typeface.DEFAULT_BOLD:Typeface.DEFAULT);
        brush.setColor(color);brush.setTextSize(size);
        float w=brush.measureText(s);
        if(w>width)brush.setTextSize(size*width/w);
        c.drawText(s,x,mid-(brush.ascent()+brush.descent())/2,brush);
    }
    @Override protected void onDraw(Canvas c){
        float w=getWidth(),h=getHeight();
        if(w<80||h<60)return;
        c.drawColor(0xff0e1014);
        float u=Math.min(w/900f,h/470f);
        bar=74*u;
        float gap=12*u,tw=w/4,footer=h-bar,bottom=h-gap;
        for(int i=0;i<4;i++){
            int ink=i==index?WHITE:0xffaeb6c4;
            if(i==index){
                brush.setColor(0xff31191e);
                c.drawRoundRect(i*tw+gap,footer,(i+1)*tw-gap,bottom,12*u,12*u,brush);
                brush.setColor(RED);
                c.drawRoundRect(i*tw+gap*2,bottom-4*u,(i+1)*tw-gap*2,bottom,2*u,2*u,brush);
            }
            brush.setTypeface(Typeface.DEFAULT_BOLD);brush.setTextSize(27*u);
            float left=(i+.5f)*tw-brush.measureText(names[i])/2;
            label(c,names[i],Math.max(i*tw+gap,left),(footer+bottom)*.5f,27*u,tw-2*gap,ink,true);
        }
        float top=index==0?100*u:0;
        if(index==0)header(c,w,u);
        int cols=cells.length/2;
        float cw=(w-(cols+1)*gap)/cols,ch=(h-bar-top-3*gap)/2;
        for(int i=0;i<cells.length;i++){
            float x=gap+(i%cols)*(cw+gap), y=top+gap+(i/cols)*(ch+gap);
            brush.setColor(0xff22262e);
            c.drawRoundRect(x,y,x+cw,y+ch,18*u,18*u,brush);
            Drawable icon=art.get(icons[i]);
            if(icon==null){
                icon=getContext().getDrawable(icons[i]).mutate();
                icon.setTint(RED);art.put(icons[i],icon);
            }
            float l=x+19*u,m=y+.27f*ch;
            icon.setBounds(Math.round(l),Math.round(m-17*u),Math.round(l+34*u),Math.round(m+17*u));
            icon.draw(c);
            label(c,cells[i][0],l+45*u,m,24*u,cw-80*u,0xffd0d5df,false);
            label(c,cells[i][1],l,y+.68f*ch,46*u,cw-38*u,WHITE,true);
        }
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
    private String lang(String it,String en){return AppLanguage.english(prefs)?en:it;}
    private String[][] tiles(CarDashboard d){
        long now=System.currentTimeMillis();
        java.util.Map<String,?> all=prefs.getAll();
        if("engine".equals(activeTab)){
            boolean connected=MonitorService.alive&&prefs.getBoolean("connected",false);
            boolean oil=prefs.getBoolean("oil_read",false);
            return new String[][]{{lang("Batteria auto","Battery"),Double.isFinite(d.batteryPercent)?String.format(java.util.Locale.ITALIAN,"%.0f %%",d.batteryPercent):"— %"},
                {"AdBlue",d.adblue.startsWith("AdBlue: ")?d.adblue.substring(8):d.adblue},
                {lang("Pressione / temp. olio","Oil pressure / temp"),oil?OilProbe.canDisplay(all,connected,now)+" · — °C":lang("Disattivato","Off")},
                {lang("Livello / degrado · sosta","Oil level / degradation · parked"),oil?OilProbe.display(all,connected,now,"oil_level","mm")+" · "+OilProbe.display(all,connected,now,"oil_degrade","%"):lang("Disattivato","Off")}};
        }
        if("stats".equals(activeTab)){
            int ended=0,interrupted=0,n=0;double sum=0;
            long since=prefs.getLong("profile_since",0);
            String raw=prefs.getString(CycleStats.KEY,"");
            for(CycleStats.Entry e:CycleStats.parse(raw)){
                if(e.start<since)continue;
                if(e.outcome.equals("end")){ended++;if(!e.partial&&Double.isFinite(e.km)&&e.km>0&&e.km<3000){sum+=e.km;n++;}}
                else interrupted++;
            }
            return new String[][]{{lang("Fine osservata","Observed end"),Integer.toString(ended)},{lang("Possibili interruzioni","Possible interruptions"),Integer.toString(interrupted)},{lang("Distanza media ECU","Mean ECU distance"),n>0?String.format(java.util.Locale.ITALIAN,"%.0f km",sum/n):"—"},{lang("Ultimo ciclo (ECU)","Last cycle (ECU)"),d.distance}};
        }
        if("info".equals(activeTab)){
            return new String[][]{{lang("Errori / diagnosi","Faults / diagnostics"),lang("Apri app in sosta","Open phone app parked")},{lang("Impostazioni","Settings"),lang("Dal telefono in sosta","On phone while parked")},{lang("Connessione","Connection"),d.state==CarDashboard.State.STOPPED||d.state==CarDashboard.State.WAITING?lang("In attesa","Waiting"):d.state==CarDashboard.State.INCOMPLETE?lang("Dati incompleti","Incomplete data"):lang("Dati FAP ricevuti","DPF data received")},{lang("Versione","Version"),"2.2.21"}};
        }
        return new String[][]{{lang("Stato FAP","DPF status"),d.state==CarDashboard.State.REGEN?lang("Possibile ciclo","Possible regen"):d.state==CarDashboard.State.NORMAL?lang("Nessun ciclo","No regen detected"):shortStatus(d)},{lang("Intasamento","Soot load"),d.clog},{lang("Avanzamento","Progress"),d.progress},{lang("Temperatura","Temperature"),d.temp},{lang("Pressione FAP","DPF pressure"),d.pressure},{lang("Ultimo ciclo","Last cycle"),d.distance}};
    }
    private int[] tileIcons(){
        if("engine".equals(activeTab))return new int[]{R.drawable.ic_vehicle_battery,R.drawable.ic_adblue,R.drawable.ic_nav_motor,R.drawable.ic_nav_motor};
        if("stats".equals(activeTab))return new int[]{R.drawable.ic_nav_stats,R.drawable.ic_nav_error,R.drawable.ic_car_history,R.drawable.ic_car_history};
        if("info".equals(activeTab))return new int[]{R.drawable.ic_nav_error,R.drawable.ic_nav_settings,R.drawable.ic_ecu_bluetooth,R.drawable.ic_launcher_dpf};
        return new int[]{R.drawable.ic_dpf,R.drawable.ic_car_monitor,R.drawable.ic_nav_stats,R.drawable.ic_car_temp,R.drawable.ic_car_monitor,R.drawable.ic_car_history};
    }
    
}
