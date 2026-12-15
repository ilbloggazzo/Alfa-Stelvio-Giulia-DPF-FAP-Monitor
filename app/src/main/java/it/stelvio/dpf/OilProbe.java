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
    // Diesel community PID list: pressure switch status and variable pump position.
    // These are raw codes, never bar and never an OK/unsafe classification.
    static final String STATUS="22194D", PUMP="22194F";
    static int rawCode(String request,String reply){
        if(reply==null||!(STATUS.equals(request)||PUMP.equals(request)))return -1;
        String prefix="62"+request.substring(2);
        int result=-1;
        for(String line:reply.toUpperCase(Locale.ROOT).split("[\\r\\n]+")){
            String s=line.replaceAll("\\s+","");
            if(!s.startsWith(prefix))continue;
            if(!s.matches(prefix+"[0-9A-F]{2}"))return -1;
            int n=Integer.parseInt(s.substring(6),16);
            if(result>=0&&result!=n)return -1;
            result=n;
        }
        return result;
    }
    static String rawDisplay(java.util.Map<String,?> p,boolean connected,long now,String key){
        Object stamp=p.get(key+"_time"), code=p.get(key+"_code");
        boolean eligible=Boolean.TRUE.equals(p.get("oil_read"))&&!Boolean.TRUE.equals(p.get("regen_active"))&&!Boolean.TRUE.equals(p.get("dtc_busy"))&&(!(p.get("dtc_request") instanceof Long)||(Long)p.get("dtc_request")==0L)&&ExtraSensors.tankProfile(p).equals(p.get("oil_profile"))&&java.util.Objects.equals(p.get("oil_epoch"),p.get("oil_sample_epoch"));
        return eligible&&stamp instanceof Long&&code instanceof Integer&&fresh(true,connected,(Long)stamp,now)?"0x"+String.format(Locale.ROOT,"%02X",(Integer)code):"—";
    }
    static boolean fresh(boolean enabled,boolean connected,long stamp,long now){
        return enabled&&connected&&stamp>0&&now>=stamp&&now-stamp<FRESH_MS;
    }
    static String trace(String reply){
        if(reply==null)return "Risposta assente";
        return reply.length()>512?reply.substring(0,512)+"…":reply;
    }
}
