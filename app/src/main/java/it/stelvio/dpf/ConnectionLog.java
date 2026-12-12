package it.stelvio.dpf;
import android.content.SharedPreferences;
import java.text.DateFormat;
import java.util.Date;
final class ConnectionLog {
 static String date(long t){return t<=0?"—":DateFormat.getDateTimeInstance().format(new Date(t));}
 static synchronized void add(SharedPreferences p,String message){String previous=p.getString("connection_log","");String[] lines=(date(System.currentTimeMillis())+" · "+message+"\n"+previous).split("\n");StringBuilder b=new StringBuilder();for(int i=0;i<Math.min(40,lines.length);i++)b.append(lines[i]).append('\n');p.edit().putString("connection_log",b.toString()).apply();}
}
