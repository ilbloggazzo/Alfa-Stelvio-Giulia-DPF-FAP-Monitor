package it.stelvio.dpf;
import java.util.Map;

/** Presentation only. Never change sample timestamps or feed cached data to diagnostics. */
final class SampleGap {
    static boolean keep(long sample,long now,boolean repeated,boolean oil){
        return !repeated && sample>0 && now>=sample && now-sample<(oil?25000L:60000L);
    }
    static String label(Map<String,?> p,String key,long now,String value,String empty){
        if(!Boolean.TRUE.equals(p.get(key+"_gap")) || value.startsWith("—"))return value;
        Object t=p.get(key+"_time");
        if(!(t instanceof Long)||!keep((Long)t,now,false,key.equals("oil_can")))return empty;
        return value+" (-"+((now-(Long)t)/1000)+"s)";
    }
}
