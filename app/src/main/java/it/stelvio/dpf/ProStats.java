package it.stelvio.dpf;
import java.util.*;
final class ProStats {
 static int streak(String raw){int n=0;for(CycleStats.Entry e:CycleStats.parse(raw)){if(!e.outcome.equals("interrupted"))break;n++;}return n;}
 // Only complete observed start/end records, after profile changes; not a prediction by ECU.
 static double[] estimate(String raw,long since,double current){if(!Double.isFinite(current)||current<0)return null;ArrayList<Double> a=new ArrayList<>();for(CycleStats.Entry e:CycleStats.parse(raw)){if(e.start>=since&&!e.partial&&e.outcome.equals("end")&&Double.isFinite(e.km)&&e.km>0&&e.km<3000){a.add(e.km);if(a.size()==10)break;}}if(a.size()<5)return null;Collections.sort(a);return new double[]{Math.max(0,a.get(1)-current),Math.max(0,a.get(a.size()-2)-current)};}
 static boolean stalled(long began,long now){return began>0&&now>=began&&now-began>20000;}
    /** Mean observed endpoint and reduction in percentage points, not health or efficiency. */
    static double[] reduction(String raw){double end=0,delta=0;int n=0;for(CycleStats.Entry e:CycleStats.parse(raw)){if(!e.outcome.equals("end")||e.partial||!Double.isFinite(e.clogStart)||!Double.isFinite(e.clogEnd)||e.clogStart<0||e.clogEnd<0||e.clogStart>1000||e.clogEnd>1000)continue;end+=e.clogEnd;delta+=e.clogStart-e.clogEnd;n++;}return n==0?null:new double[]{end/n,delta/n};}
}
