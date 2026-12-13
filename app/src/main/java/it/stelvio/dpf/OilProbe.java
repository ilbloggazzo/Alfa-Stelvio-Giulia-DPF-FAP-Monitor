package it.stelvio.dpf;

import java.util.Locale;

/** Experimental read-only DID. The conversion is a hypothesis, not a validated diesel measurement. */
final class OilProbe {
    static final String REQUEST="22130A";
    static final long INTERVAL_MS=15000L, RETRY_MS=60000L, FRESH_MS=35000L;
    static double candidate(String reply) {
        if(reply==null)return Double.NaN;
        int raw=-1;
        for(String line:reply.toUpperCase(Locale.ROOT).split("[\\r\\n]+")){
            String s=line.replaceAll("\\s+","");
            if(!s.startsWith("62130A"))continue;
            // Do not guess payload length or silently accept conflicting replies.
            if(!s.matches("62130A[0-9A-F]{4}"))return Double.NaN;
            int n=Integer.parseInt(s.substring(6),16);
            if(n>255||(raw>=0&&raw!=n))return Double.NaN;
            raw=n;
        }
        // Public community DID description: 16-bit value * 10.2/255 bar.
        // Restrict the provisional display to the candidate 0..10.2 bar encoding.
        return raw<0?Double.NaN:raw*10.2/255.0;
    }
    static boolean fresh(boolean enabled,boolean connected,long stamp,long now){
        return enabled&&connected&&stamp>0&&now>=stamp&&now-stamp<FRESH_MS;
    }
    static String trace(String reply){
        if(reply==null)return "Risposta assente";
        return reply.length()>512?reply.substring(0,512)+"…":reply;
    }
}
