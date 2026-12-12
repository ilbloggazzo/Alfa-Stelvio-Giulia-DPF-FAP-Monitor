package it.stelvio.dpf;
import java.util.*;
/** Structured local observations, deliberately not a certificate of successful regeneration. */
final class CycleStats {
    static final String KEY="cycle_records_v1";
    static final class Entry {
        final long start,end; final String outcome; final double peak,km,clogStart,clogEnd; final boolean partial;
        Entry(long s,long e,String o,double p,double k,boolean part){this(s,e,o,p,k,part,Double.NaN,Double.NaN);}
        Entry(long s,long e,String o,double p,double k,boolean part,double a,double b){start=s;end=e;outcome=o;peak=p;km=k;partial=part;clogStart=a;clogEnd=b;}
        long seconds(){return Math.max(0,(end-start)/1000);}
        String encode(){return start+","+end+","+outcome+","+peak+","+km+","+partial+","+clogStart+","+clogEnd;}
    }
    static List<Entry> parse(String text){List<Entry> entries=new ArrayList<>();for(String line:text.split("\n")){try{String[] a=line.split(",");if((a.length!=6&&a.length!=8)||!(a[2].equals("end")||a[2].equals("interrupted")))continue;long s=Long.parseLong(a[0]),e=Long.parseLong(a[1]);if(s<=0||e<s)continue;entries.add(new Entry(s,e,a[2],Double.parseDouble(a[3]),Double.parseDouble(a[4]),Boolean.parseBoolean(a[5]),a.length==8?Double.parseDouble(a[6]):Double.NaN,a.length==8?Double.parseDouble(a[7]):Double.NaN));}catch(RuntimeException ignored){}}return entries;}
    static String append(String old,Entry entry){StringBuilder b=new StringBuilder(entry.encode()).append('\n');int n=1;for(Entry e:parse(old)){if(n++>=200)break;b.append(e.encode()).append('\n');}return b.toString();}
    static String csv(String data){StringBuilder b=new StringBuilder("inizio_epoch_ms;fine_epoch_ms;esito;durata_osservata_s;temperatura_massima_C;distanza_ECU_al_rilevamento_km;inizio_parziale;intasamento_primo_campione_pct;intasamento_fine_osservata_pct\n");for(Entry e:parse(data)){b.append(e.start).append(';').append(e.end).append(';').append(e.outcome.equals("end")?"fine_osservata":"possibile_interruzione").append(';').append(e.seconds()).append(';').append(Double.isFinite(e.peak)?e.peak:"").append(';').append(Double.isFinite(e.km)?e.km:"").append(';').append(e.partial).append(';').append(Double.isFinite(e.clogStart)?e.clogStart:"").append(';').append(Double.isFinite(e.clogEnd)?e.clogEnd:"").append('\n');}return b.toString();}
    long start,last; double peak=Double.NaN,km=Double.NaN,clogStart=Double.NaN,clogEnd=Double.NaN; boolean partial;
    void begin(long now,double distance,boolean part){start=last=now;peak=Double.NaN;clogStart=clogEnd=Double.NaN;km=distance;partial=part;}
    void observe(long now,double temperature){if(start==0)return;last=now;if(Double.isFinite(temperature))peak=Double.isFinite(peak)?Math.max(peak,temperature):temperature;}
    Entry finish(boolean ended,long now){if(start==0)return null;Entry e=new Entry(start,Math.max(start,ended?now:last),ended?"end":"interrupted",peak,km,partial,clogStart,ended?clogEnd:Double.NaN);start=last=0;return e;}
}
