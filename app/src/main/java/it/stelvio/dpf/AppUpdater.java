package it.stelvio.dpf;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.Signature;
import android.net.Uri;
import android.os.Build;
import androidx.core.content.FileProvider;
import org.json.JSONObject;
import java.io.*;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import javax.net.ssl.HttpsURLConnection;

/** HTTPS only, private cache, explicit user action, no access to the OBD transport. */
final class AppUpdater {
    interface Cancel {boolean cancelled();}
    static final class Release {
        final long code,size; final String name,file,hash,notes;
        Release(JSONObject j)throws Exception{
            code=j.getLong("versionCode"); size=j.getLong("size"); name=j.getString("versionName"); file=j.getString("apk"); hash=j.getString("sha256").toLowerCase(Locale.ROOT); notes=j.optString("notes","");
            if(code<=0||code>Integer.MAX_VALUE||!UpdatePolicy.validSize(size)||!UpdatePolicy.validFile(file)||!UpdatePolicy.validHash(hash)||!name.matches("[A-Za-z0-9][A-Za-z0-9._-]{0,39}")||notes.length()>4000)throw new IOException("Manifest aggiornamento non valido");
        }
    }
    private static HttpsURLConnection connect(String file)throws IOException{
        HttpsURLConnection c=(HttpsURLConnection)new URL(UpdatePolicy.BASE+file).openConnection();
        c.setInstanceFollowRedirects(false);c.setConnectTimeout(8000);c.setReadTimeout(10000);c.setUseCaches(false);c.setRequestProperty("Cache-Control","no-cache");
        return c;
    }
    private static void guard(Cancel cancel)throws IOException{if(cancel.cancelled()||Thread.currentThread().isInterrupted())throw new InterruptedIOException("Operazione annullata");}
    static Release check(Cancel cancel)throws Exception{
        guard(cancel); HttpsURLConnection c=connect("version.json");
        try{if(c.getResponseCode()!=200)throw new IOException("Server aggiornamenti: HTTP "+c.getResponseCode());
            try(InputStream in=c.getInputStream();ByteArrayOutputStream out=new ByteArrayOutputStream()){
                byte[] buf=new byte[4096];int n;while((n=in.read(buf))!=-1){guard(cancel);if(out.size()+n>32768)throw new IOException("Manifest troppo grande");out.write(buf,0,n);}guard(cancel);return new Release(new JSONObject(new String(out.toByteArray(),StandardCharsets.UTF_8)));}
        }finally{c.disconnect();}
    }
    static long code(PackageInfo i){return Build.VERSION.SDK_INT>=28?i.getLongVersionCode():i.versionCode;}
    private static int signingFlag(){return Build.VERSION.SDK_INT>=28?PackageManager.GET_SIGNING_CERTIFICATES:PackageManager.GET_SIGNATURES;}
    private static Set<Signature> signers(PackageInfo i){Signature[] a=Build.VERSION.SDK_INT>=28?(i.signingInfo==null?null:i.signingInfo.getApkContentsSigners()):i.signatures;return a==null?new HashSet<>():new HashSet<>(Arrays.asList(a));}
    static File download(Activity a,Release r,Cancel cancel)throws Exception{
        File dir=new File(a.getCacheDir(),"updates");if(!dir.isDirectory()&&!dir.mkdirs())throw new IOException("Cache non disponibile");
        File result=new File(dir,"update.apk"),temp=File.createTempFile("download-",".apk",dir);
        HttpsURLConnection c=null;
        try{
            guard(cancel);c=connect(r.file);if(c.getResponseCode()!=200)throw new IOException("Download: HTTP "+c.getResponseCode());
            MessageDigest digest=MessageDigest.getInstance("SHA-256");long total=0;
            try(InputStream in=c.getInputStream();OutputStream out=new FileOutputStream(temp)){
                byte[] buf=new byte[32768];int n;while((n=in.read(buf))!=-1){guard(cancel);total+=n;if(total>r.size||total>UpdatePolicy.MAX_APK)throw new IOException("Dimensione APK non valida");digest.update(buf,0,n);out.write(buf,0,n);}}
            if(total!=r.size||!UpdatePolicy.hex(digest.digest()).equals(r.hash))throw new IOException("Verifica SHA-256 non riuscita");
            guard(cancel);PackageManager pm=a.getPackageManager();PackageInfo current=pm.getPackageInfo(a.getPackageName(),signingFlag());PackageInfo next=pm.getPackageArchiveInfo(temp.getAbsolutePath(),signingFlag());
            if(next==null||!a.getPackageName().equals(next.packageName)||code(next)!=r.code||!UpdatePolicy.newer(code(next),code(current)))throw new IOException("Pacchetto o versione APK non validi");
            Set<Signature> expected=signers(current);if(expected.isEmpty()||!expected.equals(signers(next)))throw new IOException("Firma APK diversa da quella installata");
            guard(cancel);if(result.exists()&&!result.delete())throw new IOException("Impossibile sostituire APK precedente");if(!temp.renameTo(result))throw new IOException("Impossibile salvare APK");return result;
        }finally{if(c!=null)c.disconnect();temp.delete();}
    }
    static void install(Activity a,File f){Uri uri=FileProvider.getUriForFile(a,a.getPackageName()+".updates",f);Intent i=new Intent(Intent.ACTION_VIEW).setDataAndType(uri,"application/vnd.android.package-archive").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);i.setClipData(android.content.ClipData.newRawUri("APK",uri));a.startActivity(i);}
}
