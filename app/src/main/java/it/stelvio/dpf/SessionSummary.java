package it.stelvio.dpf;
import java.util.Locale;
/** An observed ECU session, not a GPS trip or engine-on proof. Worker thread only. */
final class SessionSummary {
 long start,last; double initial=Double.NaN,end=Double.NaN,peak=Double.NaN; int samples,cycles; String model;
 void begin(long now,String name){start=last=now;model=name;initial=end=peak=Double.NaN;samples=cycles=0;}
 void sample(long now,double clog,double temp){if(start<=0||now<last)return;last=now;samples++;if(Double.isFinite(clog)&&clog>=0&&clog<=1000){if(!Double.isFinite(initial))initial=clog;end=clog;}if(Double.isFinite(temp))peak=Double.isFinite(peak)?Math.max(peak,temp):temp;}
 void observeTemperature(double t){if(start>0&&Double.isFinite(t))peak=Double.isFinite(peak)?Math.max(peak,t):t;}
 static String value(double v,String unit){return Double.isFinite(v)?String.format(Locale.ITALIAN,"%.1f %s",v,unit):"—";}
 String summary(){if(start<=0)return "—";long sec=(last-start)/1000;return model+" · "+sec/60+" min "+sec%60+" s · campioni "+samples+" · fini ciclo "+cycles+" · FAP "+value(initial,"%")+" → "+value(end,"%")+" · max "+value(peak,"°C");}
}
