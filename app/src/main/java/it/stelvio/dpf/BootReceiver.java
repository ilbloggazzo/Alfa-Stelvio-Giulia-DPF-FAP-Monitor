package it.stelvio.dpf;
import android.content.*;
import android.os.Build;
import android.Manifest;
import android.content.pm.PackageManager;
public class BootReceiver extends BroadcastReceiver {
 @Override public void onReceive(Context c,Intent i){
  String action=i.getAction();if(!Intent.ACTION_BOOT_COMPLETED.equals(action)&&!Intent.ACTION_MY_PACKAGE_REPLACED.equals(action))return;
  SharedPreferences p=c.getSharedPreferences(MonitorService.PREF,0);p.edit().putBoolean("running",false).putBoolean("connected",false).remove("updated").apply();
  if(!p.getBoolean("auto",false)||!p.getBoolean("armed",false)||p.getString("address","").isEmpty())return;
  if(!AdapterConfig.wifi(p.getString("transport","ble"))&&Build.VERSION.SDK_INT>=31&&(c.checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT)!=PackageManager.PERMISSION_GRANTED||(!AdapterConfig.classic(p.getString("transport","ble"))&&c.checkSelfPermission(Manifest.permission.BLUETOOTH_SCAN)!=PackageManager.PERMISSION_GRANTED)))return;
  try{c.startForegroundService(new Intent(c,MonitorService.class).putExtra("origin",Intent.ACTION_BOOT_COMPLETED.equals(action)?"Riavvio telefono":"Aggiornamento app"));}catch(RuntimeException e){ConnectionLog.add(p,"Avvio dopo riavvio/aggiornamento non consentito: "+e.getClass().getSimpleName());p.edit().putString("status","Apri l'app per riattivare il monitoraggio").apply();}
 }
}