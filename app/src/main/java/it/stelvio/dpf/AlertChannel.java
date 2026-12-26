package it.stelvio.dpf;
import android.app.*;
final class AlertChannel {
    static final String PHONE_ONLY="phone_notifications_only";
    static boolean phoneOnly(android.content.SharedPreferences prefs){
        return prefs.getBoolean(PHONE_ONLY,true);
    }
    static final String ID="alerts_v4", HAPTIC="alerts_v5_vibration", EXIT_HAPTIC="exit_v1_double_vibration";
    static final long[] PATTERN={0,650,220,650,220,900};
    static void ensure(NotificationManager nm,android.content.SharedPreferences p){
        NotificationChannel c=new NotificationChannel(ID,AppLanguage.tr(p,"Avvisi FAP · notifiche visive"),NotificationManager.IMPORTANCE_HIGH);
        c.setDescription(AppLanguage.tr(p,"Avvisi visivi; audio gestito da Stelvio DPF."));
        c.setSound(null,null);c.enableVibration(false);nm.createNotificationChannel(c);
        NotificationChannel h=new NotificationChannel(HAPTIC,AppLanguage.tr(p,"Avvisi FAP · vibrazione"),NotificationManager.IMPORTANCE_HIGH);
        h.setDescription(AppLanguage.tr(p,"Vibrazione nativa Android per le rigenerazioni FAP. Audio gestito separatamente."));
        h.setSound(null,null);h.setVibrationPattern(PATTERN.clone());h.enableVibration(true);nm.createNotificationChannel(h);
        NotificationChannel exit=new NotificationChannel(EXIT_HAPTIC,AppLanguage.tr(p,"Disconnessione OBD · doppia vibrazione"),NotificationManager.IMPORTANCE_HIGH);
        exit.setDescription(AppLanguage.tr(p,"Due vibrazioni senza audio alla normale perdita della connessione OBD."));
        exit.setSound(null,null);exit.setVibrationPattern(AlertEvents.disconnectPattern());exit.enableVibration(true);nm.createNotificationChannel(exit);
    }
    static String select(boolean vibrate,boolean direct){return vibrate&&!direct?HAPTIC:ID;}
}
