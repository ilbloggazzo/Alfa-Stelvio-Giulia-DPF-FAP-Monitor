package it.stelvio.dpf;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import androidx.annotation.NonNull;
import androidx.car.app.CarAppService;
import androidx.car.app.CarContext;
import androidx.car.app.Screen;
import androidx.car.app.Session;
import androidx.car.app.model.Action;
import androidx.car.app.model.CarIcon;
import androidx.car.app.model.CarColor;
import androidx.car.app.model.ForegroundCarColorSpan;
import androidx.core.graphics.drawable.IconCompat;
import android.text.SpannableString;
import android.text.Spanned;
import androidx.car.app.model.Pane;
import androidx.car.app.model.PaneTemplate;
import androidx.car.app.model.Row;
import androidx.car.app.model.Template;
import androidx.car.app.model.Tab;
import androidx.car.app.model.TabContents;
import androidx.car.app.model.TabTemplate;
import androidx.car.app.model.GridTemplate;
import androidx.car.app.model.GridItem;
import androidx.car.app.model.ItemList;
import androidx.car.app.constraints.ConstraintManager;
import androidx.car.app.validation.HostValidator;
import androidx.lifecycle.Lifecycle;
import androidx.lifecycle.LifecycleEventObserver;

/** Experimental projected, read-only view. Shares the phone's existing monitor service. */
public final class DpfCarService extends CarAppService {
    @NonNull @Override public HostValidator createHostValidator() {
        return new HostValidator.Builder(this)
                .addAllowedHosts(androidx.car.app.R.array.hosts_allowlist_sample)
                .build();
    }
    @NonNull @Override public Session onCreateSession() {
        return new Session() {
            @NonNull @Override public Screen onCreateScreen(@NonNull Intent intent) {
                return new DpfScreen(getCarContext());
            }
        };
    }

    private static final class DpfScreen extends Screen {
        private final SharedPreferences prefs;
        private final Handler handler = new Handler(Looper.getMainLooper());
        private boolean visible;
        private String activeTab="fap";
        private String lastRender = "";
        private final Runnable tick = new Runnable() {
            @Override public void run() {
                if (!visible) return;
                CarDashboard current=dashboard();
                String signature = signature(current);
                if (!signature.equals(lastRender)) invalidate();
                handler.postDelayed(this, 5000);
            }
        };
        DpfScreen(@NonNull CarContext context) {
            super(context);
            prefs = context.getApplicationContext().getSharedPreferences(MonitorService.PREF,0);
            getLifecycle().addObserver((LifecycleEventObserver)(owner,event)->{
                if (event == Lifecycle.Event.ON_START) {
                    visible = true;
                    handler.removeCallbacks(tick);
                    handler.post(tick);
                } else if (event == Lifecycle.Event.ON_STOP || event == Lifecycle.Event.ON_DESTROY) {
                    visible = false;
                    handler.removeCallbacks(tick);
                }
            });
        }
        private CarDashboard dashboard() {
            return new CarDashboard(prefs.getAll(),MonitorService.alive,System.currentTimeMillis());
        }
        private String signature(CarDashboard d){
            if(getCarContext().getCarAppApiLevel()<6)return String.join("\n",d.lines())+"|"+d.batteryPercent+"|"+AppLanguage.english(prefs);
            return activeTab+"|"+java.util.Arrays.deepToString(tiles(d))+"|"+AppLanguage.english(prefs);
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
                    {lang("Pressione / temp. olio","Oil pressure / temp"),oil?OilProbe.canDisplay(all,connected,now)+" · "+OilProbe.display(all,connected,now,"oil_can_temp","°C"):lang("Disattivato","Off")},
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
                return new String[][]{{lang("Errori / diagnosi","Faults / diagnostics"),lang("Apri app in sosta","Open phone app parked")},{lang("Impostazioni","Settings"),lang("Dal telefono in sosta","On phone while parked")},{lang("Connessione","Connection"),d.state==CarDashboard.State.STOPPED||d.state==CarDashboard.State.WAITING?lang("In attesa","Waiting"):d.state==CarDashboard.State.INCOMPLETE?lang("Dati incompleti","Incomplete data"):lang("Dati FAP ricevuti","DPF data received")},{lang("Versione","Version"),"2.2.16-beta"}};
            }
            return new String[][]{{lang("Stato FAP","DPF status"),d.state==CarDashboard.State.REGEN?lang("Possibile ciclo","Possible regen"):d.state==CarDashboard.State.NORMAL?lang("Ciclo non rilevato","No regen detected"):tr(d.status())},{lang("Intasamento","Soot load"),d.clog},{lang("Avanzamento","Progress"),d.progress},{lang("Temperatura","Temperature"),d.temp},{lang("Pressione FAP","DPF pressure"),d.pressure},{lang("Ultimo ciclo","Last cycle"),d.distance}};
        }
        private int[] tileIcons(){
            if("engine".equals(activeTab))return new int[]{R.drawable.ic_vehicle_battery,R.drawable.ic_adblue,R.drawable.ic_nav_motor,R.drawable.ic_nav_motor};
            if("stats".equals(activeTab))return new int[]{R.drawable.ic_nav_stats,R.drawable.ic_nav_error,R.drawable.ic_car_history,R.drawable.ic_car_history};
            if("info".equals(activeTab))return new int[]{R.drawable.ic_nav_error,R.drawable.ic_nav_settings,R.drawable.ic_ecu_bluetooth,R.drawable.ic_launcher_dpf};
            return new int[]{R.drawable.ic_dpf,R.drawable.ic_car_monitor,R.drawable.ic_nav_stats,R.drawable.ic_car_temp,R.drawable.ic_car_monitor,R.drawable.ic_car_history};
        }
        private Tab tab(String id,String title,int res){return new Tab.Builder().setContentId(id).setTitle(title).setIcon(icon(res)).build();}
        private Template tabbed(CarDashboard d){
            String[][] data=tiles(d);int[] images=tileIcons();
            int limit=getCarContext().getCarService(ConstraintManager.class).getContentLimit(ConstraintManager.CONTENT_LIMIT_TYPE_GRID);
            ItemList.Builder items=new ItemList.Builder();
            for(int i=0;i<Math.min(data.length,Math.max(1,limit));i++)items.addItem(new GridItem.Builder().setTitle(data[i][0]).setText(data[i][1]).setImage(dashboardIcon(data[i][1],images[i],("fap".equals(activeTab)&&(i==1||i==2))||("engine".equals(activeTab)&&i==0))).build());
            GridTemplate grid=new GridTemplate.Builder().setSingleList(items.build()).build();
            return new TabTemplate.Builder(new TabTemplate.TabCallback() {
                    @Override public void onTabSelected(@NonNull String id) {
                        if(!id.equals(activeTab)){activeTab=id;invalidate();}
                    }
                })
                .setHeaderAction(Action.APP_ICON)
                .addTab(tab("fap",lang("FAP","DPF"),R.drawable.ic_nav_monitor))
                .addTab(tab("stats",lang("Statistiche","Stats"),R.drawable.ic_nav_stats))
                .addTab(tab("engine",lang("Motore","Engine"),R.drawable.ic_nav_motor))
                .addTab(tab("info",lang("Altro","More"),R.drawable.ic_nav_settings))
                .setTabContents(new TabContents.Builder(grid).build()).setActiveTabContentId(activeTab).build();
        }
        // Host-compatible artwork only: the host still owns grid layout and text.
        private CarIcon dashboardIcon(String value,int res,boolean gauge){
            android.graphics.Bitmap b=android.graphics.Bitmap.createBitmap(128,128,android.graphics.Bitmap.Config.ARGB_8888);
            android.graphics.Canvas c=new android.graphics.Canvas(b);
            android.graphics.Paint p=new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
            p.setColor(0xff141a22);c.drawRoundRect(3,3,125,125,23,23,p);
            p.setStyle(android.graphics.Paint.Style.STROKE);p.setStrokeWidth(2);p.setColor(0xff343b45);c.drawRoundRect(4,4,124,124,22,22,p);
            p.setStyle(android.graphics.Paint.Style.FILL);
            if(gauge){
                double pct=Double.NaN;
                try{if(value.trim().endsWith("%"))pct=Double.parseDouble(value.replace("%","").trim().replace(',','.'));}catch(NumberFormatException ignored){}
                android.graphics.RectF arc=new android.graphics.RectF(17,17,111,111);
                p.setStyle(android.graphics.Paint.Style.STROKE);p.setStrokeWidth(9);p.setStrokeCap(android.graphics.Paint.Cap.ROUND);p.setColor(0xff404650);c.drawArc(arc,135,270,false,p);
                if(Double.isFinite(pct)&&pct>=0){p.setColor(0xffef454d);c.drawArc(arc,135,(float)(270*Math.min(100,pct)/100),false,p);}
                p.setStyle(android.graphics.Paint.Style.FILL);
            }
            android.graphics.drawable.Drawable drawable=androidx.core.content.ContextCompat.getDrawable(getCarContext(),res);
            if(drawable!=null){drawable=drawable.mutate();drawable.setTint(0xffef454d);int inset=gauge?43:32;drawable.setBounds(inset,inset,128-inset,128-inset);drawable.draw(c);}
            return new CarIcon.Builder(IconCompat.createWithBitmap(b)).build();
        }
        private CarIcon batteryIcon(double pct){return new CarIcon.Builder(IconCompat.createWithBitmap(BatteryGlyph.bitmap(pct))).build();}
        private CarIcon icon(int res) {
            return new CarIcon.Builder(IconCompat.createWithResource(getCarContext(),res)).build();
        }
        private CharSequence stateText(CarDashboard d) {
            SpannableString s=new SpannableString(AppLanguage.tr(prefs,d.status()));
            CarColor c=d.state==CarDashboard.State.REGEN?CarColor.YELLOW:
                d.state==CarDashboard.State.NORMAL||d.state==CarDashboard.State.CHECKING?CarColor.GREEN:CarColor.DEFAULT;
            s.setSpan(ForegroundCarColorSpan.create(c),0,s.length(),Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            return s;
        }
        @NonNull @Override public Template onGetTemplate() {
            CarDashboard dash=dashboard();String[] d=AppLanguage.options(prefs,dash.lines());
            lastRender=signature(dash);
            if(getCarContext().getCarAppApiLevel()>=6)return tabbed(dash);
            // Fixed row titles and count: refresh existing pane, do not push screens.
            Pane pane=new Pane.Builder()
                .addRow(new Row.Builder().setTitle(AppLanguage.tr(prefs,"Stato FAP")).setImage(icon(R.drawable.ic_launcher_dpf),Row.IMAGE_TYPE_SMALL).addText(stateText(dash)).addText(d[1]).build())
                .addRow(new Row.Builder().setTitle(AppLanguage.tr(prefs,"Filtro antiparticolato")).setImage(icon(R.drawable.ic_car_monitor),Row.IMAGE_TYPE_SMALL).addText(d[2]).addText(d[3]).build())
                .addRow(new Row.Builder().setTitle(AppLanguage.tr(prefs,"Sensori e ciclo")).setImage(icon(R.drawable.ic_car_temp),Row.IMAGE_TYPE_SMALL).addText(d[4]+" · "+d[5]).addText(d[6]+" · "+d[7]).build())
                .addRow(new Row.Builder().setTitle(AppLanguage.tr(prefs,"Batteria auto e AdBlue")).setImage(batteryIcon(dash.batteryPercent),Row.IMAGE_TYPE_SMALL).addText(d[8]).addText(d[9]).build())
                .build();
            return new PaneTemplate.Builder(pane).setTitle(AppLanguage.tr(prefs,"Alfa Stelvio / Giulia DPF FAP")).setHeaderAction(Action.APP_ICON).build();
        }
    }
}
