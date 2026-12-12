package it.stelvio.dpf;
import java.util.Locale;
import java.util.regex.*;
final class Decoder {
    // ELM327 ATH0, automatic CAN formatting. Accept only positive responses at line start.
    static int[] bytes(String response, String pid, int count) {
        String prefix="62"+pid.substring(2);
        for (String line: response.toUpperCase(Locale.ROOT).split("[\\r\\n]+")) {
            String s=line.replaceAll("\\s+", "");
            if(!s.matches("[0-9A-F]+") || !s.startsWith(prefix) || s.length()<prefix.length()+count*2 || s.length()%2!=0) continue;
            int[] out=new int[count];
            for(int i=0;i<count;i++) out[i]=Integer.parseInt(s.substring(prefix.length()+2*i,prefix.length()+2*i+2),16);
            return out;
        }
        return null;
    }
    static double read(String response,String pid,int count,double scale,double offset) {
        int[] b=bytes(response,pid,count); if(b==null)return Double.NaN;
        int n=0; for(int a:b)n=n*256+a; return n*scale+offset;
    }
}
