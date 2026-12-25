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
    // CAN 0x4B2, standard 11-bit header, eight payload bytes, no DLC column.
    // First payload byte bit 0 and second byte bits 7..1; scale 0.1 bar.
    // Community mapping; the actual vehicle signal must be cross-checked.
    static double canPressure(String reply){
        if(reply==null)return Double.NaN;
        double latest=Double.NaN;
        // A final incomplete line is not a complete CAN frame.
        for(String line:reply.split("[\\r\\n]+")){
            String s=line.trim().toUpperCase(Locale.ROOT);
            if(!s.matches("4B2(?: [0-9A-F]{2}){8}")&&!s.matches("4B2[0-9A-F]{16}"))continue;
            String h=s.replace(" ","").substring(3);
            int a=Integer.parseInt(h.substring(0,2),16),b=Integer.parseInt(h.substring(2,4),16);
            latest=(((a&1)<<7)|((b>>1)&127))/10.0;
        }
        // Zero with an unvalidated signal cannot establish actual pressure.
        return latest>0?latest:Double.NaN;
    }
    static final class CanSample {
        double pressure=Double.NaN, temperature=Double.NaN, min=Double.NaN,max=Double.NaN;
        int frames=0;
    }
    static CanSample sample(String reply){
        CanSample out=new CanSample();
        if(reply==null)return out;
        for(String line:reply.split("[\\r\\n]+")){
            String s=line.trim().toUpperCase(Locale.ROOT);
            if(!s.matches("4B2(?: [0-9A-F]{2}){8}")&&!s.matches("4B2[0-9A-F]{16}"))continue;
            String h=s.replace(" ","").substring(3);
            int raw=Integer.parseInt(h.substring(0,4),16);
            double p=((raw&510)>>1)/10.0;
            int t=(raw&16320)>>6;
            out.frames++;
            out.pressure=p>0?p:Double.NaN;
            out.temperature=t>0&&t<255?t-40:Double.NaN;
            if(p>0){out.min=Double.isFinite(out.min)?Math.min(out.min,p):p;out.max=Double.isFinite(out.max)?Math.max(out.max,p):p;}
        }
        return out;
    }
    // Exact positive DID reply only; never infer a measurement from a negative/malformed reply.
    static double did(String request,String reply,int bytes,double scale){
        if(reply==null||request==null||!request.matches("22[0-9A-F]{4}")||bytes<1||bytes>3)return Double.NaN;
        String prefix="62"+request.substring(2);
        long value=-1;
        for(String line:reply.toUpperCase(Locale.ROOT).split("[\\r\\n]+")){
            String s=line.replaceAll("\\s+","");
            if(s.isEmpty()||s.equals(request))continue;
            if(!s.matches(prefix+"[0-9A-F]{"+(bytes*2)+"}"))return Double.NaN;
            long raw=Long.parseLong(s.substring(6),16);
            if(value>=0&&value!=raw)return Double.NaN;
            value=raw;
        }
        return value>=0?value*scale:Double.NaN;
    }
    static double distanceSince(double odo,double last){
        return Double.isFinite(odo)&&Double.isFinite(last)&&last>0&&odo>=last?odo-last:Double.NaN;
    }
    static String formatted(double v,String unit,int decimals){
        return Double.isFinite(v)?String.format(Locale.ITALIAN,"%."+decimals+"f %s",v,unit):"— "+unit;
    }
    static String appendPoint(String previous,double v){
        if(!Double.isFinite(v))return previous;
        String[] parts=(previous+Double.toString(v)+",").split(",");
        return String.join(",",java.util.Arrays.copyOfRange(parts,Math.max(0,parts.length-60),parts.length))+",";
    }
    static String history(java.util.Map<String,?> p,String key){
        Object v=p.get(key);
        return ExtraSensors.tankProfile(p).equals(p.get("oil_history_profile"))&&v instanceof String?(String)v:"";
    }
    // Community diesel speed DID 221002 on DA10F1, unsigned 16-bit /124 km/h.
    // Require exact positive zero; missing, malformed, conflicting or negative replies fail closed.
    static boolean stationary(String reply){
        if(reply==null)return false;
        boolean zero=false;
        for(String line:reply.toUpperCase(Locale.ROOT).split("[\\r\\n]+")){
            String s=line.replaceAll("\\s+","");
            if(s.isEmpty()||s.equals("221002"))continue;
            if(!s.equals("6210020000"))return false;
            zero=true;
        }
        return zero;
    }
    static final long AUTO_DEFAULT_MS=5000L,AUTO_WINDOW_MS=8000L,DETAIL_DATA_MS=180000L;
    static long autoInterval(java.util.Map<String,?> p){
        Object v=p.get("oil_auto_ms");
        if(v instanceof Integer){int n=(Integer)v;if(n==5000||n==10000||n==15000||n==30000||n==60000)return n;}
        return AUTO_DEFAULT_MS;
    }
    static boolean autoDue(long last,long now,long interval){
        return last<0||now>=last&&now-last>=interval;
    }
    static boolean autoEnabled(java.util.Map<String,?> p){
        return Boolean.TRUE.equals(p.get("oil_read"))&&!Boolean.TRUE.equals(p.get("oil_auto_blocked"));
    }
    static boolean automaticWindow(java.util.Map<String,?> p){
        return autoEnabled(p)&&detailWindow(p);
    }
    static boolean detailWindow(java.util.Map<String,?> p){
        return Boolean.TRUE.equals(p.get("oil_read"))&&!Boolean.TRUE.equals(p.get("regen_active"))
            &&!Boolean.TRUE.equals(p.get("dtc_busy"))
            &&!pending(p.get("dtc_request"));
    }
    private static boolean pending(Object value){
        return value instanceof Number && ((Number)value).longValue()!=0;
    }
    static boolean detailField(String key){
        return "oil_level".equals(key)||"oil_degrade".equals(key)||"oil_since".equals(key)||"oil_next".equals(key);
    }
    static final class Recovery {
        static int stage(java.util.Map<String,?> p){
            if(!Boolean.TRUE.equals(p.get("oil_retry_used")))return 0;
            return Integer.valueOf(2).equals(p.get("oil_retry_stage"))?2:1;
        }
        static long waitMs(java.util.Map<String,?> p){
            int n=stage(p);
            return n==0?60000L:n==1?120000L:300000L;
        }
        private long since=-1,last=-1;
        private String profile;
        private int lastStage=-1;
        void reset(){since=last=-1;profile=null;}
        boolean ready(java.util.Map<String,?> p,boolean healthy,long now){
            if(!healthy||!detailWindow(p)||!Boolean.TRUE.equals(p.get("oil_auto_blocked"))){
                reset();return false;
            }
            String car=ExtraSensors.tankProfile(p);
            if(lastStage!=stage(p)||last<0||now<last||now-last>15000L||!car.equals(profile)){
                since=now;profile=car;lastStage=stage(p);
            }
            last=now;
            return now-since>=waitMs(p);
        }
    }
    static final class Details {
        private static final String[] IDS={"22194E","223813","222001","22380E","223810"};
        private static final int[] LENGTH={2,2,3,3,2};
        private static final double[] SCALE={0.1,100.0/65535,0.1,0.1,10.0};
        private final double[] data=new double[IDS.length];
        private final StringBuilder log=new StringBuilder();
        private int index;
        private long started, next;
        private String profile;
        void reset(){index=0;next=0;profile=null;log.setLength(0);}
        boolean due(long now,String car){
            if(!car.equals(profile)||(index>0&&now-started>=90000L))reset();
            if(now<next)return false;
            if(index==0){started=now;profile=car;log.setLength(0);}
            return true;
        }
        String request(){return IDS[index];}
        boolean accept(String raw,long now){
            log.append(request()).append(" : ").append(trace(raw)).append('\n');
            data[index]=did(request(),raw,LENGTH[index],SCALE[index]);
            if(++index<IDS.length)return false;
            index=0;next=now+60000L;
            return true;
        }
        String report(){return log.toString();}
        String level(){return formatted(data[0],"mm",1);}
        String degrade(){return formatted(data[1],"%",1);}
        String since(){return formatted(distanceSince(data[2],data[3]),"km",0);}
        String remaining(){return formatted(data[4],"km",0);}
    }
    interface Listen {String run() throws Exception;}
    static double capture(MonitorProtocol.Exchange cmd,Listen listen,MonitorProtocol.Pause pause,java.util.function.Consumer<String> trace)throws Exception{
        return capture(cmd,listen,pause,trace,()->true);
    }
    static double capture(MonitorProtocol.Exchange cmd,Listen listen,MonitorProtocol.Pause pause,java.util.function.Consumer<String> trace,java.util.function.BooleanSupplier gate)throws Exception{
        boolean supported=true;
        // Temporary protocol, then silent CAN monitor only. No raw CAN transmission.
        for(String command:new String[]{"ATTP6","ATCSM1","ATCAF0","ATH1","ATD0","ATS1","ATCRA4B2"}){
            if(!gate.getAsBoolean()){supported=false;break;}
            String r=cmd.command(command);
            trace.accept(command+" : "+trace(r));
            if(r==null||!r.trim().equalsIgnoreCase("OK")){supported=false;break;}
        }
        double value=Double.NaN;
        if(supported&&gate.getAsBoolean()){
            String reply=listen.run();
            trace.accept("ATMA : "+trace(reply));
            value=canPressure(reply);
        }
        // Restore only when transport returned its prompt. On exception the caller
        // closes the transport instead of sending a command into an active monitor.
        MonitorProtocol.initialize(cmd,pause);
        trace.accept("Ripristino configurazione FAP: OK");
        return value;
    }
    static String canDisplay(java.util.Map<String,?> p,boolean connected,long now){
        return SampleGap.label(p,"oil_can",now,display(p,connected,now,"oil_can_value","bar"),"— bar");
    }
    static String display(java.util.Map<String,?> p,boolean connected,long now,String key,String unit){
        boolean detail=detailField(key);
        if(!detail && Boolean.TRUE.equals(p.get("oil_can_gap")) && !"oil_can_value".equals(key))return "— "+unit;
        Object stamp=p.get(detail?"oil_detail_time":"oil_can_time"),v=p.get(key);
        Object epoch=p.get("oil_epoch"),sample=p.get(detail?"oil_detail_epoch":"oil_sample_epoch");
        boolean eligible=Boolean.TRUE.equals(p.get("oil_read"))&&!Boolean.TRUE.equals(p.get("regen_active"))&&!Boolean.TRUE.equals(p.get("dtc_busy"))&&(!(p.get("dtc_request") instanceof Long)||(Long)p.get("dtc_request")==0L)&&ExtraSensors.tankProfile(p).equals(p.get(detail?"oil_detail_profile":"oil_profile"))&&java.util.Objects.equals(epoch==null?0L:epoch,sample);
        long limit=detail?DETAIL_DATA_MS:Boolean.TRUE.equals(p.get("oil_can_auto_sample"))?Math.max(FRESH_MS,2*autoInterval(p)+15000L):FRESH_MS;
        return eligible&&stamp instanceof Long&&v instanceof String&&PollSchedule.fresh(true,connected,(Long)stamp,now,limit)?(String)v:"— "+unit;
    }
    static boolean fresh(boolean enabled,boolean connected,long stamp,long now){
        return enabled&&connected&&stamp>0&&now>=stamp&&now-stamp<FRESH_MS;
    }
    static String trace(String reply){
        if(reply==null)return "Risposta assente";
        return reply.length()>512?reply.substring(0,512)+"…":reply;
    }
}
