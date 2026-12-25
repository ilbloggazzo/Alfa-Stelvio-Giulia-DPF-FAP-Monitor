package it.stelvio.dpf;
import android.app.*;
import android.content.*;
import android.os.*;
import android.graphics.*;
import android.widget.*;
import android.net.Uri;
import android.provider.Settings;
import android.Manifest;
import android.view.View;

public final class ParkingActivity extends Activity {
    SharedPreferences p,store;
    LinearLayout root;
    String tr(String s){return AppLanguage.tr(p,s);}
    int accent;
    boolean pending;
    int dp(int n){return Math.round(getResources().getDisplayMetrics().density*n);}
    TextView line(String s,int size,int color){
        TextView t=new TextView(this);t.setText(tr(s));t.setTextSize(size);t.setTextColor(color);t.setPadding(0,dp(8),0,dp(8));root.addView(t);return t;
    }
    void button(String s,Runnable action){
        Button b=new Button(this);b.setText(tr(s));b.setAllCaps(false);b.setTextColor(Color.WHITE);
        b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xff263544));b.setOnClickListener(v->action.run());root.addView(b);
    }
    void toggle(String title,String key,boolean def){
        Switch sw=new Switch(this);sw.setText(tr(title));sw.setTextColor(Color.WHITE);sw.setTextSize(16);sw.setMinHeight(dp(54));
        sw.setChecked(p.getBoolean(key,def));root.addView(sw);
        sw.setOnCheckedChangeListener((b,on)->{
            if(key.equals("park_auto")&&on&&!ParkingTracker.allowed(this)){
                b.setChecked(false);explain();return;
            }
            p.edit().putBoolean(key,on).apply();
            if(on&&key.equals("park_notify")&&Build.VERSION.SDK_INT>=33)requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},52);
            if(key.equals("park_auto"))render();
        });
    }
    void explain(){
        new AlertDialog.Builder(this).setTitle(tr("Posizione del parcheggio"))
          .setMessage(tr("Durante una sessione OBD usiamo il GPS anche a schermo spento. Serve la posizione precisa con accesso sempre consentito per gli avvii automatici. Resta sul telefono solo l’ultimo parcheggio per modello. Puoi disattivare la funzione e cancellare il punto."))
          .setNegativeButton(tr("Annulla"),null).setPositiveButton(tr("Continua"),(d,w)->{
              if(!ParkingTracker.fine(this))requestPermissions(new String[]{Manifest.permission.ACCESS_COARSE_LOCATION,Manifest.permission.ACCESS_FINE_LOCATION},50);
              else background();
          }).show();
    }
    void background(){
        if(ParkingTracker.allowed(this)){enable();return;}
        if(Build.VERSION.SDK_INT==29){requestPermissions(new String[]{Manifest.permission.ACCESS_BACKGROUND_LOCATION},51);return;}
        pending=true;
        Toast.makeText(this,tr("Autorizzazioni → Posizione → Consenti sempre"),Toast.LENGTH_LONG).show();
        startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+getPackageName())));
    }
    void enable(){p.edit().putBoolean("park_auto",true).apply();render();}
    @Override public void onRequestPermissionsResult(int code,String[] perms,int[] results){
        super.onRequestPermissionsResult(code,perms,results);
        if(code==50&&ParkingTracker.fine(this))background();
        else if(code==51&&ParkingTracker.allowed(this))enable();
    }
    static Intent map(String coords,boolean walk){
        return new Intent(Intent.ACTION_VIEW,Uri.parse("https://www.google.com/maps/"+(walk?"dir/?api=1&travelmode=walking&destination=":"search/?api=1&query=")+Uri.encode(coords)));
    }
    void launch(Intent i){try{startActivity(i);}catch(ActivityNotFoundException e){Toast.makeText(this,tr("Nessuna app disponibile"),Toast.LENGTH_SHORT).show();}}
    @Override public void onCreate(Bundle b){
        super.onCreate(b);p=getSharedPreferences(MonitorService.PREF,0);store=getSharedPreferences("private_parking",0);
        accent=AlfaTheme.night[AlfaTheme.index(p)];
        ScrollView scroll=new ScrollView(this);scroll.setBackgroundColor(0xff0d1015);
        root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setPadding(dp(20),dp(22),dp(20),dp(32));scroll.addView(root);setContentView(scroll);
        scroll.setOnApplyWindowInsetsListener((v,i)->{v.setPadding(0,i.getSystemWindowInsetTop(),0,i.getSystemWindowInsetBottom());return i;});
        scroll.requestApplyInsets();
    }
    @Override public void onResume(){
        super.onResume();
        if(pending&&ParkingTracker.allowed(this))enable();pending=false;render();
    }
    void render(){
        root.removeAllViews();
        String car=p.getString("model","Stelvio"),pos=store.getString(car,"");
        line("‹   "+tr("La mia auto"),24,Color.WHITE).setOnClickListener(v->finish());
        line("Alfa Romeo "+car,20,accent);
        ImageView image=new ImageView(this);
        image.setImageBitmap(AlfaLook.vehicle(this,AlfaTheme.index(p),"Giulia".equals(car)));
        root.addView(image,new LinearLayout.LayoutParams(-1,dp(112)));
        int gray=0xffadb7c5;
        if(!pos.isEmpty()){
            line(tr("Ultimo parcheggio")+" · "+ConnectionLog.date(store.getLong(car+"_at",0)),16,Color.WHITE);
            line(pos+"  ·  ±"+store.getInt(car+"_accuracy",0)+" m",14,gray);
            button("Raggiungi auto a piedi",()->launch(map(pos,true)));
            button("Vedi su Google Maps",()->launch(map(pos,false)));
            button("Condividi posizione",()->launch(Intent.createChooser(new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,map(pos,false).getDataString()),tr("Condividi posizione"))));
            button("Elimina posizione",()->new AlertDialog.Builder(this).setMessage(tr("Eliminare il parcheggio salvato?")).setNegativeButton(tr("Annulla"),null).setPositiveButton(tr("Elimina"),(d,w)->{
                store.edit().remove(car).remove(car+"_at").remove(car+"_accuracy").apply();
                getSystemService(NotificationManager.class).cancel(701);render();
            }).show());
        }else line("Nessun parcheggio salvato",16,gray);
        toggle("Salva parcheggio automaticamente","park_auto",false);
        if(!p.getBoolean("park_auto",false)){line("Il monitoraggio FAP funziona anche senza questa opzione.",14,gray);return;}
        if(!ParkingTracker.allowed(this))button("Abilita posizione precisa e in background",this::explain);
        else if(!getSystemService(android.location.LocationManager.class).isProviderEnabled("gps"))button("Attiva GPS",()->launch(new Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)));
        toggle("Attendi prima di confermare","park_confirm",true);
        line(String.format(AppLanguage.locale(p),tr("Conferma dopo %d s se l’auto non si riconnette. Senza attesa sono possibili falsi parcheggi."),ParkingRule.waitMs(true,p.getBoolean("eco_wait",false),p.getBoolean("auto",false))/1000),14,gray);
        toggle("Notifica parcheggio","park_notify",true);
        if(!getSystemService(NotificationManager.class).areNotificationsEnabled())button("Abilita notifiche Android",()->launch(new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE,getPackageName())));
        toggle("Annuncio vocale","park_voice",false);
        line("Salvataggio solo con segnale GPS recente, velocità bassa e sessione ECU confermata. La posizione può essere approssimativa.",14,gray);
    }
}
