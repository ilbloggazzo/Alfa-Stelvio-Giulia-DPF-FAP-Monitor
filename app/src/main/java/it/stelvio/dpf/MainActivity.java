package it.stelvio.dpf;
import android.Manifest;
import android.app.*;
import android.bluetooth.*;
import android.bluetooth.le.*;
import android.content.*;
import android.companion.*;
import android.content.pm.PackageManager;
import android.graphics.*; import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.util.*;
import androidx.car.app.connection.CarConnection;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.Observer;

public class MainActivity extends Activity {
    private Button notificationAccess;
    static volatile boolean visible=false,diagnosticsVisible=false;
    static volatile long diagnosticsEpoch=0;
    private TextView[] dtcCounts; private LinearLayout dtcRows; private Button dtcRead,dtcClear; private TextView dtcSnapshot; private String dtcRenderKey="";
    private TextView autoDiagnostic,connectionHistory,cycleTimer,cycleDetails,modelLabel,periodStats; private LiveTempChart liveTemp; private LinearLayout liveCard; private TextView volts,rpm,coolant,batterySoc,batteryVoltage,batteryDetailSoc,batteryDetailVoltage,batteryDetailNote,batteryTitle,batteryConnection,ecuSubtitle,adblueValue,adblueNote; private ProgressBar adblueBar; private ImageView batteryCar,ecuIcon; private BatteryGlyph batteryGlyph,batteryDetailGlyph; private LinearLayout batteryCard;
    private LinearLayout homeOil,wideBlue,pairedHome;
    private TextView smallBlueValue,smallBlueNote;
    private ProgressBar smallBlueBar;
    private TextView homeBar,homeAge;
    private TextView quality,estimate,streak; private LinearLayout extraPanel,oilPanel; private TextView oilValue,oilNote,oilTemp,oilLevel,oilDegrade,oilSince,oilNext,oilMinMax; private LiveTempChart oilPressureChart,oilTemperatureChart;
    private String pendingOrigin="Apertura app";
    private LinearLayout motorPage,errorPage,heroCard; private TextView dtcStatus,cycleProgress,historySummary; private ProgressBar regenBar; private Boolean lastHeroFocus=null; private int historyFilter=0; private String historyRenderKey=""; private TextView residualStat, reductionStat, sessionSummary, alertHistory, sessionHistory; private LinearLayout connectionCard,outlookCard;
    private int BG=0xff0d1015,CARD=0xff151c24,WHITE=0xfff6f7f9,MUTED=0xffa1aab7,GREEN=0xff51c98b,ACCENT=0xffef454d; private Gauge gauge; private TextView historyCount; private boolean activeGauge; private AlertOutput outputs; private TextView audioStatus, carStatus, lastAudio; private LiveData<Integer> carType; private Observer<Integer> carObserver; private volatile boolean projected=false; private Switch auto; private TextView state;
    private SharedPreferences p; private LinearLayout root; private LinearLayout dashboard,historyPage,settingsPage,statsPage; private TextView statCount,statEnd,statLost,statDuration,statPeak,statDistance; private CycleChart cycleChart; private ImageView logo; private String statsCache=null; private ScrollView scroll; private NavItem[] nav; private int page; private TextView status,adapter,clog,progress,temp,km,pressure,history,updated,readStatus; private Button start,stop; private final Handler h=new Handler(Looper.getMainLooper());
    private AlertDialog donationDialog;
    private AlertDialog analyticsNotice; private TextView analyticsStatus; private Switch analyticsSwitch; private boolean analyticsUiUpdate;
    private AlertDialog updateDialog;
    private TextView updateStatus;
    private volatile long updateEpoch=0;
    private volatile boolean updateResumed=false;
    private boolean updateBusy=false;
    private final Runnable updateCheck=()->checkUpdates(false);

    private String donationLink="";
    private AlertDialog communityDialog;
    private final Runnable donationCheck=()->{if(!maybeInvite()&&!inviting()&&getSharedPreferences("community_notice",MODE_PRIVATE).getBoolean("shown",false))maybeDonation();};
    @Override public void onWindowFocusChanged(boolean focused){
        super.onWindowFocusChanged(focused);
        if(focused&&updateResumed&&page==0&&!getSharedPreferences("community_notice",MODE_PRIVATE).getBoolean("shown",false)){
            h.removeCallbacks(donationCheck);
            h.postDelayed(donationCheck,3000);
        }
    }
    private boolean inviting(){return communityDialog!=null&&communityDialog.isShowing();}
    private boolean inviteSafe(){
        return updateResumed&&donationSafe()&&!isDestroyed()&&!MonitorService.vehicleSession
            &&carType!=null&&carType.getValue()!=null&&!p.getBoolean("connected",false);
    }
    private boolean maybeInvite(){
        SharedPreferences local=getSharedPreferences("community_notice",MODE_PRIVATE);
        boolean blocked=!hasWindowFocus()||updateBusy||(updateDialog!=null&&updateDialog.isShowing())
            ||(donationDialog!=null&&donationDialog.isShowing())||inviting()||UsageAnalytics.needsNotice(this);
        if(!MonitorPresence.invite(local.getBoolean("shown",false),page==0,inviteSafe(),blocked))return false;
        communityDialog=new AlertDialog.Builder(this)
            .setIcon(R.drawable.ic_telegram)
            .setTitle(tr("Unisciti alla community Telegram"))
            .setMessage(tr("Scopri le novità dell’app, chiedi aiuto e condividi la tua esperienza con altri alfisti."))
            .setPositiveButton(tr("Apri Telegram"),(dialog,which)->{if(inviteSafe())openTelegramCommunity();})
            .setNegativeButton(tr("Chiudi"),null).create();
        communityDialog.show();
        if(communityDialog.isShowing())local.edit().putBoolean("shown",true).apply();
        return true;
    }
    private final Runnable tick=new Runnable(){public void run(){if(inviting()&&!inviteSafe())communityDialog.dismiss();refresh();UsageAnalytics.opened(MainActivity.this);refreshAnalytics();if(!updateSafe()&&(updateBusy||updateDialog!=null&&updateDialog.isShowing()))cancelUpdate();if(donationDialog!=null&&donationDialog.isShowing()&&!donationSafe())donationDialog.dismiss();h.postDelayed(this,800);}};
    private int dp(float n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private GradientDrawable rounded(int c){GradientDrawable d=new GradientDrawable();d.setColor(c);d.setCornerRadius(dp(18));return d;}
    private String tr(String s){return AppLanguage.tr(p,s);}
    private TextView text(String s,int size,int color){TextView t=new TextView(this);t.setText(tr(s));t.setTextSize(size);t.setTextColor(color);return t;}
    private void gap(LinearLayout l,int n){View v=new View(this);l.addView(v,new LinearLayout.LayoutParams(1,dp(n)));}
    private LinearLayout card(LinearLayout parent){LinearLayout c=new LinearLayout(this);c.setOrientation(1);c.setPadding(dp(14),dp(12),dp(14),dp(12));GradientDrawable surface=rounded(CARD);surface.setStroke(dp(1),p.getBoolean("light",false)?0xffe6dfe2:0xff29333e);c.setBackground(surface);parent.addView(c,new LinearLayout.LayoutParams(-1,-2));gap(parent,10);return c;}
    private LinearLayout topTile(){LinearLayout c=new LinearLayout(this);c.setOrientation(1);c.setPadding(dp(10),dp(10),dp(10),dp(10));GradientDrawable surface=rounded(CARD);surface.setStroke(dp(1),p.getBoolean("light",false)?0xffe6dfe2:0xff29333e);c.setBackground(surface);return c;}
    private TextView metric(LinearLayout parent,String name,int size){LinearLayout c=card(parent);c.addView(text(name,13,MUTED));gap(c,5);TextView value=text("—",size,WHITE);value.setTypeface(Typeface.DEFAULT,Typeface.BOLD);c.addView(value);return value;}
    private Button btn(String label){Button b=new Button(this);b.setAllCaps(false);b.setText(tr(label));b.setTextSize(13);b.setTextColor(WHITE);b.setBackground(rounded(p.getBoolean("light",false)?0xffeee5e8:0xff25303b));b.setPadding(dp(8),dp(8),dp(8),dp(8));b.setMinHeight(dp(44));return b;}
    private LinearLayout row(LinearLayout parent){LinearLayout r=new LinearLayout(this);r.setOrientation(0);parent.addView(r,new LinearLayout.LayoutParams(-1,-2));return r;}
    private TextView oilTile(LinearLayout r,String name,int drawable){
        LinearLayout c=new LinearLayout(this);c.setOrientation(1);c.setPadding(dp(10),dp(9),dp(10),dp(9));
        boolean light=p.getBoolean("light",false);
        GradientDrawable surface=new GradientDrawable();surface.setColor(light?0xfffaf7f8:0xff111820);surface.setCornerRadius(dp(15));surface.setStroke(dp(1),light?0xffe6dfe2:0xff29333e);c.setBackground(surface);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);lp.setMargins(dp(3),0,dp(3),0);r.addView(c,lp);
        LinearLayout labelRow=row(c);labelRow.setGravity(Gravity.CENTER_VERTICAL);
        ImageView symbol=new ImageView(this);symbol.setImageResource(drawable);symbol.setColorFilter(ACCENT);symbol.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        labelRow.addView(symbol,new LinearLayout.LayoutParams(dp(19),dp(19)));
        TextView label=text(name,12,MUTED);label.setPadding(dp(6),0,0,0);label.setMaxLines(2);labelRow.addView(label,new LinearLayout.LayoutParams(0,dp(32),1));
        TextView value=text("—",23,WHITE);value.setTypeface(Typeface.DEFAULT,Typeface.BOLD);value.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);value.setMaxLines(1);
        value.setAutoSizeTextTypeUniformWithConfiguration(15,23,1,android.util.TypedValue.COMPLEX_UNIT_SP);
        c.addView(value,new LinearLayout.LayoutParams(-1,dp(32)));return value;
    }
    private TextView tile(LinearLayout r,String name){LinearLayout c=new LinearLayout(this);c.setOrientation(1);c.setPadding(dp(11),dp(10),dp(11),dp(12));GradientDrawable tileSurface=rounded(CARD);tileSurface.setStroke(dp(1),p.getBoolean("light",false)?0xffe6dfe2:0xff29333e);c.setBackground(tileSurface);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);lp.setMargins(dp(3),0,dp(3),0);r.addView(c,lp);TextView t=text(name,12,MUTED);t.setMinLines(2);t.setMaxLines(2);c.addView(t);TextView value=text("—",23,WHITE);value.setTypeface(Typeface.DEFAULT,Typeface.BOLD);c.addView(value);return value;}
    private final class Gauge extends View {
        final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG); float value=Float.NaN;
        Gauge(){super(MainActivity.this);} void set(String s){try{value=Float.parseFloat(s.replace("%","").trim().replace(',','.'));}catch(Exception e){value=Float.NaN;}invalidate();}
        @Override protected void onDraw(Canvas c){super.onDraw(c);float x=getWidth()/2f,y=getHeight()/2f,r=Math.min(getWidth(),getHeight())*.40f;RectF arc=new RectF(x-r,y-r,x+r,y+r);boolean analog=p.getBoolean("analog_gauge",false);float start=analog?140:-90,sweep=analog?260:360;paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(dp(12));paint.setStrokeCap(Paint.Cap.ROUND);paint.setColor(p.getBoolean("light",false)?0xffe6dfe2:0xff29333e);c.drawArc(arc,start,sweep,false,paint);if(Float.isFinite(value)){float fraction=Math.max(0,Math.min(100,value))/100;paint.setColor(activeGauge?0xffffa34d:ACCENT);c.drawArc(arc,start,sweep*fraction,false,paint);if(analog){double a=Math.toRadians(start+sweep*fraction);paint.setStrokeWidth(dp(3));c.drawLine(x+(float)Math.cos(a)*(r-dp(20)),y+(float)Math.sin(a)*(r-dp(20)),x+(float)Math.cos(a)*(r+dp(8)),y+(float)Math.sin(a)*(r+dp(8)),paint);}}paint.setStyle(Paint.Style.FILL);paint.setColor(WHITE);paint.setTextAlign(Paint.Align.CENTER);paint.setTypeface(Typeface.create("sans-serif-medium",0));paint.setTextSize(dp(46));c.drawText(Float.isFinite(value)?String.format(Locale.ITALIAN,"%.0f%%",value):"—",x,y+dp(8),paint);paint.setColor(MUTED);paint.setTextSize(dp(12));c.drawText(tr(activeGauge?"AVANZAMENTO CICLO":"INTASAMENTO FAP"),x,y+dp(30),paint);}
    }
    @Override public void onCreate(Bundle b){super.onCreate(b);p=getSharedPreferences(MonitorService.PREF,0);donationLink=loadDonationLink();if(!p.contains("donation_since"))p.edit().putLong("donation_since",System.currentTimeMillis()).apply();if(!p.contains("alert_interrupted"))p.edit().putBoolean("alert_interrupted",p.getBoolean("loss_alert",true)).apply();if(!p.contains("profile_since"))p.edit().putLong("profile_since",System.currentTimeMillis()).apply();if(p.getBoolean("light",false)){BG=0xfff7f3f4;CARD=0xffffffff;WHITE=0xff211b1e;MUTED=0xff675d62;GREEN=0xff167443;ACCENT=0xffb71c2e;setTheme(R.style.StelvioLight);}ACCENT=AlfaTheme.color(p);if(p.contains("oled"))p.edit().remove("oled").apply();getWindow().setStatusBarColor(BG);getWindow().setNavigationBarColor(BG);getWindow().getDecorView().setSystemUiVisibility(p.getBoolean("light",false)?View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR:0);
        LinearLayout shell=new LinearLayout(this);shell.setOrientation(1);shell.setBackgroundColor(BG);scroll=new ScrollView(this);scroll.setFillViewport(true);shell.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));root=new LinearLayout(this);root.setOrientation(1);root.setPadding(dp(16),dp(14),dp(16),dp(20));scroll.addView(root);View barLine=new View(this);barLine.setBackgroundColor(p.getBoolean("light",false)?0xffe6dfe2:0xff29333e);shell.addView(barLine,new LinearLayout.LayoutParams(-1,dp(1)));LinearLayout bar=row(shell);bar.setPadding(dp(6),dp(6),dp(6),dp(6));bar.setBackgroundColor(CARD);bar.setGravity(Gravity.CENTER_VERTICAL);nav=new NavItem[5];String[] labels={"FAP","Motore","Storico","Impostazioni","Errori"};int[] icons={R.drawable.ic_nav_monitor,R.drawable.ic_nav_motor,R.drawable.ic_nav_history,R.drawable.ic_nav_settings,R.drawable.ic_nav_error};for(int i:new int[]{0,1,2,4,3}){final int index=i;nav[i]=new NavItem(tr(labels[i]),icons[i]);bar.addView(nav[i],new LinearLayout.LayoutParams(0,-2,1));nav[i].setOnClickListener(v->showPage(index));}setContentView(shell);
        if(Build.VERSION.SDK_INT>=35)shell.setOnApplyWindowInsetsListener((v,i)->{android.graphics.Insets in=i.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());v.setPadding(in.left,in.top,in.right,in.bottom);return i;});
        LinearLayout header=row(root);appHeader=header;header.setGravity(Gravity.CENTER_VERTICAL);logo=new ImageView(this);AlfaLook.sync(this,p);logo.setImageResource(AlfaLook.icons[AlfaTheme.index(p)]);header.addView(logo,new LinearLayout.LayoutParams(dp(48),dp(48)));LinearLayout brand=new LinearLayout(this);brand.setOrientation(1);brand.setPadding(dp(10),0,0,0);header.addView(brand,new LinearLayout.LayoutParams(0,-2,1));
        parkingPin=new ImageButton(this);
        parkingPin.setImageResource(R.drawable.ic_parking_home);
        parkingPin.setColorFilter(ACCENT);
        parkingPin.setPadding(dp(8),dp(8),dp(8),dp(8));
        parkingPin.setScaleType(ImageView.ScaleType.FIT_CENTER);
        GradientDrawable pinCircle=new GradientDrawable();
        pinCircle.setShape(GradientDrawable.OVAL);
        pinCircle.setColor((ACCENT&0x00ffffff)|0x20000000);
        android.graphics.drawable.InsetDrawable inset=new android.graphics.drawable.InsetDrawable(pinCircle,dp(3));
        parkingPin.setBackground(new android.graphics.drawable.RippleDrawable(
            ColorStateList.valueOf((ACCENT&0x00ffffff)|0x41000000),inset,null));
        parkingPin.setContentDescription(tr("La mia auto · Parcheggio"));
        parkingPin.setOnClickListener(v->startActivity(new Intent(this,ParkingActivity.class)));
        header.addView(parkingPin,new LinearLayout.LayoutParams(dp(48),dp(48)));
        refreshParkingPin();
        TextView title=text("ALFA STELVIO / GIULIA",18,WHITE);
        title.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
        title.setMaxLines(1);
        title.setAutoSizeTextTypeUniformWithConfiguration(9,18,1,android.util.TypedValue.COMPLEX_UNIT_SP);
        brand.addView(title,new LinearLayout.LayoutParams(-1,-2));
        brand.addView(text("DPF E FAP MONITOR  /  "+appVersion(),11,ACCENT));brand.addView(authorLink());gap(root,10);dashboard=pageContainer();settingsPage=pageContainer();historyPage=pageContainer();motorPage=pageContainer();errorPage=pageContainer();statsPage=new LinearLayout(this);statsPage.setOrientation(1);buildStats();
        LinearLayout batteryRow=row(dashboard);batteryRow.setGravity(Gravity.TOP);
        LinearLayout ecuTile=topTile();batteryRow.addView(ecuTile,new LinearLayout.LayoutParams(0,dp(112),1));
        LinearLayout ecuHeading=row(ecuTile);ecuHeading.setGravity(Gravity.CENTER_VERTICAL);ecuIcon=new ImageView(this);ecuIcon.setImageResource(R.drawable.ic_ecu_bluetooth);ecuIcon.setColorFilter(MUTED);ecuHeading.addView(ecuIcon,new LinearLayout.LayoutParams(dp(23),dp(23)));TextView ecuTitle=text("ECU",12,MUTED);ecuTitle.setPadding(dp(6),0,0,0);ecuHeading.addView(ecuTitle);
        batteryConnection=text("In attesa",22,MUTED);batteryConnection.setTypeface(Typeface.DEFAULT,Typeface.BOLD);batteryConnection.setGravity(Gravity.CENTER_VERTICAL);ecuTile.addView(batteryConnection,new LinearLayout.LayoutParams(-1,0,1));ecuSubtitle=text("Monitoraggio FAP",12,MUTED);ecuSubtitle.setSingleLine(true);ecuSubtitle.setEllipsize(android.text.TextUtils.TruncateAt.END);ecuTile.addView(ecuSubtitle);
        batteryCard=topTile();LinearLayout.LayoutParams blp=new LinearLayout.LayoutParams(0,dp(112),1);blp.setMargins(dp(8),0,0,0);batteryRow.addView(batteryCard,blp);LinearLayout batteryHeading=row(batteryCard);batteryHeading.setGravity(Gravity.CENTER_VERTICAL);batteryCar=new ImageView(this);batteryCar.setImageResource(R.drawable.ic_vehicle_battery);batteryCar.setColorFilter(MUTED);batteryHeading.addView(batteryCar,new LinearLayout.LayoutParams(dp(23),dp(23)));batteryTitle=text("Batteria auto",12,MUTED);batteryTitle.setPadding(dp(6),0,0,0);batteryHeading.addView(batteryTitle);LinearLayout batteryValues=new LinearLayout(this);batteryValues.setOrientation(0);batteryValues.setGravity(Gravity.CENTER_VERTICAL);batteryCard.addView(batteryValues,new LinearLayout.LayoutParams(-1,0,1));batterySoc=text("— %",22,MUTED);batterySoc.setTypeface(Typeface.DEFAULT,Typeface.BOLD);batteryValues.addView(batterySoc,new LinearLayout.LayoutParams(0,-2,1));batteryGlyph=new BatteryGlyph(this,MUTED);batteryValues.addView(batteryGlyph,new LinearLayout.LayoutParams(dp(36),dp(26)));batteryVoltage=text("— V",12,MUTED);batteryCard.addView(batteryVoltage);batteryCard.setContentDescription(tr("Batteria auto, apri dettagli motore"));batteryCard.setFocusable(true);batteryCard.setOnClickListener(v->showPage(1));gap(dashboard,10);
        LinearLayout connection=card(dashboard);connectionCard=connection;status=text("In attesa",16,GREEN);connection.addView(status);adapter=text("Nessun adattatore selezionato",12,MUTED);connection.addView(adapter);modelLabel=text("",12,MUTED);connection.addView(modelLabel);carStatus=text("Android Auto: verifica…",12,MUTED);connection.addView(carStatus);gap(connection,6);readStatus=text("Lettura FAP in attesa",13,MUTED);connection.addView(readStatus);gap(connection,5);auto=new Switch(this);auto.setText(tr("Connessione automatica"));auto.setTextColor(WHITE);auto.setChecked(p.getBoolean("auto",false));connection.addView(auto);auto.setOnCheckedChangeListener((v,c)->{p.edit().putBoolean("auto",c).apply();if(c)begin();else stopMonitoring();});
        LinearLayout hero=card(dashboard);heroCard=hero;state=text("Stato rigenerazione non disponibile",15,MUTED);state.setGravity(Gravity.CENTER);state.setTypeface(Typeface.DEFAULT,Typeface.BOLD);hero.addView(state);gauge=new Gauge();hero.addView(gauge,new LinearLayout.LayoutParams(-1,dp(232)));cycleTimer=text("",48,0xffffa34d);cycleTimer.setGravity(Gravity.CENTER);hero.addView(cycleTimer);cycleProgress=text("",14,WHITE);hero.addView(cycleProgress);regenBar=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);regenBar.setMax(100);regenBar.setProgressTintList(ColorStateList.valueOf(0xffffb044));hero.addView(regenBar,new LinearLayout.LayoutParams(-1,dp(12)));cycleDetails=text("",13,MUTED);cycleDetails.setGravity(Gravity.CENTER);hero.addView(cycleDetails);gap(hero,8);clog=text("—",12,MUTED);clog.setVisibility(View.GONE);hero.addView(clog);
        wideBlue=new LinearLayout(this);
        wideBlue.setOrientation(LinearLayout.VERTICAL);
        dashboard.addView(wideBlue,new LinearLayout.LayoutParams(-1,-2));
        LinearLayout adblue=card(wideBlue);LinearLayout adblueHeading=row(adblue);adblueHeading.setGravity(Gravity.CENTER_VERTICAL);ImageView drop=new ImageView(this);drop.setImageResource(R.drawable.ic_adblue);drop.setColorFilter(0xff54a9ff);adblueHeading.addView(drop,new LinearLayout.LayoutParams(dp(32),dp(32)));LinearLayout adblueLabels=new LinearLayout(this);adblueLabels.setOrientation(1);adblueLabels.setPadding(dp(10),0,0,0);adblueHeading.addView(adblueLabels,new LinearLayout.LayoutParams(0,-2,1));adblueLabels.addView(text("AdBlue",16,WHITE));adblueLabels.addView(text("Livello serbatoio",12,MUTED));adblueValue=text("— %",25,MUTED);adblueValue.setTypeface(Typeface.DEFAULT,Typeface.BOLD);adblueHeading.addView(adblueValue);gap(adblue,8);adblueBar=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);adblueBar.setMax(100);adblueBar.setProgressTintList(ColorStateList.valueOf(0xff54a9ff));adblueBar.setProgressBackgroundTintList(ColorStateList.valueOf(0xff293747));adblue.addView(adblueBar,new LinearLayout.LayoutParams(-1,dp(8)));gap(adblue,5);adblueNote=text("In attesa di dati",11,MUTED);adblue.addView(adblueNote);
        pairedHome=new LinearLayout(this);
        pairedHome.setOrientation(LinearLayout.VERTICAL);
        dashboard.addView(pairedHome,new LinearLayout.LayoutParams(-1,-2));
        LinearLayout fluidRow=row(pairedHome);
        fluidRow.setBaselineAligned(false);
        LinearLayout compactBlue=topTile();
        fluidRow.addView(compactBlue,new LinearLayout.LayoutParams(0,-1,1f));
        homeOil=topTile();
        LinearLayout.LayoutParams oilParams=new LinearLayout.LayoutParams(0,-1,1f);
        oilParams.setMargins(dp(8),0,0,0);
        fluidRow.addView(homeOil,oilParams);
        addFluidTitle(compactBlue,R.drawable.ic_adblue,"AdBlue",0xff54a9ff);
        addFluidTitle(homeOil,R.drawable.aa_oil,"Pressione olio",ACCENT);
        smallBlueValue=fluidValue(compactBlue,"— %");
        homeBar=fluidValue(homeOil,"— bar");
        smallBlueBar=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);
        smallBlueBar.setMax(100);
        smallBlueBar.setProgressTintList(ColorStateList.valueOf(0xff54a9ff));
        smallBlueBar.setProgressBackgroundTintList(ColorStateList.valueOf(0xff293747));
        compactBlue.addView(smallBlueBar,new LinearLayout.LayoutParams(-1,dp(18)));
        TextView betaLabel=text("Sperimentale",11,MUTED);
        betaLabel.setMinHeight(dp(18));homeOil.addView(betaLabel);
        gap(compactBlue,5);gap(homeOil,5);
        smallBlueNote=text("",11,MUTED);compactBlue.addView(smallBlueNote);
        homeAge=text("",12,MUTED);homeOil.addView(homeAge);
        gap(pairedHome,10);
        setFluidLayout(p.getBoolean("oil_read",false));
        LinearLayout r=row(dashboard);progress=tile(r,"Avanzamento ciclo");temp=tile(r,"Temperatura FAP");gap(dashboard,8);r=row(dashboard);km=tile(r,"Ultima rigenerazione");pressure=tile(r,"Pressione differenziale");gap(dashboard,10);
        updated=text("Dati non disponibili",12,MUTED);dashboard.addView(updated);gap(dashboard,14);LinearLayout live=card(dashboard);liveCard=live;live.addView(text("Temperatura durante il ciclo · °C",17,WHITE));liveTemp=new LiveTempChart();live.addView(liveTemp,new LinearLayout.LayoutParams(-1,dp(135)));LinearLayout batteryDetails=card(motorPage);LinearLayout batteryDetailHeading=row(batteryDetails);batteryDetailHeading.setGravity(Gravity.CENTER_VERTICAL);ImageView carIcon=new ImageView(this);carIcon.setImageResource(R.drawable.ic_vehicle_battery);carIcon.setColorFilter(ACCENT);batteryDetailHeading.addView(carIcon,new LinearLayout.LayoutParams(dp(28),dp(28)));TextView batteryLabel=text("Batteria auto",19,WHITE);batteryLabel.setPadding(dp(8),0,0,0);batteryDetailHeading.addView(batteryLabel);gap(batteryDetails,8);batteryDetailSoc=text("— %",38,MUTED);batteryDetailSoc.setTypeface(Typeface.DEFAULT,Typeface.BOLD);LinearLayout batteryDetailValues=row(batteryDetails);batteryDetailValues.setGravity(Gravity.CENTER_VERTICAL);batteryDetailValues.addView(batteryDetailSoc,new LinearLayout.LayoutParams(0,-2,1));batteryDetailGlyph=new BatteryGlyph(this,MUTED);batteryDetailValues.addView(batteryDetailGlyph,new LinearLayout.LayoutParams(dp(70),dp(45)));batteryDetails.addView(text("Stato di carica IBS · sperimentale",12,MUTED));gap(batteryDetails,8);batteryDetailVoltage=text("Tensione lettore OBD: —",17,WHITE);batteryDetails.addView(batteryDetailVoltage);batteryDetailNote=text("In attesa di dati",12,MUTED);batteryDetails.addView(batteryDetailNote);addToggle(batteryDetails,"Lettura batteria auto","battery_read",true);addToggle(batteryDetails,"Percentuale IBS sperimentale","battery_soc",true);motorAdblue=addToggle(batteryDetails,"Lettura AdBlue sperimentale","adblue_read",true);batteryDetails.addView(text("La tensione è rilevata dal lettore OBD. La percentuale non è calcolata dalla tensione. Le soglie colore sono indicative, non una diagnosi.",12,MUTED));LinearLayout extra=card(motorPage);extraPanel=extra;extra.addView(text("Sensori aggiuntivi · sperimentali",16,WHITE));volts=text("—",14,MUTED);rpm=text("—",14,MUTED);coolant=text("—",14,MUTED);extra.addView(volts);extra.addView(rpm);extra.addView(coolant);Button motorSettings=btn("Configura letture motore");extra.addView(motorSettings);motorSettings.setOnClickListener(v->showPage(3));extra.addView(text("Solo valori ECU recenti; letture aggiuntive possono rallentare il monitoraggio.",12,MUTED));
        oilPanel=card(motorPage);
        LinearLayout oilHeading=row(oilPanel);oilHeading.setGravity(Gravity.CENTER_VERTICAL);
        ImageView oilIcon=new ImageView(this);oilIcon.setImageResource(R.drawable.ic_nav_motor);oilIcon.setColorFilter(ACCENT);oilHeading.addView(oilIcon,new LinearLayout.LayoutParams(dp(25),dp(25)));
        TextView oilHeadingLabel=text("OIL MONITOR",18,WHITE);oilHeadingLabel.setTypeface(Typeface.DEFAULT,Typeface.BOLD);oilHeadingLabel.setPadding(dp(8),0,0,0);oilHeading.addView(oilHeadingLabel,new LinearLayout.LayoutParams(0,-2,1));
        oilHeading.addView(text("BETA",11,ACCENT));
        gap(oilPanel,6);
        LinearLayout oilRow=row(oilPanel);oilValue=oilTile(oilRow,"Pressione olio",R.drawable.ic_nav_monitor);oilTemp=oilTile(oilRow,"Temperatura olio",R.drawable.ic_car_temp);
        gap(oilPanel,6);oilRow=row(oilPanel);oilLevel=oilTile(oilRow,"Livello olio ECU",R.drawable.ic_adblue);oilDegrade=oilTile(oilRow,"Degrado olio ECU",R.drawable.ic_nav_stats);
        gap(oilPanel,6);oilRow=row(oilPanel);oilSince=oilTile(oilRow,"Dal cambio olio",R.drawable.ic_car_history);oilNext=oilTile(oilRow,"Al prossimo cambio",R.drawable.ic_settings_tool);
        gap(oilPanel,8);
        oilMinMax=text(tr("Min / max acquisizione")+": —",12,MUTED);oilPanel.addView(oilMinMax);
        oilNote=text("In attesa di dati ECU",12,MUTED);oilPanel.addView(oilNote);
        oilPanel.addView(text("Valori sperimentali. Fanno fede le spie originali.",11,MUTED));
        gap(oilPanel,8);oilPanel.addView(text("Storico pressione olio",14,WHITE));oilPressureChart=new LiveTempChart("bar",1);oilPanel.addView(oilPressureChart,new LinearLayout.LayoutParams(-1,dp(78)));
        gap(oilPanel,4);oilPanel.addView(text("Storico temperatura olio",14,WHITE));oilTemperatureChart=new LiveTempChart("°C",0);oilPanel.addView(oilTemperatureChart,new LinearLayout.LayoutParams(-1,dp(78)));
        gap(oilPanel,8);Button oilLog=btn("Registro Oil Monitor");oilPanel.addView(oilLog);oilLog.setOnClickListener(v->showDiagnosticReport(tr("Oil Monitor · sperimentale")+"\n"+ConnectionLog.date(p.getLong("oil_attempt_time",0))+"\n"+p.getString("oil_trace","Nessun tentativo registrato")+"\n"+p.getString("oil_detail_trace","")));
        dashboard.removeView(connection);dashboard.addView(connection);gap(dashboard,8);LinearLayout outlook=card(dashboard);outlookCard=outlook;outlook.addView(text("Analisi predittiva · sperimentale",17,WHITE));estimate=text("In attesa di storico",17,ACCENT);outlook.addView(estimate);quality=text("Qualità comunicazione: —",13,MUTED);outlook.addView(quality);sessionSummary=text("Sessione ECU: —",13,MUTED);outlook.addView(sessionSummary);
        LinearLayout settings=card(settingsPage);settings.addView(text("Connessione e monitoraggio",19,WHITE));LinearLayout displaySettings=card(settingsPage);displaySettings.addView(text("Tema e schermo",19,WHITE));addToggle(displaySettings,"Mantieni schermo acceso quando l’app è visibile","keep_screen",false);LinearLayout audioSettings=card(settingsPage);audioSettings.addView(text("Audio e vibrazione",19,WHITE));Button model=btn("Profilo automobile · Stelvio / Giulia");settings.addView(model);model.setOnClickListener(v->chooseModel());Button select=btn("Seleziona adattatore OBD");settings.addView(select);select.setOnClickListener(v->choose());settings.addView(text("BLE, Bluetooth classico o Wi-Fi TCP. Scegli soltanto il tuo lettore OBD.",12,MUTED));settingsAuto=new Switch(this);settingsAuto.setText(tr("Connessione automatica"));settingsAuto.setTextColor(WHITE);settingsAuto.setChecked(auto.isChecked());settings.addView(settingsAuto);settingsAuto.setOnCheckedChangeListener((v,c)->{if(auto.isChecked()!=c)auto.setChecked(c);});start=btn("Avvia monitoraggio");stop=btn("Interrompi monitoraggio");settings.addView(start);settings.addView(stop);start.setOnClickListener(v->{pendingOrigin="Avvio manuale";begin();});stop.setOnClickListener(v->{auto.setChecked(false);stopMonitoring();});Switch voice=new Switch(this);voice.setText(tr("Avviso vocale in italiano"));voice.setTextColor(WHITE);voice.setChecked(p.getBoolean("voice",true));audioSettings.addView(voice);
        audioHelp(audioSettings,"La voce annuncia gli eventi attivi, come l’inizio e la fine della rigenerazione.",true);
        addToggle(audioSettings,"Usa l’altoparlante del telefono","phone_speaker",true);
        audioHelp(audioSettings,"Prova a riprodurre voce e segnali dal telefono anche con Android Auto collegato.",true);
        
        addToggle(audioSettings,"Notifiche solo sul telefono",AlertChannel.PHONE_ONLY,true);
        audioHelp(audioSettings,"Chiede ad Android di non inviare le notifiche all’auto o allo smartwatch. La voce si regola separatamente.",true);
        
        Button waitingNotice=btn("Notifica di attesa OBD");
        audioSettings.addView(waitingNotice);
        audioHelp(audioSettings,"Per nascondere la notifica fuori dall’auto, disattiva solo questa categoria in Android. La ricerca del lettore resta attiva.",true);
        
        
        waitingNotice.setOnClickListener(v->{
            MonitorService.ensureWaitingChannel(getSystemService(NotificationManager.class),p);
            try{
                startActivity(new Intent(android.provider.Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS)
                    .putExtra(android.provider.Settings.EXTRA_APP_PACKAGE,getPackageName())
                    .putExtra(android.provider.Settings.EXTRA_CHANNEL_ID,MonitorPresence.WAIT));
            }catch(ActivityNotFoundException|SecurityException ex){
                Toast.makeText(this,tr("Impostazione non disponibile su questo dispositivo."),Toast.LENGTH_LONG).show();
            }
        });
        
        notificationAccess=btn("Notifiche bloccate · Apri impostazioni");
        audioSettings.addView(notificationAccess);
        notificationAccess.setOnClickListener(v->{
            Intent settingsIntent=new Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(android.provider.Settings.EXTRA_APP_PACKAGE,getPackageName());
            try{startActivity(settingsIntent);}catch(ActivityNotFoundException ex){
                startActivity(new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,android.net.Uri.parse("package:"+getPackageName())));
            }
        });
        voice.setOnCheckedChangeListener((v,c)->p.edit().putBoolean("voice",c).apply());Switch light=new Switch(this);light.setText(tr("Modalità chiara"));light.setTextColor(WHITE);light.setChecked(p.getBoolean("light",false));displaySettings.addView(light);light.setOnCheckedChangeListener((v,c)->{p.edit().putBoolean("light",c).apply();recreate();});Switch sound=new Switch(this);sound.setText(tr("Segnale sonoro"));sound.setTextColor(WHITE);sound.setChecked(p.getBoolean("sound",true));audioSettings.addView(sound);
        audioHelp(audioSettings,"Aggiunge un tono agli avvisi FAP. Puoi usarlo anche con la voce disattivata.",true);
        sound.setOnCheckedChangeListener((v,c)->p.edit().putBoolean("sound",c).apply());Switch vibration=new Switch(this);vibration.setText(tr("Vibrazione"));vibration.setTextColor(WHITE);vibration.setChecked(p.getBoolean("vibrate",true));audioSettings.addView(vibration);
        audioHelp(audioSettings,"Fa vibrare il telefono per gli avvisi attivi. Attivala per usare le modalità qui sotto.",true);
        vibration.setOnCheckedChangeListener((v,c)->p.edit().putBoolean("vibrate",c).apply());Switch direct=new Switch(this);direct.setText(tr("Vibrazione diretta"));direct.setTextColor(WHITE);direct.setChecked(p.getBoolean("vibration_direct",false));audioSettings.addView(direct);
        audioHelp(audioSettings,"L’app comanda la vibrazione direttamente. Provala se le notifiche Android non vibrano.",false);
        direct.setOnCheckedChangeListener((v,c)->p.edit().putBoolean("vibration_direct",c).apply());
        LinearLayout priority=card(settingsPage);priority.addView(text("Avvisi prioritari",19,WHITE));
        addToggle(priority,"Volume minimo durante gli avvisi","priority_audio",true);
        audioHelp(priority,"Se il volume è basso, l’app lo alza per l’avviso. Poi lo ripristina se non lo hai cambiato.",false);
        
        
        TextView volumeLabel=text("Volume minimo: "+p.getInt("priority_level",70)+"%",14,WHITE);priority.addView(volumeLabel);SeekBar level=new SeekBar(this);level.setMax(60);level.setProgress(Math.max(0,Math.min(60,p.getInt("priority_level",70)-20)));priority.addView(level);level.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar bar,int value,boolean user){volumeLabel.setText(tr("Volume minimo: ")+(value+20)+"%");if(user)p.edit().putInt("priority_level",value+20).apply();}public void onStartTrackingTouch(SeekBar b){}public void onStopTrackingTouch(SeekBar b){}});
        addToggle(priority,"Vibrazione prioritaria anche in silenzioso","priority_vibration",true);
        audioHelp(priority,"Con Vibrazione attiva, usa la vibrazione degli allarmi se Android lo consente. La modalità Non disturbare può limitarla.",true);
        addToggle(priority,"Avviso intasamento ≥ 90%","high_clog_alert",false);
        audioHelp(priority,"Ti avvisa una volta per sessione se il FAP raggiunge o supera il 90%. La soglia da sola non indica che la rigenerazione sia iniziata.",false);
        
        
        LinearLayout events=card(settingsPage);events.addView(text("Centro avvisi",20,WHITE));events.addView(text("I tre avvisi principali sono attivi salvo preferenze modificate. Il registro indica la richiesta, non l’udibilità effettiva.",12,MUTED));
        addToggle(events,"Lettura FAP confermata","dpf_connection_sound",true);
        audioHelp(events,"Il tono conferma che l’app ha letto intasamento e avanzamento dalla centralina.",true);
        addToggle(events,"Inizio / ciclo già in corso","alert_start",true);
        audioHelp(events,"Ti avvisa quando rileva una rigenerazione, anche se era già iniziata al collegamento.",true);
        addToggle(events,"Fine rilevata","alert_end",true);
        audioHelp(events,"Ti avvisa quando l’app rileva la fine del ciclo.",true);
        addToggle(events,"Possibile interruzione","alert_interrupted",p.getBoolean("loss_alert",true));
        audioHelp(events,"Segnala che la lettura si è interrotta durante un ciclo prima di poterne confermare la fine.",true);
        addToggle(events,"Possibile rigenerazione vicina (stima)","prediction_alert",false);
        audioHelp(events,"Usa lo storico per stimare quando potrebbe iniziare il prossimo ciclo. È una previsione.",true);
        addToggle(events,"Mancata lettura dopo tentativo OBD","failure_notice",false);
        audioHelp(events,"Segnala un tentativo di lettura non riuscito tramite il lettore OBD.",true);
        addToggle(events,"Perdita comunicazione ECU","loss_alert",true);
        audioHelp(events,"Segnala la perdita di contatto con la centralina. Se la vibrazione è attiva, richiede due impulsi senza avviso vocale.",false);
        
        alertHistory=text("Nessun evento",12,MUTED);events.addView(text("Registro ultimi avvisi",16,WHITE));events.addView(alertHistory);Button allAlerts=btn("Apri registro completo");events.addView(allAlerts);allAlerts.setOnClickListener(v->new AlertDialog.Builder(this).setTitle(tr("Registro locale degli avvisi")).setMessage(p.getString("alert_log","Nessun evento registrato")).setPositiveButton(tr("Chiudi"),null).show());Button clearAlerts=btn("Cancella registro avvisi");events.addView(clearAlerts);clearAlerts.setOnClickListener(v->new AlertDialog.Builder(this).setTitle(tr("Cancellare il registro avvisi?")).setNegativeButton(tr("Annulla"),null).setPositiveButton(tr("Cancella"),(d,w)->{p.edit().remove("alert_log").apply();refresh();}).show());
        LinearLayout visual=card(settingsPage);visual.addView(text("Aspetto monitor",20,WHITE));Button paintChoice=btn(tr("Colore dell’app")+" · "+AlfaTheme.names[AlfaTheme.index(p)]);
        paintChoice.setOnClickListener(v->AlfaTheme.choose(this,p));visual.addView(paintChoice);
        addToggle(visual,"Modalità ciclo essenziale (quando Monitor è visibile)","focus_regen",true);addToggle(visual,"Tachimetro con lancetta","analog_gauge",false);
        LinearLayout maintenance=card(settingsPage);maintenance.addView(text("Manutenzione · promemoria locale",19,WHITE));TextView due=text(maintenanceText(),14,MUTED);maintenance.addView(due);Button setDue=btn("Imposta data prossimo controllo");maintenance.addView(setDue);setDue.setOnClickListener(v->{Calendar cal=Calendar.getInstance();long saved=p.getLong("maintenance_due",0);if(saved>0)cal.setTimeInMillis(saved);new DatePickerDialog(this,(view,year,month,day)->{Calendar date=Calendar.getInstance();date.clear();date.set(year,month,day);p.edit().putLong("maintenance_due",date.getTimeInMillis()).apply();due.setText(tr(maintenanceText()));},cal.get(Calendar.YEAR),cal.get(Calendar.MONTH),cal.get(Calendar.DAY_OF_MONTH)).show();});Button clearDue=btn("Rimuovi promemoria");maintenance.addView(clearDue);clearDue.setOnClickListener(v->{p.edit().remove("maintenance_due").apply();due.setText(tr(maintenanceText()));});maintenance.addView(text("Data scelta da te, visibile nelle impostazioni. Non è un intervallo di manutenzione consigliato dalla centralina.",12,MUTED));
        addServiceBook(maintenance);
        LinearLayout pro=card(settingsPage);pro.addView(text("Risparmio e funzioni avanzate",20,WHITE));addToggle(pro,"Sensori aggiuntivi sperimentali (letture più lente)","extra_sensors",false);
        Switch oilSwitch=new Switch(this);oilSwitch.setText(tr("Oil Monitor · letture sperimentali"));oilSwitch.setTextColor(WHITE);oilSwitch.setChecked(p.getBoolean("oil_read",false));pro.addView(oilSwitch);oilSwitch.setOnCheckedChangeListener((v,c)->{p.edit().putBoolean("oil_read",c).putLong("oil_epoch",p.getLong("oil_epoch",0)+1L).remove("oil_time").remove("oil_status_time").remove("oil_pump_time").remove("oil_can_time").remove("oil_can_request").remove("oil_auto").remove("oil_auto_blocked").remove("oil_retry_used").remove("oil_retry_stage").remove("oil_auto_fault").remove("oil_detail_time").remove("oil_detail_trace").apply();refresh();});pro.addView(text("Tutti i dati olio disponibili si aggiornano con il FAP, anche in marcia.",12,MUTED));
        Button oilRate=btn("Frequenza olio: "+(OilProbe.autoInterval(p.getAll())/1000)+" s");pro.addView(oilRate);
        oilRate.setOnClickListener(v->{int[] ms={5000,10000,15000,30000,60000};String[] oilRateLabels={"5 secondi","10 secondi","15 secondi","30 secondi","60 secondi"};int selected=0;for(int j=0;j<ms.length;j++)if(ms[j]==OilProbe.autoInterval(p.getAll()))selected=j;
            new AlertDialog.Builder(this).setTitle(tr("Intervallo minimo Oil Monitor")).setSingleChoiceItems(AppLanguage.options(p,oilRateLabels),selected,(dialog,index)->{p.edit().putInt("oil_auto_ms",ms[index]).apply();oilRate.setText(tr("Frequenza olio: ")+ms[index]/1000+" s");dialog.dismiss();refresh();}).setNegativeButton(tr("Annulla"),null).show();
        });
        pro.addView(text("Intervallo minimo per pressione e temperatura. Gli altri dati si aggiornano circa ogni minuto.",12,MUTED));
        addToggle(pro,"Risparmio ricerca: tentativi ogni 60 secondi","eco_wait",false);addToggle(pro,"Mostra i sensori anche senza dati","show_extra",true);addToggle(pro,"Avviso tensione OBD bassa (sensori aggiuntivi attivi)","low_voltage_alert",false);Button threshold=btn("Soglia tensione OBD");pro.addView(threshold);threshold.setOnClickListener(v->new AlertDialog.Builder(this).setTitle(tr("Soglia indicativa (volt)")).setItems(new String[]{"11,0 V","11,5 V","12,0 V"},(d,i)->{p.edit().putInt("low_voltage_tenths",110+i*5).apply();Toast.makeText(this,tr("Soglia salvata"),Toast.LENGTH_SHORT).show();}).show());Button garage=btn("Garage · salva / carica profili");pro.addView(garage);garage.setOnClickListener(v->garageDialog());Button guide=btn("Configurazione guidata");pro.addView(guide);guide.setOnClickListener(v->new AlertDialog.Builder(this).setTitle(tr("Configurazione OBD")).setMessage(tr("1. In sosta accendi l’auto.\n2. Chiudi altre app OBD.\n3. Seleziona il lettore e concedi i permessi.\n4. Attendi il tono di lettura FAP confermata.\n5. Controlla la diagnostica batteria e prova con schermo spento.")).setPositiveButton(tr("Seleziona lettore"),(d,w)->choose()).setNegativeButton(tr("Chiudi"),null).show());addToggle(audioSettings,"Toni distinti per gli eventi","distinct_tones",false);buildDiagnostics();Button demo=btn("Demo grafica · senza dati reali");pro.addView(demo);demo.setOnClickListener(v->demoDialog());pro.addView(text("Widget: tieni premuta la Home del Samsung > Widget > Stelvio / Giulia. Mostra l’ora del campione, non garantisce dati in tempo reale.",12,MUTED));
        LinearLayout tests=card(settingsPage);tests.addView(text("Test avvisi (senza auto)",19,WHITE));AlertChannel.ensure(getSystemService(NotificationManager.class),p);outputs=new AlertOutput(this);audioStatus=text("Pronto per il test",12,MUTED);tests.addView(audioStatus);lastAudio=text("Ultimo avviso automatico: —",12,MUTED);tests.addView(lastAudio);
        Button test=btn("Test completo (impostazioni attuali)");tests.addView(test);test.setOnClickListener(v->testAlert());
        Button testVoice=btn("Test voce italiana");tests.addView(testVoice);testVoice.setOnClickListener(v->outputs.play("Test Stelvio. Rigenerazione FAP iniziata.",false,true,false,audioStatus::setText));
        Button connectionTest=btn("Test avviso connessione FAP (simulato)");tests.addView(connectionTest);connectionTest.setOnClickListener(v->outputs.playConnection(p.getBoolean("connection_voice",true)&&p.getBoolean("voice",true),result->audioStatus.setText("TEST · "+result)));
        Button testTone=btn("Test segnale sonoro");tests.addView(testTone);testTone.setOnClickListener(v->outputs.play("",true,false,false,audioStatus::setText));
        Button testVib=btn("Test vibrazione diretta · intensa");tests.addView(testVib);testVib.setOnClickListener(v->audioStatus.setText(outputs.testVibration(false)));
        Button priorityVib=btn("Test vibrazione prioritaria");tests.addView(priorityVib);priorityVib.setOnClickListener(v->audioStatus.setText(outputs.testVibration(true)));
        Button nativeVib=btn("Test vibrazione nativa Android");tests.addView(nativeVib);nativeVib.setOnClickListener(v->testNativeVibration());
        Button touch=btn("Test feedback tattile del telefono");tests.addView(touch);touch.setOnClickListener(v->{boolean ok=v.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);audioStatus.setText(ok?tr("Feedback tattile richiesto: verifica al tatto."):tr("Feedback tattile non eseguito: controlla vibrazione di sistema."));});
        Button vibrationSettings=btn("Impostazioni suoni e vibrazione Samsung");tests.addView(vibrationSettings);vibrationSettings.setOnClickListener(v->startActivity(new Intent(android.provider.Settings.ACTION_SOUND_SETTINGS)));
        Button stopTest=btn("Interrompi audio di prova");tests.addView(stopTest);stopTest.setOnClickListener(v->{outputs.stopTest();audioStatus.setText(tr("Test audio interrotto."));});
        Button diagnostic=btn("Diagnostica audio e vibrazione");tests.addView(diagnostic);diagnostic.setOnClickListener(v->audioStatus.setText(outputs.diagnostic()));
        Button channel=btn("Impostazioni canale vibrazione FAP");tests.addView(channel);channel.setOnClickListener(v->{AlertChannel.ensure(getSystemService(NotificationManager.class),p);startActivity(new Intent(android.provider.Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS).putExtra(android.provider.Settings.EXTRA_APP_PACKAGE,getPackageName()).putExtra(android.provider.Settings.EXTRA_CHANNEL_ID,AlertChannel.HAPTIC));});
        carType=new CarConnection(this).getType();carObserver=type->{projected=type!=null&&type==CarConnection.CONNECTION_TYPE_PROJECTION;carStatus.setText(tr(projected?"Android Auto: connesso":"Android Auto: non connesso"));if(projected&&p.getBoolean("auto",false)&&!p.getString("address","").isEmpty()&&transportGranted()&&!MonitorService.alive){pendingOrigin="Android Auto (app visibile)";begin();}};
        LinearLayout diag=card(settingsPage);diag.addView(text("Avvio automatico · diagnostica",19,WHITE));autoDiagnostic=text("Verifica…",14,MUTED);diag.addView(autoDiagnostic);addToggle(diag,"Annuncio vocale connessione FAP","connection_voice",true);diag.addView(text("Un tono per connessione, anche con app chiusa. Alza temporaneamente il volume al minimo scelto negli avvisi prioritari, anche se la relativa opzione generale è disattivata. Rispetta Non disturbare.",12,MUTED));addToggle(diag,"Notifica prima risposta ECU in background","connection_notice",false);Button assoc=btn("Associa lettore BLE ad Android (avvio avanzato)");diag.addView(assoc);assoc.setOnClickListener(v->associateVgate());Button removeObs=btn("Disattiva rilevamento avanzato");diag.addView(removeObs);removeObs.setOnClickListener(v->{clearPresence();refresh();});Button details=btn("Batteria · apri impostazioni app");diag.addView(details);details.setOnClickListener(v->startActivity(new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,android.net.Uri.parse("package:"+getPackageName()))));Button optim=btn("Ottimizzazione batteria Android");diag.addView(optim);optim.setOnClickListener(v->{try{startActivity(new Intent(android.provider.Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS));}catch(Exception e){details.performClick();}});diag.addView(text("Ultimi eventi connessione",16,WHITE));connectionHistory=text("Nessun evento",12,MUTED);diag.addView(connectionHistory);Button shareEvents=btn("Condividi diagnostica connessioni");diag.addView(shareEvents);shareEvents.setOnClickListener(v->startActivity(Intent.createChooser(new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,autoDiagnostic.getText()+"\n\n"+connectionHistory.getText()),"Condividi diagnostica")));
        LinearLayout backup=card(settingsPage);backup.addView(text("Backup preferenze",19,WHITE));backup.addView(text("Salva o ripristina le preferenze di tema e avvisi. Non include indirizzo Bluetooth, associazione, permessi, storico o attivazione del servizio.",12,MUTED));Button exportPrefs=btn("Esporta impostazioni JSON");backup.addView(exportPrefs);exportPrefs.setOnClickListener(v->createFile(202,"application/json","Stelvio_impostazioni.json"));Button importPrefs=btn("Ripristina impostazioni JSON");backup.addView(importPrefs);importPrefs.setOnClickListener(v->new AlertDialog.Builder(this).setTitle(tr("Ripristinare le preferenze?")).setMessage(tr("Le impostazioni di tema e avvisi presenti nel file sostituiranno quelle correnti.")).setNegativeButton(tr("Annulla"),null).setPositiveButton(tr("Scegli file"),(d,w)->startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("application/json"),203)).show());Button historyBackup=btn("Backup completo storico JSON");backup.addView(historyBackup);historyBackup.setOnClickListener(v->createFile(205,"application/json","Stelvio_storico.json"));Button historyRestore=btn("Ripristina storico JSON");backup.addView(historyRestore);historyRestore.setOnClickListener(v->{if(MonitorService.alive){Toast.makeText(this,tr("Arresta il monitoraggio prima del ripristino"),Toast.LENGTH_LONG).show();return;}new AlertDialog.Builder(this).setTitle(tr("Sostituire lo storico?")).setMessage(tr("Il file sostituirà i cicli salvati e lo storico precedente. Esporta prima un backup. La stima ripartirà dai nuovi cicli.")).setNegativeButton(tr("Annulla"),null).setPositiveButton(tr("Scegli file"),(d,w)->startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("application/json"),206)).show();});LinearLayout carPanel=card(settingsPage);carPanel.addView(text("Android Auto · dashboard sperimentale",19,WHITE));carPanel.addView(text("Il display mostra solo dati recenti del monitoraggio esistente. Android Auto può non mostrare l’icona delle app diagnostiche installate fuori da Google Play. Il monitoraggio e gli avvisi sul telefono rimangono indipendenti. Configurare e provare solo a veicolo fermo.",13,MUTED));
        LinearLayout sessions=card(historyPage);sessions.addView(text("Sessioni ECU osservate",19,WHITE));sessions.addView(text("Durata e campioni effettivi; non misura distanza percorsa o stato del motore.",12,MUTED));sessionHistory=text("Nessuna sessione",13,MUTED);sessions.addView(sessionHistory);Button allSessions=btn("Tutte le sessioni osservate");sessions.addView(allSessions);allSessions.setOnClickListener(v->new AlertDialog.Builder(this).setTitle(tr("Sessioni ECU · ultime 40")).setMessage(p.getString("session_history","Nessuna sessione osservata")).setPositiveButton(tr("Chiudi"),null).show());Button clearSessions=btn("Cancella sessioni ECU");sessions.addView(clearSessions);clearSessions.setOnClickListener(v->new AlertDialog.Builder(this).setTitle(tr("Cancellare le sessioni?")).setNegativeButton(tr("Annulla"),null).setPositiveButton(tr("Cancella"),(d,w)->{p.edit().remove("session_history").apply();refresh();}).show());LinearLayout hist=card(historyPage);hist.addView(text("Storico locale",19,WHITE));historyCount=text("0 cicli osservati",15,ACCENT);hist.addView(historyCount);historySummary=text("",13,MUTED);hist.addView(historySummary);LinearLayout filters=row(hist);String[] filterNames={"Tutti","Terminati","Interrotti"};for(int j=0;j<3;j++){final int filter=j;Button fb=btn(filterNames[j]);filters.addView(fb,new LinearLayout.LayoutParams(0,-2,1));fb.setOnClickListener(v->{historyFilter=filter;historyRenderKey="";refresh();});}gap(hist,8);history=text("Nessun ciclo osservato",14,MUTED);hist.addView(history);Button legacy=btn("Storico testuale originale");hist.addView(legacy);legacy.setOnClickListener(v->new AlertDialog.Builder(this).setTitle(tr("Storico originale")).setMessage(p.getString("history","Nessun ciclo osservato")).setPositiveButton(tr("Chiudi"),null).show());Button share=btn("Condividi storico");hist.addView(share);share.setOnClickListener(v->{String data=p.getString("history","");if(data.trim().isEmpty()){Toast.makeText(this,tr("Nessun ciclo da condividere"),Toast.LENGTH_SHORT).show();return;}Intent i=new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_SUBJECT,"Stelvio DPF · Storico").putExtra(Intent.EXTRA_TEXT,"Stelvio DPF · App creata da Stefano Bruno\n\n"+data);startActivity(Intent.createChooser(i,"Condividi storico"));});Button clear=btn("Cancella storico");hist.addView(clear);clear.setOnClickListener(v->new AlertDialog.Builder(this).setTitle(tr("Cancellare lo storico?")).setMessage(tr("I cicli salvati sul telefono verranno rimossi.")).setNegativeButton(tr("Annulla"),null).setPositiveButton(tr("Cancella"),(d,w)->{p.edit().remove("history").remove(CycleStats.KEY).apply();refresh();}).show());Button csv=btn("Esporta cicli CSV");hist.addView(csv);csv.setOnClickListener(v->createFile(201,"text/csv","Stelvio_cicli.csv"));Button pdf=btn("Esporta report PDF");hist.addView(pdf);pdf.setOnClickListener(v->createFile(204,"application/pdf","Stelvio_Giulia_report.pdf"));hist.addView(text("Il CSV contiene i nuovi cicli strutturati dalla versione 1.0; lo storico precedente resta leggibile.",12,MUTED));historyPage.removeView(hist);historyPage.addView(hist,0);historyPage.addView(statsPage);Button openSettings=btn("Configura adattatore e avvisi");dashboard.addView(openSettings);openSettings.setOnClickListener(v->showPage(3));gap(dashboard,8);dashboard.addView(text("Beta: stato stimato dal progresso ECU. Non sostituisce le spie Alfa Romeo. Arresta il monitoraggio se non vuoi mantenere la ricerca automatica.",12,MUTED));LinearLayout support=buildSupport(),donation=buildDonation(),updates=buildUpdates();
        Button customizeAA=btn("Riquadri Android Auto");carPanel.addView(customizeAA);
        customizeAA.setOnClickListener(v->configureHome());
        gap(carPanel,14);
        carPanel.addView(text("L’app non compare in auto?",17,WHITE));
        carPanel.addView(text("L’app è distribuita fuori da Google Play. A veicolo fermo puoi provare a installare l’APK di DPF e FAP Monitor con KingInstaller, uno strumento di terze parti. La compatibilità varia in base al telefono e alla versione di Android.",14,MUTED));
        Button king=btn("Apri KingInstaller su GitHub");
        carPanel.addView(king);
        king.setOnClickListener(v->{
            try{startActivity(new Intent(Intent.ACTION_VIEW,android.net.Uri.parse("https://github.com/fcaronte/KingInstaller/releases")));}
            catch(ActivityNotFoundException|SecurityException ex){
                new AlertDialog.Builder(this).setTitle("KingInstaller").setMessage("https://github.com/fcaronte/KingInstaller/releases").setPositiveButton("OK",null).show();
            }
        });
        buildSettingsMenu(settings,displaySettings,audioSettings,priority,events,visual,maintenance,pro,tests,diag,backup,carPanel,support,donation,updates);
        showPage(b==null?0:b.getInt("page",0));if(b!=null&&page==3)openSettingsSection(b.getString("settings_section",""));refresh();if(p.getBoolean("auto",false)&&!p.getString("address","").isEmpty()&&transportGranted()&&!MonitorService.alive)begin();
    }
    private String loadDonationLink(){
        try(java.io.InputStream in=getAssets().open("paypal_link.txt")){
            java.io.ByteArrayOutputStream out=new java.io.ByteArrayOutputStream();byte[] buffer=new byte[512];int n;
            while((n=in.read(buffer))!=-1){if(out.size()+n>4096)return "";out.write(buffer,0,n);}
            String url=out.toString("UTF-8").trim();return DonationPolicy.validLink(url)?url:"";
        }catch(Exception e){return "";}
    }
    private boolean donationSafe(){return visible&&!isFinishing()&&!projected&&!(MonitorService.alive&&p.getBoolean("connected",false));}
    private LinearLayout buildDonation(){
        if(donationLink.isEmpty())return null;
        LinearLayout c=card(settingsPage);c.addView(text("Sostieni lo sviluppo",19,WHITE));
        c.addView(text("L'app è gratuita e tutte le funzioni restano disponibili. Il contributo a Stefano Bruno è facoltativo.",13,MUTED));
        supportButton(c,"Dona ora con PayPal",()->openDonation());
        supportButton(c,"Ho già donato",()->confirmDonation());
        c.addView(text("Promemoria ogni 7 giorni; dopo una donazione dichiarata, ogni 3 mesi. Nessuna verifica bancaria o raccolta di dati di pagamento.",12,MUTED));
        return c;
    }
    private void maybeDonation(){
        if(updateBusy||(updateDialog!=null&&updateDialog.isShowing())||donationLink.isEmpty()||!donationSafe()||!hasWindowFocus()||(donationDialog!=null&&donationDialog.isShowing()))return;
        // Old versions automatically showed a confirmation on return. Do not do that.
        if(p.getBoolean("donation_pending",false))p.edit().remove("donation_pending").apply();
        if(page==0&&DonationPolicy.due(System.currentTimeMillis(),p.getLong("donation_since",0),p.getLong("donation_last",0),p.getLong("donation_confirmed",0),p.getBoolean("donation_disabled",false)))showDonation(false);
    }
    private void showDonation(boolean manual){
        if(donationLink.isEmpty()||!donationSafe()){
            if(manual)Toast.makeText(this,tr("Riprova in sosta con centralina e Android Auto scollegati."),Toast.LENGTH_SHORT).show();return;
        }
        if(donationDialog!=null&&donationDialog.isShowing())return;
        LinearLayout body=new LinearLayout(this);body.setOrientation(1);body.setPadding(dp(22),dp(20),dp(22),dp(16));body.setBackground(rounded(CARD));
        TextView heart=text("♥",34,ACCENT);heart.setGravity(Gravity.CENTER);body.addView(heart);TextView title=text("Sostieni lo sviluppo",22,WHITE);title.setTypeface(Typeface.DEFAULT,Typeface.BOLD);title.setGravity(Gravity.CENTER);body.addView(title);gap(body,10);
        TextView message=text("Ti piace l’app? Con una piccola donazione puoi contribuire al suo sviluppo e ai futuri aggiornamenti.",15,MUTED);message.setGravity(Gravity.CENTER);body.addView(message);gap(body,16);
        Button donate=btn("Dona ora con PayPal");donate.setTextColor(0xffffffff);donate.setBackground(rounded(0xff0070ba));body.addView(donate,new LinearLayout.LayoutParams(-1,dp(48)));gap(body,8);
        Button already=btn("Ho già donato");body.addView(already,new LinearLayout.LayoutParams(-1,dp(48)));gap(body,8);
        Button later=btn(p.getLong("donation_confirmed",0)>0?"Ricordamelo tra 3 mesi":"Ricordamelo tra 7 giorni");later.setBackgroundColor(Color.TRANSPARENT);later.setTextColor(MUTED);body.addView(later,new LinearLayout.LayoutParams(-1,dp(48)));gap(body,5);
        TextView free=text("L’app rimane completamente gratuita.",12,MUTED);free.setGravity(Gravity.CENTER);body.addView(free);
        ScrollView popupScroll=new ScrollView(this);popupScroll.addView(body);donationDialog=new AlertDialog.Builder(this).setView(popupScroll).create();
        donate.setOnClickListener(v->{donationDialog.dismiss();openDonation();});already.setOnClickListener(v->{donationDialog.dismiss();confirmDonation();});later.setOnClickListener(v->{donationDialog.dismiss();Toast.makeText(this,tr("Grazie comunque!"),Toast.LENGTH_SHORT).show();});
        donationDialog.show();p.edit().putLong("donation_last",System.currentTimeMillis()).apply();
    }
    private void openDonation(){
        if(!donationSafe()||!DonationPolicy.validLink(donationLink)){Toast.makeText(this,tr("Riprova in sosta con centralina e Android Auto scollegati."),Toast.LENGTH_SHORT).show();return;}
        try{startActivity(new Intent(Intent.ACTION_VIEW,android.net.Uri.parse(donationLink)));p.edit().remove("donation_pending").putLong("donation_last",System.currentTimeMillis()).apply();}
        catch(ActivityNotFoundException|SecurityException ex){Toast.makeText(this,tr("Impossibile aprire PayPal"),Toast.LENGTH_SHORT).show();}
    }
    private void confirmDonation(){
        if(!donationSafe()||donationLink.isEmpty()){Toast.makeText(this,tr("Riprova in sosta con centralina e Android Auto scollegati."),Toast.LENGTH_SHORT).show();return;}
        donationDialog=new AlertDialog.Builder(this).setTitle(tr("Hai effettuato una donazione?"))
            .setMessage(tr("Conferma solo se hai completato il pagamento. I promemoria passeranno a una volta ogni tre mesi. Il pagamento non viene verificato dall’app."))
            .setNeutralButton(tr("Dona ora"),(d,w)->openDonation()).setNegativeButton(tr("Non ancora"),null).setPositiveButton(tr("Sì, ho donato"),(d,w)->{
                long now=System.currentTimeMillis();p.edit().putLong("donation_confirmed",now).putLong("donation_last",now).apply();Toast.makeText(this,tr("Grazie per il sostegno!"),Toast.LENGTH_LONG).show();}).create();
        donationDialog.show();
    }
    private LinearLayout buildUpdates(){
        LinearLayout c=card(settingsPage);c.addView(text("Aggiornamenti app",20,WHITE));
        c.addView(text("Versione installata: "+appVersion(),14,MUTED));
        addToggle(c,"Controlla aggiornamenti automaticamente", "update_auto",true);
        updateStatus=text("Controllo HTTPS ogni 24 ore, solo a veicolo scollegato.",12,MUTED);c.addView(updateStatus);gap(c,8);
        Button check=btn("Verifica aggiornamenti");c.addView(check);check.setOnClickListener(v->checkUpdates(true));
        c.addView(text("Download facoltativo. Android richiede conferma per installare.",12,MUTED));
        return c;
    }
    private boolean updateSafe(){return !inviting()&&updateResumed&&donationSafe()&&!isDestroyed()&&!(donationDialog!=null&&donationDialog.isShowing());}
    private boolean updateCancelled(long epoch){return epoch!=updateEpoch||!updateResumed||!visible||projected||(MonitorService.alive&&p.getBoolean("connected",false));}
    private void cancelUpdate(){boolean pending=updateBusy;updateEpoch++;updateBusy=false;if(updateDialog!=null&&updateDialog.isShowing())updateDialog.dismiss();if(pending)updateMessage("Controllo o download interrotto. Riprova in sosta.",false);}
    private void updateMessage(String message,boolean toast){message=tr(message);if(updateStatus!=null)updateStatus.setText(message);if(toast)Toast.makeText(this,message,Toast.LENGTH_LONG).show();}
    private void checkUpdates(boolean manual){
        if(!updateSafe()){if(manual)updateMessage("Verifica in sosta con ECU e Android Auto scollegati.",true);return;}
        if(updateBusy||updateDialog!=null&&updateDialog.isShowing())return;
        long now=System.currentTimeMillis();if(!manual&&(!hasWindowFocus()||!p.getBoolean("update_auto",true)||!UpdatePolicy.due(p.getLong("update_last_check",0),now)))return;
        p.edit().putLong("update_last_check",now).apply();updateBusy=true;long epoch=++updateEpoch;updateMessage("Verifica aggiornamenti…",false);
        new Thread(()->{try{
            AppUpdater.Release r=AppUpdater.check(()->updateCancelled(epoch));long current=AppUpdater.code(getPackageManager().getPackageInfo(getPackageName(),0));
            h.post(()->{if(epoch!=updateEpoch)return;updateBusy=false;if(!updateSafe())return;if(UpdatePolicy.newer(r.code,current)){updateMessage("Disponibile: "+r.name,false);offerUpdate(r);}else updateMessage("App aggiornata.",manual);});
        }catch(Exception e){h.post(()->{if(epoch!=updateEpoch)return;updateBusy=false;if(updateSafe())updateMessage("Verifica non riuscita. Riprova più tardi.",manual);});}},"UpdateCheck").start();
    }
    private void offerUpdate(AppUpdater.Release release){
        if(!updateSafe())return;
        LinearLayout body=new LinearLayout(this);body.setOrientation(1);body.setPadding(dp(22),dp(20),dp(22),dp(12));
        body.addView(text("Aggiornamento disponibile",22,WHITE));gap(body,8);body.addView(text(tr("Installata: ")+appVersion()+"\n"+tr("Nuova versione: ")+release.name,15,GREEN));gap(body,12);
        body.addView(text(release.notes.isEmpty()?"Nuovo aggiornamento disponibile.":release.notes,14,WHITE));gap(body,12);
        Button install=btn("Scarica e installa aggiornamento");install.setBackground(rounded(ACCENT));install.setTextColor(AlfaTheme.index(p)==0?Color.WHITE:BG);body.addView(install);gap(body,8);
        Button later=btn("Più tardi");body.addView(later);gap(body,8);body.addView(text("La firma deve coincidere con quella installata. Conferma richiesta da Android.",12,MUTED));
        ScrollView sc=new ScrollView(this);sc.addView(body);updateDialog=new AlertDialog.Builder(this).setView(sc).create();
        later.setOnClickListener(v->updateDialog.dismiss());install.setOnClickListener(v->{updateDialog.dismiss();downloadUpdate(release);});updateDialog.show();
    }
    private void downloadUpdate(AppUpdater.Release release){
        if(!updateSafe()||updateBusy)return;
        if(!getPackageManager().canRequestPackageInstalls()){
            updateDialog=new AlertDialog.Builder(this).setTitle(tr("Autorizzazione Android")).setMessage(tr("Consenti a questa app di installare aggiornamenti da questa fonte. Poi torna qui e premi Verifica aggiornamenti.")).setNegativeButton(tr("Annulla"),null).setPositiveButton(tr("Apri impostazioni"),(d,w)->{if(updateSafe())try{startActivity(new Intent(android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,android.net.Uri.parse("package:"+getPackageName())));}catch(Exception e){updateMessage("Impostazione non disponibile su questo dispositivo.",true);}}).show();return;
        }
        updateBusy=true;long epoch=++updateEpoch;updateMessage("Download e verifica firma…",false);
        updateDialog=new AlertDialog.Builder(this).setTitle(tr("Download aggiornamento")).setMessage(tr("Verifica integrità e firma dell’APK…")).setNegativeButton(tr("Annulla"),(d,w)->cancelUpdate()).setCancelable(false).create();updateDialog.show();
        new Thread(()->{try{java.io.File file=AppUpdater.download(this,release,()->updateCancelled(epoch));h.post(()->{if(epoch!=updateEpoch)return;updateBusy=false;if(updateDialog!=null)updateDialog.dismiss();if(!updateSafe())return;updateMessage("APK verificato. Conferma l’installazione.",false);try{AppUpdater.install(this,file);}catch(Exception e){updateMessage("Installazione non disponibile: "+e.getMessage(),true);}});}catch(Exception e){h.post(()->{if(epoch!=updateEpoch)return;updateBusy=false;if(updateDialog!=null)updateDialog.dismiss();if(updateSafe())updateMessage("Aggiornamento non installato: "+e.getMessage(),true);});}},"UpdateDownload").start();
    }
    private String appVersion(){return BuildConfig.VERSION_NAME;}
    private TextView authorLink(){
        TextView author=text("",12,MUTED);
        android.text.SpannableString label=new android.text.SpannableString(tr("App creata da ")+"Stefano Bruno");
        int from=tr("App creata da ").length();
        label.setSpan(new android.text.style.ForegroundColorSpan(ACCENT),from,label.length(),android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        label.setSpan(new android.text.style.UnderlineSpan(),from,label.length(),android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        author.setText(label);author.setMinHeight(dp(44));author.setGravity(Gravity.CENTER_VERTICAL);author.setFocusable(true);
        author.setContentDescription(label+". "+tr("Tocca per contattare lo sviluppatore"));
        author.setOnClickListener(v->openSupportMail(SupportMail.GENERAL,null));return author;
    }
    private static final String TELEGRAM_INVITE="https://t.me/+nvUV3g_yNpBiZTE0";
    private void openTelegramCommunity(){
        try{
            startActivity(new Intent(Intent.ACTION_VIEW,android.net.Uri.parse(TELEGRAM_INVITE)));
        }catch(android.content.ActivityNotFoundException | SecurityException ex){
            new AlertDialog.Builder(this).setTitle("Telegram").setMessage(TELEGRAM_INVITE)
                .setPositiveButton(tr("Copia invito"),(dialog,which)->{
                    android.content.ClipboardManager clipboard=getSystemService(android.content.ClipboardManager.class);
                    if(clipboard!=null)clipboard.setPrimaryClip(android.content.ClipData.newPlainText("Telegram",TELEGRAM_INVITE));
                }).setNegativeButton(tr("Chiudi"),null).show();
        }
    }
    private void supportButton(LinearLayout card,String label,Runnable task){Button b=btn(label);card.addView(b);b.setOnClickListener(v->task.run());gap(card,5);}
    private TextView pollProfile,settingsModel,settingsAdapter,settingsConnection,settingsTheme; private Switch settingsAuto;
    private LinearLayout appHeader,settingsMenu,settingsDetails;
    private final Map<String,LinearLayout> settingsPanels=new LinkedHashMap<>();
    private String settingsSection="";
    private LinearLayout settingsColumn(){LinearLayout c=new LinearLayout(this);c.setOrientation(1);return c;}
    private void settingsHeading(LinearLayout parent,String name){
        TextView t=text(name,11,ACCENT);t.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));t.setLetterSpacing(.08f);t.setPadding(dp(4),dp(8),0,dp(9));parent.addView(t);
    }
    private void settingsDivider(LinearLayout parent){View line=new View(this);line.setBackgroundColor(p.getBoolean("light",false)?0xffe6dfe2:0xff303843);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(1));lp.setMargins(dp(42),0,0,0);parent.addView(line,lp);}
    private android.graphics.drawable.RippleDrawable settingsRipple(){
        return new android.graphics.drawable.RippleDrawable(ColorStateList.valueOf(p.getBoolean("light",false)?0x16000000:0x24ffffff),null,rounded(Color.WHITE));
    }
    private TextView settingsRow(LinearLayout parent,int drawable,String title,String subtitle,boolean red,Runnable action){
        if(parent.getChildCount()>0)settingsDivider(parent);
        LinearLayout item=row(parent);item.setGravity(Gravity.CENTER_VERTICAL);item.setPadding(dp(3),dp(12),dp(2),dp(12));item.setMinimumHeight(dp(68));item.setBackground(settingsRipple());item.setFocusable(true);item.setOnClickListener(v->action.run());
        ImageView icon=new ImageView(this);icon.setImageResource(drawable);icon.setColorFilter(red?ACCENT:MUTED);item.addView(icon,new LinearLayout.LayoutParams(dp(23),dp(23)));
        LinearLayout labels=settingsColumn();LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);lp.setMargins(dp(13),0,dp(8),0);item.addView(labels,lp);
        TextView label=text(title,15,WHITE);label.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));labels.addView(label);
        TextView detail=text(subtitle,12,MUTED);detail.setPadding(0,dp(3),0,0);labels.addView(detail);
        TextView chevron=text("›",26,MUTED);chevron.setGravity(Gravity.CENTER);item.addView(chevron,new LinearLayout.LayoutParams(dp(20),-2));return detail;
    }
    private void styleSettingsControls(LinearLayout panel){
        for(int i=0;i<panel.getChildCount();i++){
            View v=panel.getChildAt(i);
            if(v instanceof Switch){Switch sw=(Switch)v;sw.setMinHeight(dp(48));sw.setTextSize(14);sw.setSwitchPadding(dp(10));sw.setThumbTintList(new ColorStateList(new int[][]{new int[]{android.R.attr.state_checked},new int[]{}},new int[]{ACCENT,MUTED}));sw.setTrackTintList(new ColorStateList(new int[][]{new int[]{android.R.attr.state_checked},new int[]{}},new int[]{p.getBoolean("light",false)?0xffedb5bb:0xff74343d,p.getBoolean("light",false)?0xffded8db:0xff404954}));}
            else if(v instanceof Button){Button b=(Button)v;b.setMinHeight(dp(48));b.setTextSize(14);b.setGravity(Gravity.CENTER_VERTICAL|Gravity.START);b.setPadding(dp(12),dp(8),dp(12),dp(8));GradientDrawable surface=rounded(b.getId()==R.id.telegram_community?0xff41b5ef:p.getBoolean("light",false)?0xfff1ecee:0xff202832);surface.setCornerRadius(dp(10));b.setBackground(new android.graphics.drawable.RippleDrawable(ColorStateList.valueOf(p.getBoolean("light",false)?0x16000000:0x24ffffff),surface,null));if(b.getLayoutParams() instanceof LinearLayout.LayoutParams){LinearLayout.LayoutParams lp=(LinearLayout.LayoutParams)b.getLayoutParams();lp.topMargin=dp(4);lp.bottomMargin=dp(4);b.setLayoutParams(lp);}}
            else if(v instanceof LinearLayout)styleSettingsControls((LinearLayout)v);
        }
        if(panel.getChildCount()>0&&panel.getChildAt(0) instanceof TextView){TextView t=(TextView)panel.getChildAt(0);t.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));t.setPadding(0,0,0,dp(8));}
    }
    private void settingsPanel(String name,LinearLayout... cards){
        LinearLayout panel=settingsColumn();settingsDetails.addView(panel,new LinearLayout.LayoutParams(-1,-2));settingsPanels.put(name,panel);panel.setVisibility(View.GONE);
        LinearLayout back=row(panel);back.setGravity(Gravity.CENTER_VERTICAL);back.setMinimumHeight(dp(48));back.setPadding(dp(2),dp(5),dp(4),dp(5));back.setBackground(settingsRipple());back.setFocusable(true);back.setOnClickListener(v->openSettingsSection(""));TextView arrow=text("‹",28,ACCENT);back.addView(arrow);TextView link=text("  Impostazioni",15,ACCENT);back.addView(link);back.setContentDescription(tr("Torna alle impostazioni"));
        TextView heading=text(name,24,WHITE);heading.setTypeface(Typeface.DEFAULT,Typeface.BOLD);panel.addView(heading);gap(panel,12);
        for(LinearLayout c:cards){if(c==null)continue;styleSettingsControls(c);panel.addView(c,new LinearLayout.LayoutParams(-1,-2));gap(panel,10);}
    }
    private void buildSettingsMenu(LinearLayout connection,LinearLayout display,LinearLayout audio,LinearLayout priority,LinearLayout events,LinearLayout visual,LinearLayout maintenance,LinearLayout pro,LinearLayout tests,LinearLayout diag,LinearLayout backup,LinearLayout carPanel,LinearLayout support,LinearLayout donation,LinearLayout updates){
        // Reparent the existing controls: all listeners and preference keys remain in place.
        settingsPage.removeAllViews();settingsMenu=settingsColumn();settingsPage.addView(settingsMenu);settingsDetails=settingsColumn();settingsPage.addView(settingsDetails);settingsDetails.setVisibility(View.GONE);
        TextView title=text("Impostazioni",26,WHITE);title.setTypeface(Typeface.DEFAULT,Typeface.BOLD);settingsMenu.addView(title);gap(settingsMenu,6);
        settingsHeading(settingsMenu,"CONNESSIONE E MONITORAGGIO");LinearLayout group=card(settingsMenu);group.setPadding(dp(12),0,dp(12),0);
        settingsModel=settingsRow(group,R.drawable.ic_settings_car,"Profilo vettura","",false,this::chooseModel);
        settingsAdapter=settingsRow(group,R.drawable.ic_ecu_bluetooth,"Adattatore OBD","",false,this::choose);
        settingsConnection=settingsRow(group,R.drawable.ic_settings_link,"Connessione automatica","",false,()->openSettingsSection("Connessione e diagnostica"));
        pollProfile=settingsRow(group,R.drawable.ic_nav_monitor,"Frequenza aggiornamento",PollSchedule.profile(PollSchedule.values(p.getAll())),false,this::showPollSettings);
        settingsRow(group,R.drawable.ic_settings_bell,"Audio e vibrazione","Avvisi prioritari e test audio",false,()->openSettingsSection("Audio e vibrazione"));
        settingsRow(group,R.drawable.ic_settings_battery,"Risparmio energetico","Sensori, garage e funzioni avanzate",false,()->openSettingsSection("Risparmio e funzioni avanzate"));
        settingsHeading(settingsMenu,"ASPETTO E GESTIONE APPLICAZIONE");group=card(settingsMenu);group.setPadding(dp(12),0,dp(12),0);
        settingsRow(group,R.drawable.ic_parking_pin,"La mia auto","Parcheggio automatico e posizione",false,()->startActivity(new Intent(this,ParkingActivity.class)));
        settingsTheme=settingsRow(group,R.drawable.ic_settings_display,"Aspetto monitor","",false,()->openSettingsSection("Aspetto monitor"));
        settingsRow(group,R.drawable.ic_settings_display,"Lingua",AppLanguage.name(p),false,this::chooseLanguage);
        settingsRow(group,R.drawable.ic_settings_download,"Aggiornamenti app","Versione "+appVersion(),false,()->openSettingsSection("Aggiornamenti app"));
        settingsRow(group,R.drawable.ic_settings_log,"Statistiche e privacy","Condivisione facoltativa",false,()->openSettingsSection("Statistiche e privacy"));
        settingsRow(group,R.drawable.ic_settings_backup,"Backup e ripristino","Preferenze e storico",false,()->openSettingsSection("Backup e ripristino"));
        settingsRow(group,R.drawable.ic_settings_car,"Android Auto","Dashboard sperimentale",false,()->openSettingsSection("Android Auto"));
        settingsRow(group,R.drawable.ic_settings_tool,"Manutenzione","Promemoria e registro interventi",false,()->openSettingsSection("Manutenzione"));
        settingsHeading(settingsMenu,"SUPPORTO E SVILUPPO");group=card(settingsMenu);group.setPadding(dp(12),0,dp(12),0);
        settingsRow(group,R.drawable.ic_settings_chat,"Segnalazioni e suggerimenti","Aiutaci a migliorare l’app",false,this::showFeedback);
        settingsRow(group,R.drawable.ic_settings_log,"Registro diagnostico","Connessione OBD e invio diagnostica",false,()->openSettingsSection("Connessione e diagnostica"));
        settingsRow(group,R.drawable.ic_settings_info,"Assistenza e informazioni","Contatti, guida rapida e novità",false,()->openSettingsSection("Assistenza e informazioni"));
        if(donation!=null)settingsRow(group,R.drawable.ic_settings_heart,"Sostieni lo sviluppo","Donazione facoltativa tramite PayPal",true,()->openSettingsSection("Sostieni lo sviluppo"));
        gap(settingsMenu,10);TextView credits=text("ROSSO ALFA PRO · "+appVersion(),12,ACCENT);credits.setGravity(Gravity.CENTER);settingsMenu.addView(credits);TextView author=authorLink();author.setGravity(Gravity.CENTER);settingsMenu.addView(author);TextView site=text("www.brunoriservice.it",12,MUTED);site.setGravity(Gravity.CENTER);settingsMenu.addView(site);
        settingsPanel("Statistiche e privacy",buildAnalytics());settingsPanel("Connessione e diagnostica",connection,diag);settingsPanel("Audio e vibrazione",audio,priority,events,tests);settingsPanel("Risparmio e funzioni avanzate",pro);settingsPanel("Aspetto monitor",display,visual);settingsPanel("Aggiornamenti app",updates);settingsPanel("Backup e ripristino",backup);settingsPanel("Android Auto",carPanel);settingsPanel("Manutenzione",maintenance);settingsPanel("Assistenza e informazioni",support);if(donation!=null)settingsPanel("Sostieni lo sviluppo",donation);
        refreshSettingsMenu();
    }
    private void chooseLanguage(){
        new AlertDialog.Builder(this).setTitle(tr("Lingua")).setSingleChoiceItems(AppLanguage.LANGUAGES,AppLanguage.index(p),(d,i)->{
            p.edit().putString(AppLanguage.KEY,AppLanguage.CODES[i]).apply();DpfWidget.update(this);d.dismiss();recreate();
        }).setNegativeButton(tr("Annulla"),null).show();
    }
    private LinearLayout buildAnalytics(){
        LinearLayout holder=settingsColumn();LinearLayout c=card(holder);holder.removeView(c);
        c.addView(text("Statistiche di utilizzo",19,WHITE));
        c.addView(text("Statistiche aggregate di utilizzo, attive per impostazione predefinita dopo la prima informativa. Puoi disattivarle in qualsiasi momento, senza perdere funzioni.",14,MUTED));
        analyticsSwitch=new Switch(this);analyticsSwitch.setText(tr("Condividi statistiche di utilizzo"));analyticsSwitch.setTextColor(WHITE);c.addView(analyticsSwitch);
        analyticsStatus=text("",12,MUTED);c.addView(analyticsStatus);
        analyticsSwitch.setOnCheckedChangeListener((v,checked)->{if(analyticsUiUpdate)return;if(checked&&UsageAnalytics.needsNotice(this)){refreshAnalytics();showAnalyticsNotice();return;}UsageAnalytics.setEnabled(this,checked);refreshAnalytics();});
        c.addView(text("Invio HTTPS a brunoriservice.it di un codice casuale pseudonimo, versione app e Android, apertura e uso FAP giornalieri. Nessun dato OBD, targa, posizione o identificativo hardware. L’IP può risultare nei log tecnici. I dati giornalieri sono conservati fino a 90 giorni; le installazioni inattive vengono eliminate dopo 365 giorni. La disattivazione interrompe gli invii e richiede la cancellazione dal server.",12,MUTED));
        Button privacy=btn("Informativa statistiche");c.addView(privacy);privacy.setOnClickListener(v->{try{startActivity(new Intent(Intent.ACTION_VIEW,android.net.Uri.parse("https://www.brunoriservice.it/dpf-monitor/analytics/privacy.php")));}catch(Exception e){Toast.makeText(this,tr("Informativa non raggiungibile"),Toast.LENGTH_SHORT).show();}});
        Button retry=btn("Riprova sincronizzazione / cancellazione");c.addView(retry);retry.setOnClickListener(v->{UsageAnalytics.retry(this);refreshAnalytics();});
        refreshAnalytics();return c;
    }
    private void showAnalyticsNotice(){
        if(!UsageAnalytics.needsNotice(this)||isFinishing()||(analyticsNotice!=null&&analyticsNotice.isShowing()))return;
        final boolean initial=UsageAnalytics.defaultChoice(this);
        analyticsNotice=new AlertDialog.Builder(this).setTitle(tr("Statistiche di utilizzo"))
            .setMessage(tr("Per migliorare l’app, il nostro server elabora statistiche aggregate su installazioni, versioni e utilizzo giornaliero. Si usa un codice casuale pseudonimo, non un identificativo del telefono. Nessun dato della vettura, posizione o diagnosi viene inviato. ")+" "+(initial?tr("Le statistiche sono attive di default dopo questa informativa."):tr("La tua precedente disattivazione resta valida."))+tr(" Puoi disattivarle ora o in Impostazioni > Statistiche e privacy. Informativa completa: brunoriservice.it/dpf-monitor/analytics/privacy.php"))
            .setPositiveButton(tr("Continua"),(d,w)->{UsageAnalytics.acknowledgeNotice(this,initial);refreshAnalytics();})
            .setNegativeButton(tr("Disattiva statistiche"),(d,w)->{UsageAnalytics.acknowledgeNotice(this,false);refreshAnalytics();})
            .setNeutralButton(tr("Informativa"),(d,w)->{try{startActivity(new Intent(Intent.ACTION_VIEW,android.net.Uri.parse("https://www.brunoriservice.it/dpf-monitor/analytics/privacy.php")));}catch(Exception e){Toast.makeText(this,tr("Informativa non raggiungibile"),Toast.LENGTH_SHORT).show();}}).create();
        analyticsNotice.show();
    }
    private void refreshAnalytics(){if(analyticsSwitch==null)return;analyticsUiUpdate=true;analyticsSwitch.setChecked(UsageAnalytics.enabled(this));analyticsSwitch.setEnabled(!UsageAnalytics.deleting(this));analyticsUiUpdate=false;analyticsStatus.setText(UsageAnalytics.status(this));}
    private void openSettingsSection(String name){
        if(settingsMenu==null)return;settingsSection=settingsPanels.containsKey(name)?name:"";boolean home=settingsSection.isEmpty();settingsMenu.setVisibility(home?View.VISIBLE:View.GONE);settingsDetails.setVisibility(home?View.GONE:View.VISIBLE);
        for(Map.Entry<String,LinearLayout> entry:settingsPanels.entrySet())entry.getValue().setVisibility(entry.getKey().equals(settingsSection)?View.VISIBLE:View.GONE);
        scroll.post(()->scroll.scrollTo(0,0));refreshSettingsMenu();if(page==3)refreshAutoDiagnostic();
    }
    private void menuValue(TextView view,String value){if(view!=null&&!tr(value).contentEquals(view.getText()))view.setText(tr(value));}
    private void refreshSettingsMenu(){
        if(settingsAuto!=null&&settingsAuto.isChecked()!=auto.isChecked())settingsAuto.setChecked(auto.isChecked());menuValue(settingsModel,p.getString("model","Stelvio")+" 2.2 Diesel");menuValue(settingsAdapter,p.getString("adapter","Nessun adattatore selezionato"));menuValue(settingsConnection,p.getBoolean("auto",false)?"Attiva":"Disattivata");menuValue(pollProfile,PollSchedule.profile(PollSchedule.values(p.getAll())));menuValue(settingsTheme,p.getBoolean("light",false)?"Tema chiaro":AppLanguage.index(p)==0?"Tema scuro Rosso Alfa":tr("Tema scuro")+" · "+AlfaTheme.names[AlfaTheme.index(p)]);
    }
    private void stylePollProfiles(Button[] buttons,int[] values){
        String selected=PollSchedule.profile(values);
        for(int i=0;i<buttons.length;i++){Button b=buttons[i];if(b==null)continue;boolean active=PollSchedule.NAMES[i].equals(selected);GradientDrawable d=rounded(active?(p.getBoolean("light",false)?0xfffce4e7:0xff48232b):(p.getBoolean("light",false)?0xffeee5e8:0xff202832));d.setCornerRadius(dp(12));if(active)d.setStroke(dp(1),ACCENT);b.setTextColor(active?ACCENT:WHITE);b.setBackground(new android.graphics.drawable.RippleDrawable(ColorStateList.valueOf(0x20ffffff),d,null));b.setSelected(active);}
    }
    private void showPollSettings(){
        int[] values=PollSchedule.values(p.getAll());
        ScrollView scroll=new ScrollView(this);LinearLayout content=settingsColumn();content.setPadding(dp(16),dp(12),dp(16),dp(8));scroll.addView(content);
        content.addView(text("Personalizza le letture della centralina",13,MUTED));gap(content,8);
        LinearLayout presets=card(content);presets.addView(text("PROFILI DI LETTURA",11,MUTED));gap(presets,8);
        TextView profile=text(PollSchedule.profile(values),16,ACCENT);profile.setTypeface(Typeface.DEFAULT,Typeface.BOLD);presets.addView(profile);gap(presets,8);
        LinearLayout profiles=row(presets);SeekBar[] sliders=new SeekBar[values.length];Button[] buttons=new Button[PollSchedule.NAMES.length];
        for(int i=0;i<PollSchedule.NAMES.length;i++){final int index=i;Button b=btn(PollSchedule.NAMES[i]);buttons[i]=b;b.setTextSize(12);b.setPadding(dp(2),dp(4),dp(2),dp(4));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(48),1);lp.setMargins(dp(2),0,dp(2),0);profiles.addView(b,lp);b.setOnClickListener(v->{for(int k=0;k<values.length;k++)sliders[k].setProgress((PollSchedule.PROFILES[index][k]-PollSchedule.MIN[k])/PollSchedule.STEP[k]);});}
        LinearLayout controls=card(content);
        for(int i=0;i<values.length;i++){
            final int index=i;if(i>0){View line=new View(this);line.setBackgroundColor(p.getBoolean("light",false)?0xffe6dfe2:0xff303843);controls.addView(line,new LinearLayout.LayoutParams(-1,dp(1)));gap(controls,10);}
            LinearLayout labelRow=row(controls);labelRow.setGravity(Gravity.CENTER_VERTICAL);TextView label=text(PollSchedule.LABELS[i],14,WHITE);labelRow.addView(label,new LinearLayout.LayoutParams(0,-2,1));TextView val=text(seconds(values[i]),17,ACCENT);val.setTypeface(Typeface.DEFAULT,Typeface.BOLD);val.setPadding(dp(6),0,0,0);labelRow.addView(val);
            SeekBar slider=new SeekBar(this);sliders[i]=slider;slider.setContentDescription(PollSchedule.LABELS[i]);slider.setMax((PollSchedule.MAX[i]-PollSchedule.MIN[i])/PollSchedule.STEP[i]);slider.setProgress((values[i]-PollSchedule.MIN[i])/PollSchedule.STEP[i]);slider.setProgressTintList(ColorStateList.valueOf(ACCENT));slider.setThumbTintList(ColorStateList.valueOf(ACCENT));controls.addView(slider,new LinearLayout.LayoutParams(-1,dp(42)));
            slider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar bar,int progress,boolean user){values[index]=PollSchedule.MIN[index]+progress*PollSchedule.STEP[index];val.setText(seconds(values[index]));profile.setText(tr(PollSchedule.profile(values)));stylePollProfiles(buttons,values);}public void onStartTrackingTouch(SeekBar bar){}public void onStopTrackingTouch(SeekBar bar){}});
        }
        stylePollProfiles(buttons,values);
        LinearLayout info=card(content);TextView protect=text("Priorità al monitoraggio FAP",15,GREEN);protect.setTypeface(Typeface.DEFAULT,Typeface.BOLD);info.addView(protect);gap(info,5);info.addView(text("Intervalli minimi: le risposte OBD possono allungarli. Lo stato rigenerazione viene controllato a ogni ciclo; intasamento, temperatura e pressione vengono riletti anche ai cambi di stato. AdBlue solo a ciclo inattivo.",12,MUTED));
        supportButton(content,"Ripristina valori predefiniti",()->{for(int k=0;k<values.length;k++)sliders[k].setProgress((PollSchedule.DEFAULTS[k]-PollSchedule.MIN[k])/PollSchedule.STEP[k]);});
        new AlertDialog.Builder(this).setTitle(tr("Frequenza aggiornamento")).setView(scroll).setNegativeButton(tr("Annulla"),null).setPositiveButton(tr("Salva"),(d,w)->{SharedPreferences.Editor ed=p.edit();for(int i=0;i<values.length;i++)ed.putInt(PollSchedule.KEYS[i],values[i]);ed.putBoolean(PollSchedule.MANUAL,true).apply();pollProfile.setText(tr(PollSchedule.profile(values)));Toast.makeText(this,tr("Frequenze salvate"),Toast.LENGTH_SHORT).show();}).show();
    }
    private static String seconds(int ms){return String.format(Locale.ITALIAN,ms%1000==0?"%.0f s":"%.1f s",ms/1000.0);}
    private void showFeedback(){
        LinearLayout content=new LinearLayout(this);content.setOrientation(1);content.setPadding(dp(18),dp(10),dp(18),dp(10));
        RadioGroup types=new RadioGroup(this);RadioButton problem=new RadioButton(this);problem.setId(View.generateViewId());problem.setText(tr("Segnala un problema"));problem.setTextColor(WHITE);types.addView(problem);RadioButton idea=new RadioButton(this);idea.setId(View.generateViewId());idea.setText(tr("Suggerisci una funzionalità"));idea.setTextColor(WHITE);types.addView(idea);types.check(problem.getId());content.addView(types);
        EditText message=new EditText(this);message.setTextColor(WHITE);message.setHintTextColor(MUTED);message.setGravity(Gravity.TOP);message.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE);message.setMinLines(4);message.setMaxLines(6);message.setHint(tr("Descrivi il problema riscontrato..."));content.addView(message);
        types.setOnCheckedChangeListener((g,id)->message.setHint(id==idea.getId()?tr("Descrivi la funzionalità che vorresti aggiungere..."):tr("Descrivi il problema riscontrato...")));
        CheckBox technical=new CheckBox(this);technical.setText(tr("Includi versione app e informazioni tecniche"));technical.setTextColor(WHITE);technical.setChecked(true);content.addView(technical);content.addView(text("Apre una bozza email. Nessun invio automatico; nessun log allegato.",12,MUTED));
        new AlertDialog.Builder(this).setTitle(tr("Segnalazioni e suggerimenti")).setView(content).setNegativeButton(tr("Annulla"),null).setPositiveButton(tr("Invia via email"),(d,w)->{String category=types.getCheckedRadioButtonId()==idea.getId()?SupportMail.SUGGESTION:SupportMail.PROBLEM;String body=SupportMail.feedback(category,message.getText().toString(),technical.isChecked()?appVersion():null,technical.isChecked()?p.getString("model","Stelvio"):null);launchSupportMail(SupportMail.subject(category),body);}).show();
    }
    private LinearLayout buildSupport(){
        LinearLayout support=card(settingsPage);support.addView(text("Assistenza e informazioni",19,WHITE));gap(support,7);
        support.addView(authorLink());support.addView(text(SupportMail.ADDRESS,13,MUTED));gap(support,8);
        Button telegram=btn("Unisciti alla community Telegram");
        telegram.setId(R.id.telegram_community);
        telegram.setCompoundDrawablesRelativeWithIntrinsicBounds(R.drawable.ic_telegram,0,0,0);
        telegram.setCompoundDrawablePadding(dp(10));
        telegram.setTextColor(0xff06283c);
        telegram.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
        telegram.setOnClickListener(v->openTelegramCommunity());
        support.addView(telegram);gap(support,5);
        supportButton(support,"Contatta lo sviluppatore",()->openSupportMail(SupportMail.GENERAL,null));
        supportButton(support,"Segnalazioni e suggerimenti",this::showFeedback);
        supportButton(support,"Invia diagnostica allo sviluppatore",this::previewSupportDiagnostic);
        support.addView(text("Nessun invio automatico. Il registro viene aggiunto alla bozza solo dopo conferma.",12,MUTED));gap(support,8);
        supportButton(support,"Guida rapida",()->new AlertDialog.Builder(this).setTitle(tr("Guida rapida")).setMessage(String.join("\n\n","1. "+tr("A veicolo fermo, scegli il lettore OBD e autorizza Bluetooth e notifiche."),"2. "+tr("Attiva la connessione automatica. Il tono conferma la lettura dei due parametri FAP."),"3. "+tr("In Motore, attiva i sensori aggiuntivi dalle impostazioni per leggere giri e refrigerante. La pressione olio richiede Oil Monitor e un veicolo compatibile."),"4. "+tr("In Audio e vibrazione, scegli separatamente l’altoparlante per la voce e dove mostrare le notifiche. Non disturbare può limitare gli avvisi."),"5. "+tr("Se la connessione si interrompe, chiudi le altre app OBD, verifica le restrizioni della batteria e consulta il registro diagnostico."),"6. "+tr("Le letture sono indicative. Segui sempre le spie e le istruzioni del costruttore. Android Auto è sperimentale."))).setPositiveButton(tr("Chiudi"),null).show());
        supportButton(support,"Novità della versione",()->new AlertDialog.Builder(this).setTitle(tr("Novità della versione")+" · "+appVersion()).setMessage(tr("Durante la rigenerazione, brevi mancanze di dati non azzerano il timer. L’avviso di fine richiede due letture valide consecutive con ciclo inattivo.")+"\n\n"+tr("Personalizza i sei riquadri in Impostazioni → Android Auto. Durante la rigenerazione, stato e avanzamento si illuminano di arancione.")).setPositiveButton("OK",null).show());
        gap(support,6);support.addView(text("Versione "+appVersion(),13,WHITE));support.addView(text("Copyright © 2026 Stefano Bruno",12,MUTED));
        return support;
    }
    private void previewSupportDiagnostic(){
        // Refresh the existing read-only diagnostics in Settings, without initiating OBD traffic.
        refreshAutoDiagnostic();
        String report=SupportMail.cleanDiagnostic((autoDiagnostic==null?"Diagnostica non disponibile":autoDiagnostic.getText().toString())+"\n\nUltimi eventi:\n"+p.getString("connection_log","Nessun evento registrato"));
        ScrollView view=new ScrollView(this);TextView details=text(report,13,WHITE);details.setTextIsSelectable(true);details.setPadding(dp(18),dp(10),dp(18),dp(10));view.addView(details);
        new AlertDialog.Builder(this).setTitle(tr("Condividere questa diagnostica?")).setMessage(tr("Controlla i dati prima di inviarli. Gli indirizzi MAC e IPv4 riconoscibili sono oscurati; orari e dettagli tecnici restano visibili. Nessuna email sarà inviata automaticamente.")).setView(view).setNegativeButton(tr("Annulla"),null).setPositiveButton(tr("Apri bozza email"),(d,w)->openSupportMail(SupportMail.PROBLEM,report)).show();
    }
    private void openSupportMail(String category,String diagnostic){
        launchSupportMail(SupportMail.subject(category),SupportMail.body(category,appVersion(),diagnostic));
    }
    private void launchSupportMail(String subject,String body){
        // ACTION_SENDTO + mailto limits the intent to email handlers; no account or internet required by this app.
        android.net.Uri uri=android.net.Uri.parse("mailto:"+SupportMail.ADDRESS+"?subject="+android.net.Uri.encode(subject)+"&body="+android.net.Uri.encode(body));
        try{startActivity(new Intent(Intent.ACTION_SENDTO,uri));}
        catch(ActivityNotFoundException | SecurityException ex){new AlertDialog.Builder(this).setTitle(tr("Nessuna app email disponibile")).setMessage(tr("Puoi copiare i dati della bozza e incollarli nel tuo servizio di posta.")).setNegativeButton(tr("Chiudi"),null).setPositiveButton(tr("Copia bozza"),(d,w)->{android.content.ClipboardManager clipboard=getSystemService(android.content.ClipboardManager.class);if(clipboard!=null){clipboard.setPrimaryClip(ClipData.newPlainText(tr("Bozza assistenza"),"A: "+SupportMail.ADDRESS+"\nOggetto: "+subject+"\n\n"+body));Toast.makeText(this,tr("Bozza copiata"),Toast.LENGTH_SHORT).show();}}).show();}
    }
    private CompanionDeviceManager cdm(){return getSystemService(CompanionDeviceManager.class);}
    private boolean associated(String addr){try{if(Build.VERSION.SDK_INT>=33){for(AssociationInfo a:cdm().getMyAssociations())if(a.getDeviceMacAddress()!=null&&a.getDeviceMacAddress().toString().equalsIgnoreCase(addr))return true;}else{for(String a:cdm().getAssociations())if(a.equalsIgnoreCase(addr))return true;}}catch(Exception ignored){}return false;}
    private void clearPresence(){String old=p.getString("observed_address","");if(Build.VERSION.SDK_INT>=31&&!old.isEmpty())try{cdm().stopObservingDevicePresence(old);}catch(Exception ignored){}p.edit().remove("observed_address").apply();}
    private void registerPresence(String addr){try{cdm().startObservingDevicePresence(addr);p.edit().putString("observed_address",addr).apply();ConnectionLog.add(p,"Osservazione Android registrata");Toast.makeText(this,tr("Rilevamento Vgate registrato"),Toast.LENGTH_LONG).show();}catch(Exception e){ConnectionLog.add(p,"Osservazione non registrata: "+e.getClass().getSimpleName());Toast.makeText(this,tr("Registrazione non riuscita: ")+e.getMessage(),Toast.LENGTH_LONG).show();}refresh();}
    private void associateVgate(){
      if(!"ble".equals(p.getString("transport","ble"))){Toast.makeText(this,tr("Rilevamento avanzato disponibile solo per BLE"),Toast.LENGTH_LONG).show();return;}
      if(Build.VERSION.SDK_INT<31||cdm()==null){Toast.makeText(this,tr("Funzione disponibile da Android 12"),Toast.LENGTH_LONG).show();return;}
      String addr=p.getString("address","");if(addr.isEmpty()){choose();return;}if(!scanGranted()){requestPermissions(new String[]{Manifest.permission.BLUETOOTH_CONNECT,Manifest.permission.BLUETOOTH_SCAN},15);return;}
      if(associated(addr)){registerPresence(addr);return;}
      try{BluetoothLeDeviceFilter filter=new BluetoothLeDeviceFilter.Builder().setScanFilter(new ScanFilter.Builder().setDeviceAddress(addr).build()).build();AssociationRequest req=new AssociationRequest.Builder().addDeviceFilter(filter).setSingleDevice(true).build();cdm().associate(req,new CompanionDeviceManager.Callback(){@Override public void onDeviceFound(IntentSender sender){try{startIntentSenderForResult(sender,61,null,0,0,0);}catch(Exception e){Toast.makeText(MainActivity.this,tr("Associazione non disponibile"),Toast.LENGTH_LONG).show();}}@Override public void onFailure(CharSequence error){Toast.makeText(MainActivity.this,tr("Associazione: ")+error,Toast.LENGTH_LONG).show();}},h);}catch(Exception e){Toast.makeText(this,tr("Associazione non disponibile: ")+e.getMessage(),Toast.LENGTH_LONG).show();}
    }
    @Override protected void onActivityResult(int request,int result,Intent data){super.onActivityResult(request,result,data);if(request>=201&&request<=206){if(result==RESULT_OK)dataFileResult(request,data);return;}if(request==61&&result==RESULT_OK){String addr=p.getString("address","");if(associated(addr))registerPresence(addr);else Toast.makeText(this,tr("Associazione non confermata: riprova"),Toast.LENGTH_LONG).show();}}
    private void refreshAutoDiagnostic(){if(autoDiagnostic==null||page!=3)return;String addr=p.getString("address","");boolean exempt=getSystemService(PowerManager.class).isIgnoringBatteryOptimizations(getPackageName());boolean notifications=getSystemService(NotificationManager.class).areNotificationsEnabled();long hb=p.getLong("heartbeat",0);String report=tr("Batteria senza ottimizzazione")+": "+(exempt?tr("Sì"):tr("No / verifica Samsung"))+"\n"+tr("Tipo trasporto")+": "+p.getString("transport","ble")+"\n"+tr("Permessi trasporto")+": "+(transportGranted()?"OK":tr("Mancanti"))+"\n"+tr("Notifiche")+": "+(notifications?tr("Consentite"):tr("Disattivate"))+"\n"+tr("Auto")+": "+(p.getBoolean("auto",false)&&p.getBoolean("armed",false)?tr("Abilitato"):tr("Non armato"))+"\n"+tr("Servizio")+": "+(MonitorService.alive?tr("Attivo"):tr("Non attivo"))+"\n"+tr("Ultimo segnale servizio")+": "+ConnectionLog.date(hb)+"\n"+tr("Associazione Android")+": "+(!addr.isEmpty()&&associated(addr)?tr("Presente"):tr("Non configurata"))+"\n"+tr("Osservazione richiesta")+": "+(!addr.isEmpty()&&addr.equalsIgnoreCase(p.getString("observed_address",""))?tr("Registrata (da collaudare)"):tr("No"))+"\n"+tr("Ultima presenza Android")+": "+ConnectionLog.date(p.getLong("last_presence",0))+"\n"+tr("Ultima risposta iniziale ECU")+": "+ConnectionLog.date(p.getLong("last_connection",0))+"\n"+p.getString("last_connection_detail","")+"\n"+tr("Ultima connessione con interfaccia non visibile")+": "+ConnectionLog.date(p.getLong("last_background_connection",0))+"\n"+tr("Ultima lettura FAP confermata")+": "+ConnectionLog.date(p.getLong("last_dpf_ready",0))+" · "+p.getString("last_dpf_ready_detail","")+"\n"+tr("Ultima lettura FAP con app non visibile")+": "+ConnectionLog.date(p.getLong("last_dpf_ready_background",0))+"\n"+tr("Esito ultimo avviso connessione")+": "+p.getString("dpf_connection_audio_result","—")+"\n"+tr("Ultima interruzione ECU")+": "+ConnectionLog.date(p.getLong("last_disconnect",0));report+="\n\n"+tr("Ultimo controllo FAP dopo sensore")+" · "+p.getString("after_sensor_fap",tr("nessuno"))+"\n"+tr("Ultima anomalia FAP registrata")+" · "+p.getString("last_fap_gap",tr("nessuna"))+"\nOil Monitor · "+(!p.getBoolean("oil_read",false)?tr("disattivato"):p.getBoolean("oil_auto_blocked",false)?tr("sospeso")+" · "+p.getString("oil_auto_fault",tr("motivo sconosciuto"))+" · "+tr("riprova dopo")+" "+(OilProbe.Recovery.waitMs(p.getAll())/1000L)+" "+tr("s di FAP stabile"):p.getBoolean("regen_active",false)?tr("priorità rigenerazione"):p.getBoolean("oil_can_busy",false)?tr("acquisizione in corso"):tr("abilitato"))+"\n"+tr("Ultime risposte memorizzate, anche da sessioni precedenti");report+="\n\n"+tr("Sensori aggiuntivi")+" · "+(p.getBoolean("extra_sensors",false)?tr("attivi"):tr("disattivati"))+"\n"+tr("010C regime motore")+" · "+p.getString("rpm_trace",tr("nessun tentativo"))+"\n"+tr("0105 refrigerante")+" · "+p.getString("coolant_trace",tr("nessun tentativo"));report+="\n\n"+tr("Ultimo tentativo AdBlue")+": "+ConnectionLog.date(p.getLong("adblue_attempt_time",0))+"\n"+p.getString("adblue_trace",tr("Nessun tentativo registrato"));ExtraSensors.TankReading tank=new ExtraSensors.TankReading(p.getAll(),MonitorService.alive,System.currentTimeMillis());report+="\n"+tr("Valore memorizzato AdBlue")+": "+p.getString("adblue","—")+"\n"+tr("Data campione valido")+": "+ConnectionLog.date(p.getLong("adblue_time",0))+"\n"+tr("Visualizzazione AdBlue")+": "+tank.value()+" · "+tr(tank.note());if(p.getBoolean("oil_read",false))report+="\n\n"+tr("Ultimo tentativo Oil Monitor")+": "+ConnectionLog.date(p.getLong("oil_attempt_time",0))+"\n"+p.getString("oil_trace",tr("Nessun tentativo registrato"));autoDiagnostic.setText(report);connectionHistory.setText(p.getString("connection_log",tr("Nessun evento registrato")));}
    private LinearLayout pageContainer(){LinearLayout l=new LinearLayout(this);l.setOrientation(1);root.addView(l,new LinearLayout.LayoutParams(-1,-2));return l;}
    private final class NavItem extends LinearLayout {
        final ImageView icon; final TextView label; final FrameLayout iconWell; final String name;
        NavItem(String name,int res){
            super(MainActivity.this);this.name=name;setOrientation(VERTICAL);setGravity(Gravity.CENTER);setPadding(dp(2),dp(4),dp(2),dp(4));setMinimumHeight(dp(60));setClickable(true);setFocusable(true);setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
            GradientDrawable mask=rounded(0xffffffff);mask.setCornerRadius(dp(14));setBackground(new android.graphics.drawable.RippleDrawable(ColorStateList.valueOf(0x24ef454d),null,mask));
            iconWell=new FrameLayout(MainActivity.this);addView(iconWell,new LinearLayout.LayoutParams(dp(44),dp(30)));icon=new ImageView(MainActivity.this);icon.setImageResource(res);icon.setScaleType(ImageView.ScaleType.FIT_CENTER);icon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);iconWell.addView(icon,new FrameLayout.LayoutParams(dp(25),dp(25),Gravity.CENTER));iconWell.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            label=text(name,10,MUTED);label.setGravity(Gravity.CENTER);label.setMaxLines(2);label.setIncludeFontPadding(true);label.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(3);addView(label,lp);setContentDescription(name);
        }
        @Override public CharSequence getAccessibilityClassName(){return Button.class.getName();}
        void activate(boolean selected,boolean animate){
            setSelected(selected);int color=selected?ACCENT:MUTED;icon.setImageTintList(ColorStateList.valueOf(color));label.setTextColor(color);label.setTypeface(Typeface.create(selected?"sans-serif-medium":"sans-serif",Typeface.NORMAL));
            GradientDrawable pill=rounded(selected?(p.getBoolean("light",false)?0xfffce4e7:0xff392129):Color.TRANSPARENT);pill.setCornerRadius(dp(16));iconWell.setBackground(pill);setContentDescription(name);
            icon.animate().cancel();icon.setScaleX(1f);icon.setScaleY(1f);
            if(selected&&animate&&android.animation.ValueAnimator.areAnimatorsEnabled()){icon.setScaleX(.88f);icon.setScaleY(.88f);icon.animate().scaleX(1f).scaleY(1f).setDuration(150).start();}
        }
    }
    private void buildDiagnostics(){
        LinearLayout errors=card(errorPage);errors.addView(text("Diagnostica OBD",22,WHITE));errors.addView(text("Motore e altre ECU emissioni rispondenti · CAN 29 bit. Non è una scansione ABS, airbag o Body Computer.",13,MUTED));gap(errors,8);
        dtcStatus=text("Nessuna scansione eseguita",14,MUTED);errors.addView(dtcStatus);gap(errors,10);
        LinearLayout countRow=row(errors);dtcCounts=new TextView[3];String[] names={"Confermati","In attesa","Permanenti"};int[] colors={p.getBoolean("light",false)?0xffb71c2e:0xffef454d,0xffffa34d,WHITE};
        for(int i=0;i<3;i++){LinearLayout cell=new LinearLayout(this);cell.setOrientation(1);cell.setPadding(dp(4),dp(4),dp(4),dp(4));countRow.addView(cell,new LinearLayout.LayoutParams(0,-2,1));cell.addView(text(names[i],12,MUTED));dtcCounts[i]=text("—",22,colors[i]);dtcCounts[i].setTypeface(Typeface.DEFAULT,Typeface.BOLD);cell.addView(dtcCounts[i]);}
        gap(errors,8);LinearLayout actions=row(errors);dtcRead=btn("Leggi guasti");dtcRead.setBackground(rounded(ACCENT));dtcRead.setTextColor(AlfaTheme.index(p)==0?Color.WHITE:BG);dtcClear=btn("Cancella OBD");actions.addView(dtcRead,new LinearLayout.LayoutParams(0,-2,1));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);lp.setMargins(dp(8),0,0,0);actions.addView(dtcClear,lp);
        dtcRead.setOnClickListener(v->new AlertDialog.Builder(this).setTitle(tr("Leggi guasti OBD")).setMessage(tr("Esegui in sosta, con freno di stazionamento inserito e rigenerazione inattiva. Rimani su questa schermata: le richieste diagnostiche sono seriali con il monitoraggio FAP.")).setNegativeButton(tr("Annulla"),null).setPositiveButton(tr("Avvia scansione"),(d,w)->requestDiagnostic(false)).show());
        dtcClear.setOnClickListener(v->new AlertDialog.Builder(this).setTitle(tr("Cancellare i DTC OBD-II?")).setMessage(tr("Questa operazione invia il comando standard Mode 04 a tutte le centraline OBD-II delle emissioni che lo ricevono, non solo al motore e non a un singolo codice. Può eliminare Freeze Frame e azzerare i monitor antinquinamento. Non ripara il guasto; i DTC permanenti possono restare. Esegui solo dopo aver verificato/riparato il guasto, in sosta con freno di stazionamento, quadro acceso e motore spento. Verrà eseguita una nuova scansione, salvato il report e verificato l'esito. L'SGW può negare l'accesso.")).setNegativeButton(tr("Annulla"),null).setPositiveButton(tr("Conferma cancellazione"),(d,w)->requestDiagnostic(true)).show());
        gap(errors,5);errors.addView(text("Solo a vettura ferma, quadro acceso e motore spento. Mode 04 può interessare più ECU emissioni; prima viene salvata una nuova scansione. Non aggira SGW.",12,MUTED));
        dtcRows=new LinearLayout(this);dtcRows.setOrientation(1);errorPage.addView(dtcRows,new LinearLayout.LayoutParams(-1,-2));
        LinearLayout snapshot=card(errorPage);snapshot.addView(text("Freeze Frame",18,WHITE));dtcSnapshot=text("Dati non ancora acquisiti",13,MUTED);snapshot.addView(dtcSnapshot);
        LinearLayout report=card(errorPage);report.addView(text("Report e storico",18,WHITE));Button last=btn("Ultimo report · risposte grezze");report.addView(last);last.setOnClickListener(v->showDiagnosticReport(p.getString("dtc_result",tr("Nessun report disponibile"))));
        Button history=btn("Storico diagnosi · ultimi 20 report");report.addView(history);history.setOnClickListener(v->diagnosticHistory());
        Button share=btn("Condividi ultimo report");report.addView(share);share.setOnClickListener(v->showDiagnosticReport(p.getString("dtc_result",tr("Nessun report disponibile"))));
    }
    private void requestDiagnostic(boolean clear){
        long now=System.currentTimeMillis(),session=p.getLong("dtc_link_session",0);String profile=ExtraSensors.tankProfile(p.getAll());
        String blocked=DiagnosticGate.blocked(diagnosticsVisible,MonitorService.alive,session,p.getLong("dtc_link_time",0),now,p.getBoolean("dtc_fap_active",false),p.getBoolean("dtc_busy",false)||p.getLong("dtc_request",0)>0);
        if(blocked!=null){Toast.makeText(this,blocked,Toast.LENGTH_LONG).show();return;}
        p.edit().putString("dtc_kind",clear?"clear":"scan").putLong("dtc_request_session",session).putString("dtc_request_profile",profile).putLong("dtc_request_epoch",diagnosticsEpoch).putLong("dtc_request",now).putString("dtc_status","Richiesta inviata · attendi…").apply();refreshDiagnostics();
    }

    private void refreshDiagnostics(){
        if(dtcStatus==null)return;long now=System.currentTimeMillis();boolean connected=DiagnosticGate.linkReady(MonitorService.alive,p.getLong("dtc_link_session",0),p.getLong("dtc_link_time",0),now);boolean busy=p.getBoolean("dtc_busy",false)||p.getLong("dtc_request",0)>0;boolean idle=connected&&!p.getBoolean("dtc_fap_active",false);boolean current=ExtraSensors.tankProfile(p.getAll()).equals(p.getString("dtc_scan_profile",""));
        boolean active=p.getBoolean("dtc_fap_active",false);
        dtcRead.setEnabled(idle&&!busy);dtcClear.setEnabled(idle&&!busy);dtcClear.setAlpha(idle&&!busy?1f:.45f);
        long stamp=p.getLong("dtc_scan_time",0);boolean recent=current&&connected&&DiagnosticGate.scanRecent(p.getLong("dtc_link_session",0),p.getLong("dtc_scan_session",0),stamp,now);
        String clearState=busy?"attendi operazione in corso":!connected?"attendi risposta ECU":active?"attendi fine rigenerazione":"disponibile · nuova scansione e verifiche prima del comando";
        dtcStatus.setText(tr(busy?"Diagnostica in corso":connected?"ECU diagnostica disponibile":"In attesa di risposta ECU diagnostica")+"\n"+tr(p.getString("dtc_status","Nessuna scansione eseguita"))+(current&&stamp>0?"\n"+tr("Ultima scansione: ")+ConnectionLog.date(stamp)+" · "+tr(recent?"recente":"dati storici"):"")+"\n"+tr("Cancellazione: ")+tr(clearState));
        for(int i=0;i<3;i++)dtcCounts[i].setText(current?tr(p.getString("dtc_summary_"+i,"—")):"—");
        dtcSnapshot.setText(tr(current?p.getString("dtc_snapshot","Dati non acquisiti"):"Dati non acquisiti per questo profilo"));
        String rows=current?p.getString("dtc_rows",""):"";String key=current+"|"+rows;if(!key.equals(dtcRenderKey)){dtcRenderKey=key;dtcRows.removeAllViews();if(rows.isEmpty()){LinearLayout c=card(dtcRows);c.addView(text("Nessun risultato per il profilo attivo",14,MUTED));}else for(String entry:rows.split("\n\n")){LinearLayout c=card(dtcRows);int split=entry.indexOf('\n');String title=split>=0?entry.substring(0,split):entry;int color=split<0?MUTED:title.startsWith("Confermati")?(p.getBoolean("light",false)?0xffb71c2e:0xffef454d):title.startsWith("In attesa")?0xffffa34d:WHITE;c.addView(text(title,15,color));if(split>=0){c.addView(text(entry.substring(split+1),14,WHITE));c.setOnClickListener(v->new AlertDialog.Builder(this).setTitle(title).setMessage(entry.substring(split+1)+"\n\nLa descrizione è indicativa, non identifica necessariamente il componente da sostituire.").setPositiveButton(tr("Chiudi"),null).show());}}}
    }
    private void showDiagnosticReport(String report){new AlertDialog.Builder(this).setTitle(tr("Report diagnostico locale")).setMessage(report).setNegativeButton(tr("Chiudi"),null).setPositiveButton(tr("Condividi"),(d,w)->{Intent send=new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_SUBJECT,"Report DPF e FAP Monitor").putExtra(Intent.EXTRA_TEXT,report);startActivity(Intent.createChooser(send,tr("Condividi report")));}).show();}
    private void diagnosticHistory(){try{org.json.JSONArray history=new org.json.JSONArray(p.getString("dtc_history_v2","[]"));if(history.length()==0){Toast.makeText(this,tr("Nessuna diagnosi nello storico"),Toast.LENGTH_SHORT).show();return;}String[] labels=new String[history.length()],reports=new String[history.length()];for(int i=0;i<labels.length;i++){reports[i]=history.getString(i);String line=reports[i].split("\n",2)[0];labels[i]=line.length()>110?line.substring(0,110)+"…":line;}new AlertDialog.Builder(this).setTitle(tr("Storico diagnosi locale")).setItems(labels,(d,i)->showDiagnosticReport(reports[i])).setNegativeButton(tr("Chiudi"),null).show();}catch(Exception e){Toast.makeText(this,tr("Storico non disponibile"),Toast.LENGTH_SHORT).show();}}
    private void showPage(int index){int previous=page;page=Math.max(0,Math.min(4,index));if(previous==4&&page!=4)diagnosticsEpoch++;diagnosticsVisible=updateResumed&&page==4;LinearLayout[] pages={dashboard,motorPage,historyPage,settingsPage,errorPage};for(int i=0;i<5;i++){pages[i].setVisibility(i==page?View.VISIBLE:View.GONE);nav[i].activate(i==page,previous!=page);}if(appHeader!=null)appHeader.setVisibility(page==3?View.GONE:View.VISIBLE);if(page==3)openSettingsSection("");else scroll.post(()->scroll.scrollTo(0,0));}
    private void audioHelp(LinearLayout panel,String explanation,boolean divider){
        TextView hint=text(explanation,14,MUTED);
        hint.setPadding(0,0,0,dp(11));
        panel.addView(hint);
        if(divider){
            View line=new View(this);
            line.setBackgroundColor(p.getBoolean("light",false)?0xffe6dfe2:0xff2b343f);
            panel.addView(line,new LinearLayout.LayoutParams(-1,dp(1)));
        }
    }
    private Switch addToggle(LinearLayout l,String label,String key,boolean fallback){Switch sw=new Switch(this);sw.setText(tr(label));sw.setTextColor(WHITE);sw.setChecked(p.getBoolean(key,fallback));l.addView(sw);sw.setOnCheckedChangeListener((v,c)->p.edit().putBoolean(key,c).apply());return sw;}
    @Override protected void onSaveInstanceState(Bundle out){out.putInt("page",page);out.putString("settings_section",settingsSection);super.onSaveInstanceState(out);}
    @Override public void onBackPressed(){if(page==3&&!settingsSection.isEmpty())openSettingsSection("");else if(page!=0)showPage(0);else super.onBackPressed();}
    private void stopMonitoring(){p.edit().putBoolean("auto",false).putBoolean("armed",false).apply();stopService(new Intent(this,MonitorService.class));refresh();}
    private BluetoothLeScanner scanner; private ScanCallback scanCallback; private AlertDialog scanDialog;
    private boolean btGranted(){return Build.VERSION.SDK_INT<31||checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT)==PackageManager.PERMISSION_GRANTED;}
    private boolean scanGranted(){return btGranted()&&(Build.VERSION.SDK_INT>=31?checkSelfPermission(Manifest.permission.BLUETOOTH_SCAN)==PackageManager.PERMISSION_GRANTED:checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED);}
    private void stopScan(){if(scanner!=null&&scanCallback!=null)try{scanner.stopScan(scanCallback);}catch(Exception ignored){}scanner=null;scanCallback=null;}
    private boolean transportGranted(){String m=p.getString("transport","ble");return AdapterConfig.wifi(m)|| (AdapterConfig.classic(m)?btGranted():scanGranted());}
    private void chooseModel(){
        if(MonitorService.alive){Toast.makeText(this,tr("Arresta prima il monitoraggio"),Toast.LENGTH_SHORT).show();return;}
        String[] options={"Stelvio 2.2 Diesel","Giulia 2.2 Diesel"};
        new AlertDialog.Builder(this).setTitle(tr("Profilo automobile")).setSingleChoiceItems(options,p.getString("model","Stelvio").equals("Giulia")?1:0,(d,i)->{p.edit().putString("model",i==0?"Stelvio":"Giulia").putLong("profile_since",System.currentTimeMillis()).apply();AlfaLook.sync(this,p);d.dismiss();refresh();new AlertDialog.Builder(this).setMessage(tr("Le letture disponibili dipendono dalla centralina. Il registro manutenzione è separato per modello. Lo storico FAP resta condiviso.")).setPositiveButton("OK",null).setOnDismissListener(x->recreate()).show();}).setNegativeButton(tr("Annulla"),null).show();
    }
    private void choose(){if(MonitorService.alive){Toast.makeText(this,tr("Arresta prima il monitoraggio"),Toast.LENGTH_SHORT).show();return;}
        new AlertDialog.Builder(this).setTitle(tr("Tipo di lettore OBD")).setItems(AppLanguage.options(p,new String[]{"Bluetooth BLE (Vgate e UART compatibili)","Bluetooth classico (ELM327 SPP associato)","Wi-Fi TCP (IP e porta)"}),(d,i)->{if(i==0)chooseBle();else if(i==1)chooseClassic();else chooseWifi();}).setNegativeButton(tr("Annulla"),null).show();}
    private void selectAdapter(String mode,String addr,String label){if(MonitorService.alive)return;clearPresence();p.edit().putString("transport",mode).putString("address",addr).putString("adapter",label).putLong("profile_since",System.currentTimeMillis()).putBoolean("auto",true).apply();if(!auto.isChecked())auto.setChecked(true);else begin();refresh();}
    private void chooseClassic(){if(!btGranted()){requestPermissions(new String[]{Manifest.permission.BLUETOOTH_CONNECT},16);return;}BluetoothAdapter a=getSystemService(BluetoothManager.class).getAdapter();if(a==null||!a.isEnabled()){Toast.makeText(this,tr("Attiva Bluetooth"),Toast.LENGTH_LONG).show();return;}ArrayList<BluetoothDevice> ds=new ArrayList<>(a.getBondedDevices());String[] names=new String[ds.size()];for(int i=0;i<ds.size();i++)names[i]=String.valueOf(ds.get(i).getName())+" · "+ds.get(i).getAddress();new AlertDialog.Builder(this).setTitle(tr("Seleziona OBD associato")).setItems(names,(d,i)->selectAdapter("classic",ds.get(i).getAddress(),"SPP · "+names[i])).setNeutralButton(tr("Associa nelle impostazioni"),(d,w)->startActivity(new Intent(android.provider.Settings.ACTION_BLUETOOTH_SETTINGS))).setNegativeButton(tr("Annulla"),null).show();}
    private void chooseWifi(){LinearLayout form=new LinearLayout(this);form.setOrientation(1);form.setPadding(dp(20),dp(8),dp(20),dp(8));EditText ip=new EditText(this),port=new EditText(this);ip.setSingleLine(true);ip.setHint(tr("IP locale del lettore"));ip.setText("192.168.0.10");port.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);port.setHint(tr("Porta TCP"));port.setText("35000");form.addView(ip);form.addView(port);AlertDialog dialog=new AlertDialog.Builder(this).setTitle(tr("Wi-Fi OBD · sperimentale")).setMessage(tr("Collega prima Android alla rete Wi-Fi del lettore. Verifica IP e porta nel manuale; i valori proposti sono solo esempi.")).setView(form).setPositiveButton(tr("Salva"),null).setNegativeButton(tr("Annulla"),null).create();dialog.setOnShowListener(v->dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(w->{String host=ip.getText().toString().trim();try{int n=Integer.parseInt(port.getText().toString());if(!AdapterConfig.localIp(host)||n<1||n>65535)throw new IllegalArgumentException();dialog.dismiss();selectAdapter("wifi",host+":"+n,"Wi-Fi · "+host+":"+n);}catch(Exception e){Toast.makeText(this,tr("Inserisci IP privato e porta valida"),Toast.LENGTH_LONG).show();}}));dialog.show();}
    private void chooseBle(){if(MonitorService.alive){Toast.makeText(this,tr("Arresta prima il monitoraggio"),Toast.LENGTH_SHORT).show();return;}if(!scanGranted()){requestPermissions(Build.VERSION.SDK_INT>=31?new String[]{Manifest.permission.BLUETOOTH_CONNECT,Manifest.permission.BLUETOOTH_SCAN}:new String[]{Manifest.permission.ACCESS_FINE_LOCATION},10);return;}
        BluetoothAdapter ba=getSystemService(BluetoothManager.class).getAdapter();if(ba==null||!ba.isEnabled()){new AlertDialog.Builder(this).setMessage(tr("Attiva il Bluetooth e inserisci il Vgate nella presa OBD con quadro acceso.")).setPositiveButton(tr("Impostazioni"),(d,w)->startActivity(new Intent(android.provider.Settings.ACTION_BLUETOOTH_SETTINGS))).setNegativeButton(tr("Chiudi"),null).show();return;}
        stopScan();scanner=ba.getBluetoothLeScanner();if(scanner==null){Toast.makeText(this,tr("Scanner BLE non disponibile"),Toast.LENGTH_LONG).show();return;}
        ArrayList<BluetoothDevice> devices=new ArrayList<>();ArrayAdapter<String> rows=new ArrayAdapter<>(this,android.R.layout.simple_list_item_1);HashSet<String> seen=new HashSet<>();
        scanDialog=new AlertDialog.Builder(this).setTitle(tr("Ricerca adattatori BLE…")).setAdapter(rows,(d,i)->{BluetoothDevice dev=devices.get(i);selectAdapter("ble",dev.getAddress(),rows.getItem(i));}).setNegativeButton(tr("Annulla"),null).create();
        scanDialog.setOnDismissListener(d->stopScan());scanDialog.show();
        scanCallback=new ScanCallback(){@Override public void onScanResult(int type,ScanResult result){runOnUiThread(()->{if(scanCallback!=this||!scanDialog.isShowing())return;BluetoothDevice dev=result.getDevice();String name=result.getScanRecord()==null?null:result.getScanRecord().getDeviceName();if(name==null)name=dev.getName();if(seen.add(dev.getAddress())){devices.add(dev);rows.add((name==null?tr("BLE senza nome"):name)+" · "+dev.getAddress());}});}@Override public void onScanFailed(int code){runOnUiThread(()->{if(scanCallback==this){stopScan();scanDialog.setTitle(tr("Errore ricerca BLE: ")+code);}});}};
        try{scanner.startScan(null,new ScanSettings.Builder().setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY).build(),scanCallback);}catch(Exception e){stopScan();scanDialog.setTitle(tr("Ricerca non disponibile"));return;}
        final ScanCallback current=scanCallback;h.postDelayed(()->{if(scanCallback==current){stopScan();if(scanDialog.isShowing())scanDialog.setTitle(devices.isEmpty()?tr("Nessun BLE trovato: verifica quadro e permessi"):tr("Seleziona il tuo lettore BLE (es. IOS-Vlink)"));}},12000);
    }
    private void begin(){if(!transportGranted()){requestPermissions(Build.VERSION.SDK_INT>=31?new String[]{Manifest.permission.BLUETOOTH_CONNECT,Manifest.permission.BLUETOOTH_SCAN}:new String[]{Manifest.permission.ACCESS_FINE_LOCATION},11);return;}if(p.getString("address","").isEmpty()){choose();return;}if(Build.VERSION.SDK_INT>=33&&checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED){requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},12);return;}launch();}
    private void launch(){p.edit().putBoolean("armed",true).apply();try{startForegroundService(new Intent(this,MonitorService.class).putExtra("origin",pendingOrigin));pendingOrigin="Apertura app";}catch(Exception e){Toast.makeText(this,tr("Impossibile avviare: ")+e.getMessage(),Toast.LENGTH_LONG).show();}}
    @Override public void onRequestPermissionsResult(int code,String[] perms,int[] results){super.onRequestPermissionsResult(code,perms,results);if(results.length==0||results[0]!=PackageManager.PERMISSION_GRANTED){Toast.makeText(this,tr("Permesso necessario per monitoraggio e avvisi"),Toast.LENGTH_LONG).show();return;}if(code==10){if(scanGranted())chooseBle();else Toast.makeText(this,tr("Concedi entrambi i permessi Bluetooth"),Toast.LENGTH_LONG).show();}if(code==11&&transportGranted())begin();if(code==16&&btGranted())chooseClassic();if(code==12)launch();if(code==13)testAlert();if(code==14)testNativeVibration();if(code==15&&scanGranted())associateVgate();}
    private void testNativeVibration(){
        if(Build.VERSION.SDK_INT>=33&&checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED){requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},14);return;}
        NotificationManager nm=getSystemService(NotificationManager.class);AlertChannel.ensure(nm,p);nm.cancel(98);nm.notify(98,new Notification.Builder(this,AlertChannel.HAPTIC).setLocalOnly(AlertChannel.phoneOnly(p)).setSmallIcon(R.drawable.ic_dpf).setContentTitle(tr("TEST · Vibrazione nativa")).setContentText(tr("Prova vibrazione Android · nessun dato ECU")).setAutoCancel(true).build());audioStatus.setText(tr("Notifica vibrante richiesta. Verifica al tatto.")+outputs.channelDiagnostic());
    }
    private void testAlert(){
        if(Build.VERSION.SDK_INT>=33&&checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED){requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},13);return;}
        NotificationManager nm=getSystemService(NotificationManager.class);AlertChannel.ensure(nm,p);boolean direct=p.getBoolean("vibration_direct",false)||p.getBoolean("priority_vibration",true);nm.cancel(99);nm.notify(99,new Notification.Builder(this,AlertChannel.select(p.getBoolean("vibrate",true),direct)).setLocalOnly(AlertChannel.phoneOnly(p)).setSmallIcon(R.drawable.ic_dpf).setContentTitle("TEST · Stelvio DPF").setContentText(tr("Prova completa · nessun dato ECU")).setAutoCancel(true).build());
        outputs.play("Test Stelvio. Rigenerazione FAP iniziata.",p.getBoolean("sound",true),p.getBoolean("voice",true),p.getBoolean("vibrate",true)&&direct,audioStatus::setText);
    }
    private Switch motorAdblue;
    private final ProjectionGap phoneGap=new ProjectionGap();
    private void refresh(){boolean running=MonitorService.alive;boolean connected=running&&p.getBoolean("connected",false);long time=p.getLong("updated",0);long now=System.currentTimeMillis();java.util.Map<String,?> viewData=p.getAll();
        boolean held=ProjectionGap.engineGap(viewData,running,now);
        CarDashboard prev=phoneGap.previous(viewData,new CarDashboard(viewData,running,now),now);
        boolean fresh=CarReading.fresh(running,connected,time,now);int[] intervals=PollSchedule.values(p.getAll());boolean metricsFresh=PollSchedule.fresh(running,connected,p.getLong("metrics_updated",0),now,PollSchedule.freshLimit(2,intervals));boolean pressureFresh=PollSchedule.fresh(running,connected,p.getLong("pressure_updated",0),now,PollSchedule.freshLimit(3,intervals));boolean distanceFresh=PollSchedule.fresh(running,connected,p.getLong("km_time",0),now,PollSchedule.freshLimit(4,intervals));boolean clogFresh=CarReading.fresh(running,connected,p.getLong("clog_updated",0),now);status.setText(tr(running?p.getString("status","In attesa"):"Monitoraggio arrestato"));boolean ready=CarReading.ready(fresh&&clogFresh,p.getString("progress","—"),p.getString("clog","—"));status.setTextColor(ready?GREEN:MUTED);MotorReadings readings=new MotorReadings(viewData,running,held,now);
        refreshBattery(ready,held,readings);
        refreshAdblue(readings.tank);
        refreshOil(now,held,readings,viewData);readStatus.setText(tr(ready?"● Lettura FAP confermata":"○ Lettura FAP non ancora confermata"));readStatus.setTextColor(ready?GREEN:MUTED);adapter.setText(tr(p.getString("adapter","Nessun adattatore selezionato")));modelLabel.setText(tr("Profilo: "+p.getString("model","Stelvio")+" 2.2 Diesel"));start.setEnabled(!running);stop.setEnabled(running);if(page==3)refreshSettingsMenu();clog.setText(prev!=null?prev.clog:fresh&&clogFresh?p.getString("clog","—"):"—");gauge.set(clog.getText().toString());boolean active=fresh&&p.getBoolean("regen_active",false);boolean cycleVisible=(active&&ready)||(held&&prev!=null&&prev.state==CarDashboard.State.REGEN);
        activeGauge=cycleVisible;boolean focus=cycleVisible&&p.getBoolean("focus_regen",true);connectionCard.setVisibility(focus?View.GONE:View.VISIBLE);outlookCard.setVisibility(focus?View.GONE:View.VISIBLE);sessionSummary.setText(tr("Sessione ECU: "+(ready?p.getString("session_summary","—"):"—")));if(page==3)alertHistory.setText(previewLines(p.getString("alert_log","Nessun evento registrato"),3));if(page==2)sessionHistory.setText(previewLines(p.getString("session_history","Nessuna sessione osservata"),3));gauge.set(activeGauge?p.getString("progress","—"):clog.getText().toString());gauge.invalidate();long began=p.getLong("cycle_start",0);long sec=began>0?Math.max(0,(now-began)/1000):0;cycleTimer.setVisibility(cycleVisible&&began>0?View.VISIBLE:View.GONE);cycleTimer.setText(String.format(Locale.ITALIAN,"%02d:%02d",sec/60,sec%60));gauge.setVisibility(focus?View.GONE:View.VISIBLE);cycleProgress.setVisibility(focus?View.VISIBLE:View.GONE);regenBar.setVisibility(focus?View.VISIBLE:View.GONE);cycleProgress.setText(tr("Avanzamento ciclo: "+(cycleVisible?p.getString("progress","—"):"—")));try{regenBar.setProgress(Math.round(Float.parseFloat(p.getString("progress","").replace("%","").trim().replace(',','.'))));}catch(Exception ex){regenBar.setProgress(0);}if(lastHeroFocus==null||lastHeroFocus!=focus){lastHeroFocus=focus;GradientDrawable heroBg=rounded(focus?(p.getBoolean("light",false)?0xfffff1d8:0xff251d10):CARD);heroBg.setStroke(dp(1),focus?0xff85602b:p.getBoolean("light",false)?0xffe6dfe2:0xff29333e);heroCard.setBackground(heroBg);}cycleDetails.setVisibility(cycleVisible?View.VISIBLE:View.GONE);cycleDetails.setText(tr("Intasamento: ")+clog.getText()+" · "+tr("iniziale osservato: ")+p.getString("cycle_initial","—")+"\n"+tr("Max osservata: ")+p.getString("cycle_peak","—"));
        boolean showSamples=readings.showSensors(viewData);
        String previous=held?" · "+tr("Ultimi dati"):"";
        volts.setText(tr("Tensione lettore: ")+readings.volts+previous);
        rpm.setText(tr("Giri motore: ")+(readings.extraEnabled?readings.rpm+previous:tr("Disattivato")));
        coolant.setText(tr("Liquido refrigerante: ")+(readings.extraEnabled?readings.coolant+previous:tr("Disattivato")));
        for(TextView sensor:new TextView[]{volts,rpm,coolant})sensor.setVisibility(showSamples?View.VISIBLE:View.GONE);
        liveCard.setVisibility(active&&ready?View.VISIBLE:View.GONE);liveTemp.values=p.getString("temp_trace","");liveTemp.invalidate();state.setText(tr(prev!=null?"Ultimi dati":ready?(active?"Possibile rigenerazione in corso":"Ciclo non rilevato / in verifica"):"In attesa di dati ECU"));state.setTextColor(active&&ready?0xffffa34d:ready?GREEN:MUTED);if(auto.isChecked()!=p.getBoolean("auto",false)){auto.setOnCheckedChangeListener(null);auto.setChecked(p.getBoolean("auto",false));auto.setOnCheckedChangeListener((v,c)->{p.edit().putBoolean("auto",c).apply();if(c)begin();else stopMonitoring();});}progress.setText(prev!=null?prev.progress:fresh?p.getString("progress","—"):"—");temp.setText(prev!=null?prev.temp:fresh&&metricsFresh?p.getString("temp","—"):"—");km.setText(prev!=null?prev.distance:fresh&&distanceFresh?p.getString("km","—"):"—");pressure.setText(prev!=null?prev.pressure:fresh&&pressureFresh?p.getString("pressure","—"):"—");updated.setText(tr(prev!=null?"Ultimi dati · in attesa di aggiornamento":fresh?tr("Aggiornato ")+java.text.DateFormat.getTimeInstance().format(new Date(time))+" · "+String.format(AppLanguage.locale(p),tr("%d s fa"),Math.max(0,(System.currentTimeMillis()-time)/1000)):"Dati non disponibili o non recenti"));if(page==2)renderHistory();if(page==4)refreshDiagnostics();lastAudio.setText(tr("Ultimo avviso automatico: ")+p.getString("audio_result","—"));refreshAutoDiagnostic();refreshStats();extraPanel.setVisibility(View.VISIBLE);if(p.getBoolean("keep_screen",false))getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);else getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);int ok=p.getInt("quality_good",0),bad=p.getInt("quality_bad",0);quality.setText(tr(ready&&ok+bad>0?tr("Campioni progresso validi: ")+ok+" / "+(ok+bad):"Qualità comunicazione: —"));double current=Double.NaN;try{if(ready&&distanceFresh)current=Double.parseDouble(p.getString("km","").replace("km","").trim().replace(',','.'));}catch(Exception ignored){}double[] prediction=ProStats.estimate(p.getString(CycleStats.KEY,""),p.getLong("profile_since",0),current);estimate.setText(tr(!ready||active?"Stima non disponibile":prediction==null?"Servono almeno 5 cicli osservati":String.format(AppLanguage.locale(p),tr("Intervallo indicativo: %.0f–%.0f km"),prediction[0],prediction[1])));if(logo!=null)logo.setAlpha(running&&!fresh&&page==0?(float)(.86+.14*Math.sin(SystemClock.elapsedRealtime()/700.0)):1f);if(active&&page==0)state.setAlpha((float)(.88+.12*Math.sin(SystemClock.elapsedRealtime()/550.0)));else state.setAlpha(1f);}

    private void renderHistory(){String raw=p.getString(CycleStats.KEY,"");String key=historyFilter+"|"+raw;if(key.equals(historyRenderKey))return;historyRenderKey=key;List<CycleStats.Entry> all=CycleStats.parse(raw);int ended=0;for(CycleStats.Entry e:all)if(e.outcome.equals("end"))ended++;historyCount.setText(tr("Cicli osservati: ")+all.size());historySummary.setText(tr("Fini osservate: ")+ended+ " · "+tr("Possibili interruzioni: ")+(all.size()-ended));StringBuilder out=new StringBuilder();int shown=0;for(CycleStats.Entry e:all){boolean end=e.outcome.equals("end");if(historyFilter==1&&!end||historyFilter==2&&end)continue;if(shown++>=50){out.append("Altri record disponibili nel CSV.");break;}if(out.length()>0)out.append("\n\n");out.append(java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.SHORT,java.text.DateFormat.SHORT).format(new Date(e.end))).append(" · ").append(tr(end?"Fine osservata":"Possibile interruzione")).append("\n").append(e.seconds()/60).append(" min ").append(e.seconds()%60).append(" s");if(Double.isFinite(e.km))out.append(" · ").append(String.format(Locale.ITALIAN,"%.0f km ECU",e.km));if(Double.isFinite(e.peak))out.append(" · max ").append(String.format(Locale.ITALIAN,"%.0f °C",e.peak));if(e.partial)out.append(" · ").append(tr("Inizio non osservato"));}history.setText(out.length()==0?tr("Nessun ciclo per questo filtro. Lo storico originale è disponibile sotto."):out.toString());}
    private void configureHome(){
        boolean oil=p.getBoolean("oil_read",false);
        int[] order=HomeTiles.load(p.getAll(),oil);
        LinearLayout form=new LinearLayout(this);form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(dp(18),dp(8),dp(18),dp(6));
        TextView help=new TextView(this);
        help.setText(tr("Da sinistra a destra, riga per riga. Se scegli un dato già visibile, i due riquadri si scambiano.")+"\n"+
            tr(oil?"Configurazione con Oil Monitor":"Configurazione senza Oil Monitor"));
        form.addView(help);
        ArrayList<Integer> ids=new ArrayList<>();ArrayList<String> labels=new ArrayList<>();
        for(int i=0;i<HomeTiles.LABELS.length;i++)if(HomeTiles.allowed(i,oil)){
            ids.add(i);labels.add(tr(HomeTiles.LABELS[i]));
        }
        Button[] slots=new Button[6];
        Runnable redraw=()->{
            for(int i=0;i<6;i++)slots[i].setText((i+1)+"  ·  "+tr(HomeTiles.LABELS[order[i]]));
        };
        for(int i=0;i<6;i++){
            int slot=i;
            slots[i]=btn("");gap(form,5);form.addView(slots[i]);
            slots[i].setOnClickListener(v->new AlertDialog.Builder(this)
                .setTitle(tr("Riquadri Android Auto")+" · "+(slot+1))
                .setSingleChoiceItems(labels.toArray(new String[0]),ids.indexOf(order[slot]),(dialog,item)->{
                    HomeTiles.choose(order,slot,ids.get(item),oil);redraw.run();dialog.dismiss();
                }).setNegativeButton(tr("Annulla"),null).show());
        }
        redraw.run();
        Button reset=btn("Ripristina valori predefiniti");gap(form,10);form.addView(reset);
        reset.setOnClickListener(v->{System.arraycopy(HomeTiles.defaults(oil),0,order,0,6);redraw.run();});
        ScrollView scroll=new ScrollView(this);scroll.addView(form);
        new AlertDialog.Builder(this).setTitle(tr("Riquadri Android Auto")).setView(scroll)
            .setPositiveButton(tr("Salva"),(dialog,w)->p.edit().putString(HomeTiles.key(oil),HomeTiles.encode(order)).apply())
            .setNegativeButton(tr("Annulla"),null).show();
    }
    private void addServiceBook(LinearLayout panel){
        String model=p.getString("model","Stelvio");
        SharedPreferences book=getSharedPreferences(ServiceEntry.book(model),MODE_PRIVATE);
        gap(panel,18);
        panel.addView(text(tr("Registro interventi")+" · "+model,18,WHITE));
        Button add=btn("Aggiungi intervento");
        panel.addView(add);
        LinearLayout rows=new LinearLayout(this);
        rows.setOrientation(LinearLayout.VERTICAL);
        panel.addView(rows);
        add.setOnClickListener(v->editService(book,rows,null,null));
        renderServiceBook(book,rows);
    }
    private String jobNames(long mask){
        List<String> selected=new ArrayList<>();
        for(int i=0;i<ServiceEntry.JOBS.length;i++)if((mask&(1L<<i))!=0)selected.add(tr(ServiceEntry.JOBS[i]));
        return String.join(" · ",selected);
    }
    private String serviceDate(java.time.LocalDate date){
        return date.format(java.time.format.DateTimeFormatter.ofLocalizedDate(java.time.format.FormatStyle.MEDIUM).withLocale(AppLanguage.locale(p)));
    }
    private void renderServiceBook(SharedPreferences book,LinearLayout rows){
        rows.removeAllViews();
        Map<String,ServiceEntry> entries=new HashMap<>();
        for(Map.Entry<String,?> row:book.getAll().entrySet()){
            try{entries.put(row.getKey(),ServiceEntry.parse((String)row.getValue()));}
            catch(RuntimeException bad){rows.addView(text("Intervento non leggibile",13,MUTED));}
        }
        List<String> ids=new ArrayList<>(entries.keySet());
        ids.sort((a,b)->entries.get(b).date.compareTo(entries.get(a).date));
        for(String id:ids){
            ServiceEntry e=entries.get(id);
            String summary=serviceDate(e.date)+(e.km.isEmpty()?"":" · "+java.text.NumberFormat.getIntegerInstance(AppLanguage.locale(p)).format(Long.parseLong(e.km))+" km");
            for(String line:new String[]{jobNames(e.jobs),e.grade+" "+e.oil,e.notes})
                if(!line.trim().isEmpty())summary+="\n"+line.trim();
            gap(rows,8);
            Button row=btn("");row.setText(summary);row.setSingleLine(false);
            row.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
            row.setOnClickListener(v->editService(book,rows,id,e));rows.addView(row);
        }
    }
    private void editService(SharedPreferences book,LinearLayout rows,String id,ServiceEntry old){
        ScrollView scroll=new ScrollView(this);
        LinearLayout body=new LinearLayout(this);body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(20),dp(8),dp(20),dp(10));scroll.addView(body);
        java.time.LocalDate[] date={old==null?java.time.LocalDate.now():old.date};
        Button pick=btn("");pick.setText(serviceDate(date[0]));body.addView(pick);
        pick.setOnClickListener(v->{
            java.time.LocalDate d=date[0];
            DatePickerDialog cal=new DatePickerDialog(this,(view,y,m,day)->{
                date[0]=java.time.LocalDate.of(y,m+1,day);pick.setText(serviceDate(date[0]));
            },d.getYear(),d.getMonthValue()-1,d.getDayOfMonth());
            cal.getDatePicker().setMaxDate(System.currentTimeMillis());cal.show();
        });
        EditText km=new EditText(this);km.setHint(tr("Chilometraggio (km)"));
        km.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        km.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(8)});
        if(old!=null)km.setText(old.km);body.addView(km);
        long[] mask={old==null?0L:old.jobs};
        Button jobs=btn("Scegli interventi");body.addView(jobs);
        TextView list=new TextView(this);body.addView(list);
        Runnable update=()->{
            jobs.setText(tr("Scegli interventi")+" · "+Long.bitCount(mask[0]));
            list.setText(jobNames(mask[0]));list.setVisibility(mask[0]==0?View.GONE:View.VISIBLE);
        };update.run();
        jobs.setOnClickListener(v->{
            boolean[] selected=new boolean[ServiceEntry.JOBS.length];
            for(int i=0;i<selected.length;i++)selected[i]=(mask[0]&(1L<<i))!=0;
            new AlertDialog.Builder(this).setTitle(tr("Scegli interventi"))
                .setMultiChoiceItems(AppLanguage.options(p,ServiceEntry.JOBS),selected,(dialog,i,on)->selected[i]=on)
                .setNegativeButton(tr("Annulla"),null).setPositiveButton("OK",(dialog,w)->{
                    mask[0]=0;
                    for(int i=0;i<selected.length;i++)if(selected[i])mask[0]|=1L<<i;
                    update.run();
                }).show();
        });
        gap(body,10);
        TextView gradeTitle=new TextView(this);gradeTitle.setText(tr("Viscosità olio"));body.addView(gradeTitle);
        Spinner grade=new Spinner(this);
        ArrayAdapter<String> grades=new ArrayAdapter<>(this,android.R.layout.simple_spinner_item,ServiceEntry.GRADES);
        grades.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        grade.setAdapter(grades);grade.setMinimumHeight(dp(48));body.addView(grade);
        if(old!=null)grade.setSelection(Math.max(0,grades.getPosition(old.grade)));
        EditText oil=new EditText(this);oil.setHint(tr("Marca, prodotto e specifica olio"));
        EditText notes=new EditText(this);notes.setHint(tr("Note e altri lavori"));notes.setMinLines(2);
        if(old!=null){oil.setText(old.oil);notes.setText(old.notes);}
        body.addView(oil);body.addView(notes);
        AlertDialog.Builder builder=new AlertDialog.Builder(this).setTitle(tr(old==null?"Aggiungi intervento":"Modifica intervento"))
            .setView(scroll).setPositiveButton(tr("Salva"),null).setNegativeButton(tr("Annulla"),null);
        if(old!=null)builder.setNeutralButton(tr("Elimina"),null);
        AlertDialog editor=builder.create();editor.show();
        if(old!=null)editor.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v->
            new AlertDialog.Builder(this).setTitle(tr("Eliminare questo intervento?")).setNegativeButton(tr("Annulla"),null)
                .setPositiveButton(tr("Elimina"),(dialog,w)->{
                    book.edit().remove(id).apply();renderServiceBook(book,rows);editor.dismiss();
                }).show());
        editor.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
            String distance=km.getText().toString().trim();
            if(!distance.matches("[0-9]{0,8}")){km.setError(tr("Chilometraggio (km)"));return;}
            ServiceEntry e=new ServiceEntry(date[0],distance,mask[0],grade.getSelectedItemPosition()>0?grade.getSelectedItem().toString():"",
                oil.getText().toString(),notes.getText().toString());
            if(e.empty()){notes.setError(tr("Seleziona un lavoro o inserisci una nota"));return;}
            book.edit().putString(id==null?UUID.randomUUID().toString():id,e.pack()).apply();
            renderServiceBook(book,rows);editor.dismiss();
        });
    }
    private String maintenanceText(){long value=p.getLong("maintenance_due",0);if(value<=0)return "Nessuna data impostata";Calendar today=Calendar.getInstance();today.set(Calendar.HOUR_OF_DAY,0);today.set(Calendar.MINUTE,0);today.set(Calendar.SECOND,0);today.set(Calendar.MILLISECOND,0);return (value<today.getTimeInMillis()?"Data trascorsa · ":value==today.getTimeInMillis()?"Oggi · ":"Prossimo controllo · ")+java.text.DateFormat.getDateInstance().format(new Date(value));}
    private static String previewLines(String data,int count){String[] lines=data.split("\n");return String.join("\n",Arrays.copyOf(lines,Math.min(count,lines.length)));}
    private String oilDistanceLabel(String value){
        try{return String.format(Locale.ITALIAN,"%,d km",Long.parseLong(value.replace(" km","").trim()));}catch(NumberFormatException ignored){return value;}
    }
    private void addFluidTitle(LinearLayout tile,int iconId,String title,int tint){
        LinearLayout heading=row(tile);heading.setGravity(Gravity.CENTER_VERTICAL);
        ImageView icon=new ImageView(this);icon.setImageResource(iconId);icon.setColorFilter(tint);
        heading.addView(icon,new LinearLayout.LayoutParams(dp(22),dp(22)));
        TextView name=text(title,15,WHITE);name.setGravity(Gravity.CENTER_VERTICAL);
        name.setPadding(dp(6),0,0,0);name.setMaxLines(2);
        name.setAutoSizeTextTypeUniformWithConfiguration(10,15,1,android.util.TypedValue.COMPLEX_UNIT_SP);
        heading.addView(name,new LinearLayout.LayoutParams(0,dp(32),1));
    }
    private TextView fluidValue(LinearLayout tile,String initial){
        TextView value=text(initial,25,WHITE);value.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
        value.setGravity(Gravity.CENTER_VERTICAL);value.setMaxLines(1);
        value.setAutoSizeTextTypeUniformWithConfiguration(10,25,1,android.util.TypedValue.COMPLEX_UNIT_SP);
        tile.addView(value,new LinearLayout.LayoutParams(-1,dp(36)));
        return value;
    }
    private void setFluidLayout(boolean enabled){
        wideBlue.setVisibility(enabled?View.GONE:View.VISIBLE);
        pairedHome.setVisibility(enabled?View.VISIBLE:View.GONE);
    }
    private void refreshOil(long now,boolean held,MotorReadings readings,java.util.Map<String,?> all){
        boolean connected=readings.linked;
        if(oilPanel==null)return;
        boolean enabled=p.getBoolean("oil_read",false);
        setFluidLayout(enabled);
        oilPanel.setVisibility(enabled?View.VISIBLE:View.GONE);
        if(!enabled)return;
        boolean busy=p.getBoolean("dtc_busy",false)||p.getLong("dtc_request",0)>0;
        boolean active=p.getBoolean("regen_active",false);
        String value=readings.pressure;
        oilValue.setText(value);
        oilTemp.setText(OilProbe.display(all,connected,now,"oil_can_temp","°C"));
        oilLevel.setText(readings.level);
        oilDegrade.setText(OilProbe.display(all,connected,now,"oil_degrade","%"));
        oilSince.setText(oilDistanceLabel(OilProbe.display(all,connected,now,"oil_since","km")));
        oilNext.setText(oilDistanceLabel(OilProbe.display(all,connected,now,"oil_next","km")));
        oilMinMax.setText(tr("Min / max acquisizione")+": "+OilProbe.display(all,connected,now,"oil_min","bar")+" / "+OilProbe.display(all,connected,now,"oil_max","bar"));
        oilPressureChart.values=OilProbe.history(all,"oil_pressure_history");oilPressureChart.invalidate();
        oilTemperatureChart.values=OilProbe.history(all,"oil_temperature_history");oilTemperatureChart.invalidate();
        long stamp=p.getLong("oil_can_time",0);
        homeBar.setText(value);
        String hint=held?"Ultimi dati":!connected?"In attesa di dati ECU":active?"Priorità FAP":busy?"Diagnostica in corso":
            p.getBoolean("oil_auto_blocked",false)?"Automatico sospeso":
            p.getBoolean("oil_can_busy",false)?"Acquisizione CAN in corso":
            !"— bar".equals(value)?"Automatico":
            OilProbe.autoEnabled(all)?"In attesa di campione automatico":"Automatico disattivato";
        homeAge.setText(tr(hint)+(!"— bar".equals(value)&&stamp>0&&now>=stamp?" · "+((now-stamp)/1000)+" s":""));
        String age=stamp>0&&now>=stamp?" · "+String.format(AppLanguage.locale(p),tr("%d s fa"),(now-stamp)/1000):"";
        oilNote.setText(tr(!connected?"In attesa di dati ECU":active?"Lettura sospesa · priorità rigenerazione":busy?"Lettura sospesa durante diagnostica":p.getBoolean("oil_auto_blocked",false)?"CAN · "+tr(p.getString("oil_auto_fault","verifica il registro")):hint)+(!value.equals("— bar")?age:""));
    }
    private void refreshBattery(boolean ready,boolean held,MotorReadings readings){
        boolean enabled=p.getBoolean("battery_read",true);
        double pct=readings.charge;
        String voltsNow=readings.volts;
        int color=BatteryLevel.color(pct,p.getBoolean("light",false));
        String percentage=Double.isFinite(pct)?String.format(Locale.ITALIAN,"%.0f%%",pct):"— %";
        batterySoc.setText(percentage);batterySoc.setTextColor(color);batteryTitle.setTextColor(color);batteryCar.setColorFilter(color);batteryGlyph.setLevel(pct,color);batteryDetailGlyph.setLevel(pct,color);batteryVoltage.setText(voltsNow.equals("—")?"— V":voltsNow);batteryDetailSoc.setText(percentage);batteryDetailSoc.setTextColor(color);batteryDetailVoltage.setText(tr("Tensione lettore OBD: ")+voltsNow);batteryConnection.setText(tr(held?"Ultimi dati":ready?"Connessa":"In attesa"));batteryConnection.setTextColor(ready?GREEN:0xffffa34d);ecuIcon.setColorFilter(ready?GREEN:0xffffa34d);ecuSubtitle.setText(ready?tr("Lettura FAP attiva"):p.getString("adapter","Monitoraggio FAP"));
        batteryDetailNote.setText(tr(!enabled?"Lettura batteria disattivata":held?tr("Ultimi dati"):!ready?"In attesa di dati FAP validi":!p.getBoolean("battery_soc",true)?"Lettura IBS disattivata":BatteryLevel.description(pct)));
    }
    private void refreshAdblue(ExtraSensors.TankReading tank){
        String label=tr("Lettura AdBlue sperimentale");
        if(tank.enabled)label=(tank.valid()&&!tank.recent?tr("AdBlue · ultimo dato"):label)+" · "+tank.value();
        if(!label.contentEquals(motorAdblue.getText()))motorAdblue.setText(label);
        int color=tank.valid()?0xff54a9ff:MUTED;
        smallBlueValue.setText(tank.value());smallBlueValue.setTextColor(color);
        smallBlueBar.setProgress(tank.valid()?(int)Math.round(tank.level):0);
        smallBlueBar.setVisibility(tank.valid()?View.VISIBLE:View.INVISIBLE);
        smallBlueNote.setText(tr(tank.note())+(tank.valid()?"\n"+ConnectionLog.date(tank.time):""));
        smallBlueNote.setTextColor(tank.valid()&&!tank.recent?0xffffb044:tank.recent?GREEN:MUTED);
        adblueValue.setText(tank.value());adblueValue.setTextColor(color);adblueBar.setProgress(tank.valid()?(int)Math.round(tank.level):0);adblueBar.setProgressTintList(ColorStateList.valueOf(color));adblueBar.setVisibility(tank.valid()?View.VISIBLE:View.INVISIBLE);adblueNote.setText(tr(tank.note())+(tank.valid()?" · "+ConnectionLog.date(tank.time):""));adblueNote.setTextColor(tank.valid()&&!tank.recent?0xffffb044:tank.recent?GREEN:MUTED);
    }
    private final class LiveTempChart extends View {
        String values="";final Paint paint=new Paint(3);final String unit;final int decimals;final boolean compact;
        LiveTempChart(){this("°C",0,false);}
        LiveTempChart(String unit,int decimals){this(unit,decimals,true);}
        LiveTempChart(String unit,int decimals,boolean compact){super(MainActivity.this);this.unit=unit;this.decimals=decimals;this.compact=compact;}
        @Override protected void onDraw(Canvas c){
            super.onDraw(c);
            ArrayList<Double> pts=new ArrayList<>();
            for(String v:values.split(","))try{double x=Double.parseDouble(v);if(Double.isFinite(x))pts.add(x);}catch(NumberFormatException ignored){}
            paint.setStyle(Paint.Style.FILL);paint.setColor(MUTED);paint.setTextSize(dp(11));
            if(pts.isEmpty()||(!compact&&pts.size()<2)){c.drawText(tr("In attesa di campioni"),dp(8),dp(26),paint);return;}
            double min=Collections.min(pts),max=Collections.max(pts),range=max-min;
            float left=dp(10),right=getWidth()-dp(10),top=dp(9),bottom=getHeight()-dp(23);
            if(right<=left||bottom<=top)return;
            if(compact){
                paint.setColor(p.getBoolean("light",false)?0xffe6dfe2:0xff29333e);paint.setStrokeWidth(dp(1));
                for(int j=0;j<3;j++){float y=top+(bottom-top)*j/2f;c.drawLine(left,y,right,y,paint);}
            }
            paint.setColor(ACCENT);paint.setStrokeWidth(dp(2));paint.setStrokeCap(Paint.Cap.ROUND);
            float lastX=left,lastY=(top+bottom)/2f;
            for(int i=0;i<pts.size();i++){
                float x=pts.size()==1?(left+right)/2f:left+(right-left)*i/(pts.size()-1);
                float y=range<1e-9?(top+bottom)/2f:bottom-(bottom-top)*(float)((pts.get(i)-min)/range);
                if(i>0)c.drawLine(lastX,lastY,x,y,paint);
                lastX=x;lastY=y;
            }
            if(compact)c.drawCircle(lastX,lastY,dp(3),paint);
            paint.setColor(MUTED);paint.setTextSize(dp(11));
            String caption=pts.size()==1?String.format(Locale.ITALIAN,tr("1 campione")+" · %."+decimals+"f %s",min,unit):String.format(Locale.ITALIAN,"Min %."+decimals+"f · Max %."+decimals+"f %s",min,max,unit);
            c.drawText(caption,left,getHeight()-dp(5),paint);
        }
    }
    private void buildStats(){
        LinearLayout intro=card(statsPage);intro.addView(text("Statistiche FAP",24,WHITE));periodStats=text("",13,MUTED);intro.addView(periodStats);streak=text("",14,ACCENT);intro.addView(streak);intro.addView(text("Cicli osservati dalla versione 1.0 · ultimi 200. I valori sono stime dai PID e non attestano una rigenerazione riuscita.",12,MUTED));
        LinearLayout r=row(statsPage);statCount=tile(r,"Cicli osservati");statEnd=tile(r,"Cicli terminati (osservati)");gap(statsPage,8);r=row(statsPage);statLost=tile(r,"Possibili interruzioni");statDuration=tile(r,"Durata media osservata");gap(statsPage,8);r=row(statsPage);statPeak=tile(r,"Temperatura max registrata");statDistance=tile(r,"Distanza ECU media al rilevamento");gap(statsPage,8);r=row(statsPage);residualStat=tile(r,"Intasamento finale medio");reductionStat=tile(r,"Riduzione media osservata");gap(statsPage,12);
        LinearLayout plot=card(statsPage);plot.addView(text("Distanza ECU al rilevamento",17,WHITE));plot.addView(text("Ultimi 10 campioni validi · km",12,MUTED));cycleChart=new CycleChart();plot.addView(cycleChart,new LinearLayout.LayoutParams(-1,dp(185)));plot.addView(text("La distanza è quella letta dalla centralina poco prima del rilevamento del ciclo; non è una misura certa tra due rigenerazioni completate.",12,MUTED));
    }
    private void refreshStats(){String raw=p.getString(CycleStats.KEY,"");if(raw.equals(statsCache))return;statsCache=raw;streak.setText(tr("Possibili interruzioni consecutive: ")+ProStats.streak(raw));List<CycleStats.Entry> es=CycleStats.parse(raw);int month=0,year=0;Calendar current=Calendar.getInstance();for(CycleStats.Entry entry:es){Calendar date=Calendar.getInstance();date.setTimeInMillis(entry.end);if(date.get(Calendar.YEAR)==current.get(Calendar.YEAR)){year++;if(date.get(Calendar.MONTH)==current.get(Calendar.MONTH))month++;}}periodStats.setText(tr("Questo mese: ")+month+" · "+tr("Quest’anno: ")+year+" "+tr("(ultimi 200 record)"));int ended=0,distN=0,durN=0;long sum=0;double peak=Double.NaN,dist=0;List<Double> chart=new ArrayList<>();for(CycleStats.Entry e:es){if(e.outcome.equals("end")){ended++;if(!e.partial){sum+=e.seconds();durN++;}}if(Double.isFinite(e.peak))peak=Double.isFinite(peak)?Math.max(peak,e.peak):e.peak;if(Double.isFinite(e.km)&&e.km>=0&&!e.partial){dist+=e.km;distN++;if(chart.size()<10)chart.add(e.km);}}statCount.setText(""+es.size());statEnd.setText(""+ended);statLost.setText(""+(es.size()-ended));statDuration.setText(durN==0?"—":String.format(Locale.ITALIAN,"%.1f min",sum/(60.0*durN)));statPeak.setText(Double.isFinite(peak)?String.format(Locale.ITALIAN,"%.0f °C",peak):"—");statDistance.setText(distN==0?"—":String.format(Locale.ITALIAN,"%.0f km",dist/distN));double[] reduction=ProStats.reduction(raw);residualStat.setText(reduction==null?"—":String.format(Locale.ITALIAN,"%.1f %%",reduction[0]));reductionStat.setText(reduction==null?"—":String.format(Locale.ITALIAN,"%.1f p.p.",reduction[1]));Collections.reverse(chart);cycleChart.values=chart;cycleChart.invalidate();}
    private final class CycleChart extends View {List<Double> values=new ArrayList<>();Paint paint=new Paint(3);CycleChart(){super(MainActivity.this);}protected void onDraw(Canvas c){super.onDraw(c);paint.setTextSize(dp(11));paint.setTypeface(Typeface.DEFAULT);paint.setTextAlign(Paint.Align.CENTER);float left=dp(8),right=getWidth()-dp(8),top=dp(20),bottom=getHeight()-dp(28);if(values.isEmpty()){paint.setColor(MUTED);c.drawText(tr("Nessun dato ancora"),getWidth()/2f,getHeight()/2f,paint);return;}double max=Math.max(1,Collections.max(values));paint.setColor(MUTED);paint.setAlpha(60);for(int i=0;i<4;i++){float y=top+(bottom-top)*i/3;c.drawLine(left,y,right,y,paint);}paint.setAlpha(255);float slot=(right-left)/values.size();for(int i=0;i<values.size();i++){double val=values.get(i);float x=left+slot*(i+.5f),y=bottom-(float)(val/max)*(bottom-top);paint.setColor(ACCENT);c.drawRoundRect(x-slot*.29f,y,x+slot*.29f,bottom,dp(4),dp(4),paint);paint.setColor(WHITE);c.drawText(String.format(Locale.ITALIAN,"%.0f",val),x,Math.max(dp(11),y-dp(4)),paint);paint.setColor(MUTED);c.drawText(""+(i+1),x,bottom+dp(16),paint);}}}
    private static final String[] BACKUP_BOOL={AlertChannel.PHONE_ONLY,"phone_speaker","voice","sound","vibrate","vibration_direct","priority_audio","priority_vibration","dpf_connection_sound","connection_notice","connection_voice","loss_alert","high_clog_alert","extra_sensors","light","alert_start","alert_end","alert_interrupted","prediction_alert","failure_notice","focus_regen","analog_gauge","keep_screen","battery_read","battery_soc","adblue_read"};
    private void createFile(int code,String mime,String name){startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType(mime).putExtra(Intent.EXTRA_TITLE,name),code);}
    private void historyFile(int code,android.net.Uri uri)throws Exception{
        if(code==205){java.util.Map<String,?> snapshot=p.getAll();org.json.JSONObject json=new org.json.JSONObject();json.put("kind","stelvio_history");json.put("schema",1);json.put("records",snapshot.containsKey(CycleStats.KEY)?snapshot.get(CycleStats.KEY):"");json.put("legacy",snapshot.containsKey("history")?snapshot.get("history"):"");try(java.io.OutputStream out=getContentResolver().openOutputStream(uri,"wt")){if(out==null)throw new java.io.IOException("File non disponibile");out.write(json.toString(2).getBytes(java.nio.charset.StandardCharsets.UTF_8));}Toast.makeText(this,tr("Backup storico esportato"),Toast.LENGTH_SHORT).show();return;}
        if(MonitorService.alive||p.getBoolean("armed",false))throw new java.io.IOException("Arresta il monitoraggio automatico prima di ripristinare");
        java.io.ByteArrayOutputStream buf=new java.io.ByteArrayOutputStream();try(java.io.InputStream in=getContentResolver().openInputStream(uri)){if(in==null)throw new java.io.IOException("File non disponibile");byte[] b=new byte[4096];int n;while((n=in.read(b))!=-1){if(buf.size()+n>262144)throw new java.io.IOException("Backup troppo grande");buf.write(b,0,n);}}
        org.json.JSONObject j=new org.json.JSONObject(buf.toString("UTF-8"));if(!"stelvio_history".equals(j.optString("kind"))||j.optInt("schema")!=1||!(j.opt("records") instanceof String)||!(j.opt("legacy") instanceof String))throw new java.io.IOException("Formato storico non riconosciuto");
        String raw=j.getString("records"),old=j.getString("legacy");List<CycleStats.Entry> entries=CycleStats.parse(raw);long rows=Arrays.stream(raw.split("\n")).filter(x->!x.trim().isEmpty()).count();if(entries.size()!=rows||entries.size()>200||old.split("\n").length>50)throw new java.io.IOException("Record non validi o troppi elementi");StringBuilder clean=new StringBuilder();for(CycleStats.Entry e:entries)clean.append(e.encode()).append('\n');
        if(MonitorService.alive||p.getBoolean("armed",false))throw new java.io.IOException("Monitoraggio attivo");p.edit().putString(CycleStats.KEY,clean.toString()).putString("history",old).putLong("profile_since",System.currentTimeMillis()).apply();statsCache=null;refresh();Toast.makeText(this,tr("Storico ripristinato"),Toast.LENGTH_SHORT).show();
    }
    private void dataFileResult(int code,Intent data){if(data==null||data.getData()==null)return;try{if(code==205||code==206){historyFile(code,data.getData());return;}if(code==204){writeReport(data.getData());Toast.makeText(this,tr("PDF esportato"),Toast.LENGTH_SHORT).show();}else if(code==201||code==202){String body;if(code==201)body=CycleStats.csv(p.getString(CycleStats.KEY,""));else{org.json.JSONObject json=new org.json.JSONObject();json.put("schema",1);for(String key:BACKUP_BOOL)json.put(key,p.getBoolean(key,!(key.equals("light")||key.equals("vibration_direct")||key.equals("connection_notice")||key.equals("high_clog_alert")||key.equals("extra_sensors")||key.equals("prediction_alert")||key.equals("failure_notice")||key.equals("analog_gauge")||key.equals("keep_screen"))));json.put("priority_level",p.getInt("priority_level",70));int[] intervals=PollSchedule.values(p.getAll());for(int i=0;i<intervals.length;i++)json.put(PollSchedule.KEYS[i],intervals[i]);json.put(PollSchedule.MANUAL,true);body=json.toString(2);}try(java.io.OutputStream out=getContentResolver().openOutputStream(data.getData(),"wt")){if(out==null)throw new java.io.IOException("File non disponibile");out.write(body.getBytes(java.nio.charset.StandardCharsets.UTF_8));}Toast.makeText(this,tr("File esportato"),Toast.LENGTH_SHORT).show();}else if(code==203){java.io.ByteArrayOutputStream buf=new java.io.ByteArrayOutputStream();try(java.io.InputStream in=getContentResolver().openInputStream(data.getData())){if(in==null)throw new java.io.IOException("File non disponibile");byte[] b=new byte[4096];int n;while((n=in.read(b))!=-1){if(buf.size()+n>65536)throw new java.io.IOException("Backup troppo grande");buf.write(b,0,n);}}org.json.JSONObject json=new org.json.JSONObject(buf.toString("UTF-8"));if(json.optInt("schema")!=1)throw new java.io.IOException("Formato non riconosciuto");SharedPreferences.Editor ed=p.edit();for(String key:BACKUP_BOOL){Object value=json.opt(key);if(value instanceof Boolean)ed.putBoolean(key,(Boolean)value);}if(json.has("priority_level"))ed.putInt("priority_level",Math.max(20,Math.min(80,json.getInt("priority_level"))));if(json.has(PollSchedule.KEYS[0]))ed.putBoolean(PollSchedule.MANUAL,json.optBoolean(PollSchedule.MANUAL,false));for(int i=0;i<PollSchedule.KEYS.length;i++){String key=PollSchedule.KEYS[i];Object value=json.opt(key);if(value instanceof Number)ed.putInt(key,PollSchedule.clamp(i,((Number)value).intValue()));}ed.apply();Toast.makeText(this,tr("Preferenze ripristinate"),Toast.LENGTH_SHORT).show();recreate();}}catch(Exception e){Toast.makeText(this,tr("Operazione non riuscita: ")+e.getMessage(),Toast.LENGTH_LONG).show();}}

    private void demoDialog(){LinearLayout content=new LinearLayout(this);content.setOrientation(1);content.setPadding(dp(20),dp(10),dp(20),dp(10));content.addView(text("DEMO · VALORI INVENTATI",15,ACCENT));content.addView(text("Rigenerazione in corso · 62%",23,WHITE));content.addView(text("Temperatura 628 °C · tempo 08:42",16,MUTED));content.setBackgroundColor(BG);new AlertDialog.Builder(this).setTitle(tr("Anteprima monitor")).setView(content).setPositiveButton(tr("Chiudi"),null).show();}
    private void garageDialog(){if(MonitorService.alive){Toast.makeText(this,tr("Arresta prima il monitoraggio"),Toast.LENGTH_SHORT).show();return;}new AlertDialog.Builder(this).setTitle(tr("Garage locale")).setItems(new String[]{tr("Salva configurazione in posto ")+"1",tr("Salva configurazione in posto ")+"2",tr("Carica posto ")+"1",tr("Carica posto ")+"2"},(d,i)->{String k="garage_"+(i%2+1);try{if(i<2){if(p.getString("address","").isEmpty())throw new IllegalStateException("Seleziona prima un adattatore");org.json.JSONObject j=new org.json.JSONObject();for(String key:new String[]{"model","address","adapter","transport"})j.put(key,p.getString(key,key.equals("transport")?"ble":key.equals("model")?"Stelvio":""));p.edit().putString(k,j.toString()).apply();Toast.makeText(this,tr("Profilo salvato"),Toast.LENGTH_SHORT).show();}else{org.json.JSONObject j=new org.json.JSONObject(p.getString(k,""));clearPresence();SharedPreferences.Editor ed=p.edit().putBoolean("auto",false).putBoolean("armed",false).putLong("profile_since",System.currentTimeMillis());for(String key:new String[]{"model","address","adapter","transport"})ed.putString(key,j.getString(key));ed.apply();refresh();Toast.makeText(this,tr("Profilo caricato: avvia monitoraggio e riassocia se necessario"),Toast.LENGTH_LONG).show();}}catch(Exception e){Toast.makeText(this,tr("Profilo non disponibile: ")+tr(e.getMessage()),Toast.LENGTH_LONG).show();}}).setNegativeButton(tr("Chiudi"),null).show();}
    private void writeReport(android.net.Uri uri)throws Exception{android.graphics.pdf.PdfDocument doc=new android.graphics.pdf.PdfDocument();try{java.util.List<CycleStats.Entry> list=CycleStats.parse(p.getString(CycleStats.KEY,""));int pages=Math.max(1,(list.size()+19)/20);Paint ink=new Paint(Paint.ANTI_ALIAS_FLAG);for(int i=0;i<pages;i++){android.graphics.pdf.PdfDocument.Page pg=doc.startPage(new android.graphics.pdf.PdfDocument.PageInfo.Builder(595,842,i+1).create());Canvas c=pg.getCanvas();ink.setColor(0xffb71c2e);ink.setTypeface(Typeface.DEFAULT_BOLD);ink.setTextSize(21);c.drawText("STELVIO / GIULIA · DPF e FAP Monitor",35,44,ink);ink.setColor(Color.BLACK);ink.setTypeface(Typeface.DEFAULT);ink.setTextSize(11);c.drawText("App creata da Stefano Bruno · Report locale · Pagina "+(i+1)+" / "+pages,35,65,ink);c.drawText("Cicli osservati, non certificati. Lo storico può includere più automobili.",35,84,ink);c.drawText("Data e ora · esito osservato · durata · temperatura max campionata",35,107,ink);int y=134;for(int n=i*20;n<Math.min(list.size(),i*20+20);n++){CycleStats.Entry e=list.get(n);String date=java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.SHORT,java.text.DateFormat.SHORT).format(new Date(e.end));String result=e.outcome.equals("end")?"Fine osservata":"Possibile interruzione";String peak=Double.isFinite(e.peak)?String.format(Locale.ITALIAN,"%.0f °C",e.peak):"—";c.drawText(date+"  |  "+result+"  |  "+e.seconds()/60+" min  |  "+peak,35,y,ink);if(e.partial)c.drawText("Inizio non osservato",45,y+12,ink);y+=32;}if(list.isEmpty())c.drawText("Nessun ciclo osservato.",35,140,ink);doc.finishPage(pg);}try(java.io.OutputStream out=getContentResolver().openOutputStream(uri,"wt")){if(out==null)throw new java.io.IOException("File non disponibile");doc.writeTo(out);}}finally{doc.close();}}
    @Override protected void onStart(){super.onStart();visible=true;if(carType!=null)carType.observeForever(carObserver);}
    @Override protected void onStop(){if(carType!=null)carType.removeObserver(carObserver);visible=false;super.onStop();}
    @Override protected void onDestroy(){if(outputs!=null)outputs.close();super.onDestroy();}
    private ImageButton parkingPin;
    private void refreshParkingPin(){
        parkingPin.setVisibility(p.getBoolean("park_auto",false)?View.VISIBLE:View.GONE);
    }
    @Override protected void onResume(){super.onResume();refreshParkingPin();if(notificationAccess!=null)notificationAccess.setVisibility(getSystemService(NotificationManager.class).areNotificationsEnabled()?View.GONE:View.VISIBLE);showAnalyticsNotice();UsageAnalytics.opened(this);updateResumed=true;diagnosticsVisible=page==4;h.removeCallbacks(updateCheck);h.postDelayed(updateCheck,6000);h.removeCallbacks(tick);h.post(tick);h.removeCallbacks(donationCheck);h.postDelayed(donationCheck,3000);}
    @Override protected void onPause(){if(inviting())communityDialog.dismiss();diagnosticsVisible=false;diagnosticsEpoch++;updateResumed=false;h.removeCallbacks(updateCheck);cancelUpdate();h.removeCallbacks(tick);h.removeCallbacks(donationCheck);if(donationDialog!=null&&donationDialog.isShowing())donationDialog.dismiss();if(scanDialog!=null&&scanDialog.isShowing())scanDialog.dismiss();stopScan();super.onPause();}
}
