package it.stelvio.dpf;
import java.util.Locale;
final class FapCheck {
    interface Read {String get() throws Exception;}
    final String first,second;
    final double progress;
    private static double decode(String raw){
        return raw==null?Double.NaN:Decoder.read(raw,"22380B",2,100.0/65535,0);
    }
    FapCheck(Read query,Read retry) throws Exception{
        first=query.get();
        double v=decode(first);
        if(!Double.isFinite(v)&&retry!=null){
            second=retry.get();v=decode(second);
        }else second=null;
        progress=v;
    }
    static String compact(String raw){
        if(raw==null)return "—";
        String s=raw.trim().toUpperCase(Locale.ROOT).replaceAll("[\\r\\n]+"," / ");
        return s.isEmpty()?"vuota":s.substring(0,Math.min(80,s.length()));
    }
    String trace(String previous){
        return "22380B dopo "+previous+" · "+compact(first)+" · riprova "+compact(second);
    }
}
