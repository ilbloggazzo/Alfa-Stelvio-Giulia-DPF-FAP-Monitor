package it.stelvio.dpf;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.SystemClock;
import org.json.JSONObject;
import javax.net.ssl.HttpsURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.concurrent.Executors;
import java.util.concurrent.ExecutorService;

/** Optional, pseudonymous, daily statistics. No OBD values or hardware identifiers. */
final class UsageAnalytics {
    private static final String URL_STRING="https://www.brunoriservice.it/dpf-monitor/analytics/api.php";
    private static final ExecutorService worker=Executors.newSingleThreadExecutor();
    private static final Object lock=new Object();
    private static boolean busy;
    private static long nextAttempt;
    private static final int OPEN=1, FAP=2;
    private static SharedPreferences prefs(Context c){return c.getSharedPreferences("usage_analytics_v1",Context.MODE_PRIVATE);}
    private static String day(){return LocalDate.now(ZoneOffset.UTC).toString();}
    private static String token(){byte[] b=new byte[32];new SecureRandom().nextBytes(b);StringBuilder s=new StringBuilder(64);for(byte v:b)s.append(String.format(java.util.Locale.ROOT,"%02x",v&255));return s.toString();}
    static boolean needsNotice(Context c){return !prefs(c).getBoolean("notice_v221",false);}
    static boolean enabled(Context c){SharedPreferences p=prefs(c);return p.getBoolean("notice_v221",false)&&p.getBoolean("enabled",false)&&!p.getBoolean("delete_pending",false);}
    static boolean defaultChoice(Context c){SharedPreferences p=prefs(c);return !p.getBoolean("delete_pending",false)&&p.getBoolean("enabled",true);}
    static void acknowledgeNotice(Context c,boolean allow){setEnabled(c,allow);}
    static boolean deleting(Context c){return prefs(c).getBoolean("delete_pending",false);}
    static String status(Context c){SharedPreferences p=prefs(c);if(deleting(c))return "Condivisione sospesa. Eliminazione dal server in attesa di conferma; riprova con Internet disponibile.";if(needsNotice(c))return "In attesa della prima informativa · nessun invio";if(!enabled(c))return "Disattivate · nessun invio statistico";String last=p.getString("last_ok","");return last.isEmpty()?"Attive · in attesa del primo invio":"Attive · ultimo invio confermato (UTC): "+last;}
    static boolean setEnabled(Context c,boolean value){
        Context app=c.getApplicationContext();synchronized(lock){SharedPreferences p=prefs(app);
            if(value){if(p.getBoolean("delete_pending",false))return false;SharedPreferences.Editor e=p.edit().putBoolean("notice_v221",true).putBoolean("enabled",true);if(p.getString("token","").length()!=64)e.putString("token",token());if(!e.commit())return false;}
            else {boolean hasToken=p.getString("token","").length()==64; if(!p.edit().putBoolean("notice_v221",true).putBoolean("enabled",false).putBoolean("delete_pending",hasToken).remove("pending").remove("sent").remove("last_ok").commit())return false;}
            nextAttempt=0;
        } event(app,value?OPEN:0);return true;
    }
    static void opened(Context c){event(c,OPEN);}
    static void monitored(Context c){event(c,FAP);}
    static void retry(Context c){synchronized(lock){nextAttempt=0;}event(c,0);}
    private static void event(Context context,int flag){
        Context c=context.getApplicationContext();synchronized(lock){SharedPreferences p=prefs(c);boolean deleting=p.getBoolean("delete_pending",false);boolean enabled=enabled(c);if(!deleting&&!enabled)return;
            if(enabled&&flag!=0){String today=day();boolean same=today.equals(p.getString("day",""));int pending=same?p.getInt("pending",0):0;int sent=same?p.getInt("sent",0):0;int updated=pending|flag;if(!same||updated!=pending)p.edit().putString("day",today).putInt("pending",updated).putInt("sent",sent).apply();}
            if(busy||SystemClock.elapsedRealtime()<nextAttempt)return;
            if(!deleting&&(!day().equals(p.getString("day",""))||(p.getInt("pending",0)&~p.getInt("sent",0))==0))return;
            busy=true;worker.execute(()->send(c));
        }
    }
    private static void send(Context c){boolean success=false;boolean remove=false;String id="",date="";int flags=0;
        try{
            synchronized(lock){SharedPreferences p=prefs(c);remove=p.getBoolean("delete_pending",false);if(!remove&&!enabled(c))return;id=p.getString("token","");date=p.getString("day","");flags=p.getInt("pending",0);if(id.length()!=64||(!remove&&(!date.equals(day())||flags==0)))return;}
            JSONObject payload=new JSONObject();payload.put("action",remove?"delete":"daily");payload.put("token",id);
            if(!remove){payload.put("version",c.getPackageManager().getPackageInfo(c.getPackageName(),0).versionName);payload.put("android",Build.VERSION.SDK_INT);payload.put("opened",(flags&OPEN)!=0);payload.put("fap",(flags&FAP)!=0);}
            success=post(payload,remove);
            if(success){synchronized(lock){SharedPreferences p=prefs(c);if(!id.equals(p.getString("token","")))return;if(remove&&p.getBoolean("delete_pending",false)){p.edit().clear().putBoolean("notice_v221",true).putBoolean("enabled",false).commit();}else if(p.getBoolean("enabled",false)&&date.equals(p.getString("day",""))&&date.equals(day()))p.edit().putInt("sent",p.getInt("sent",0)|flags).putString("last_ok",date).apply();}}
        }catch(Exception ignored){/* Never disrupt the monitor or expose private tokens to logs. */}
        finally{synchronized(lock){busy=false;nextAttempt=success?0:SystemClock.elapsedRealtime()+15*60*1000L;}if(success)event(c,0);}
    }
    private static boolean post(JSONObject payload,boolean deletion)throws Exception{
        HttpsURLConnection conn=(HttpsURLConnection)new URL(URL_STRING).openConnection();
        try{conn.setInstanceFollowRedirects(false);conn.setConnectTimeout(6000);conn.setReadTimeout(6000);conn.setUseCaches(false);conn.setRequestMethod("POST");conn.setRequestProperty("Content-Type","application/json");conn.setRequestProperty("Accept","application/json");conn.setRequestProperty("User-Agent","DPF-Monitor-Analytics/1");byte[] data=payload.toString().getBytes(StandardCharsets.UTF_8);conn.setDoOutput(true);conn.setFixedLengthStreamingMode(data.length);try(java.io.OutputStream out=conn.getOutputStream()){out.write(data);}if(conn.getResponseCode()!=200)return false;try(java.io.InputStream in=conn.getInputStream()){java.io.ByteArrayOutputStream buf=new java.io.ByteArrayOutputStream();byte[] b=new byte[512];int n;while((n=in.read(b))!=-1){if(buf.size()+n>4096)return false;buf.write(b,0,n);}JSONObject result=new JSONObject(buf.toString("UTF-8"));return result.optBoolean("ok",false)&&result.optString("action").equals(deletion?"delete":"daily");}}
        finally{conn.disconnect();}
    }
}
