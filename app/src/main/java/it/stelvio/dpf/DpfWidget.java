package it.stelvio.dpf;
import android.app.PendingIntent;
import android.appwidget.*;
import android.content.*;
import android.widget.RemoteViews;
import java.text.DateFormat;
import java.util.Date;
public class DpfWidget extends AppWidgetProvider {
 @Override public void onUpdate(Context c,AppWidgetManager m,int[] ids){update(c);}
 static void update(Context c){try{AppWidgetManager m=AppWidgetManager.getInstance(c);int[] ids=m.getAppWidgetIds(new ComponentName(c,DpfWidget.class));if(ids.length==0)return;SharedPreferences p=c.getSharedPreferences(MonitorService.PREF,0);long now=System.currentTimeMillis(), t=p.getLong("updated",0);boolean f=CarReading.fresh(MonitorService.alive,p.getBoolean("connected",false),t,now);boolean cf=f&&CarReading.fresh(true,true,p.getLong("clog_updated",0),now);boolean mf=f&&PollSchedule.fresh(true,true,p.getLong("metrics_updated",0),now,PollSchedule.freshLimit(2,PollSchedule.values(p.getAll())));RemoteViews v=new RemoteViews(c.getPackageName(),R.layout.dpf_widget);v.setTextViewText(R.id.widget_values,AppLanguage.tr(p,"FAP")+"  "+CarReading.value(cf,p.getString("clog","—"))+"   ·   "+CarReading.value(mf,p.getString("temp","—")));v.setTextViewText(R.id.widget_status,f?AppLanguage.tr(p,"Campione delle ")+DateFormat.getTimeInstance().format(new Date(t))+(p.getBoolean("regen_active",false)?" · "+AppLanguage.tr(p,"Possibile ciclo"):""):AppLanguage.tr(p,"Dati non disponibili"));v.setOnClickPendingIntent(R.id.widget_root,PendingIntent.getActivity(c,44,new Intent(c,MainActivity.class),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT));m.updateAppWidget(ids,v);}catch(RuntimeException ignored){}}
}
