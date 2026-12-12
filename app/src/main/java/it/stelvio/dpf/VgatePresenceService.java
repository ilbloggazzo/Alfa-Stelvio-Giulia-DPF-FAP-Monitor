package it.stelvio.dpf;
import android.companion.CompanionDeviceService;
import android.content.*;
import android.os.Build;
import android.Manifest;
import android.content.pm.PackageManager;
public class VgatePresenceService extends CompanionDeviceService {
 @Override public void onDeviceAppeared(String address){
  SharedPreferences p=getSharedPreferences(MonitorService.PREF,0);
  if(!"ble".equals(p.getString("transport","ble"))||!address.equalsIgnoreCase(p.getString("address",""))||!p.getBoolean("auto",false)||!p.getBoolean("armed",false))return;
  p.edit().putLong("last_presence",System.currentTimeMillis()).apply();
  ConnectionLog.add(p,"Android: Vgate rilevato");
  if(Build.VERSION.SDK_INT>=31&&(checkSelfPermission(Manifest.permission.BLUETOOTH_SCAN)!=PackageManager.PERMISSION_GRANTED||checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT)!=PackageManager.PERMISSION_GRANTED))return;
  try{startForegroundService(new Intent(this,MonitorService.class).putExtra("origin","Presenza Vgate"));}catch(RuntimeException e){ConnectionLog.add(p,"Avvio da presenza non consentito: "+e.getClass().getSimpleName());}
 }
 @Override public void onDeviceDisappeared(String address){SharedPreferences p=getSharedPreferences(MonitorService.PREF,0);if(address.equalsIgnoreCase(p.getString("address","")))ConnectionLog.add(p,"Android: Vgate non più rilevato");}
}
