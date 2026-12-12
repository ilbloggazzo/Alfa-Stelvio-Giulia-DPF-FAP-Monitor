package it.stelvio.dpf;
import java.util.Locale;
final class ExtraSensors {
    // IBS SOC: community-documented DID 19BD, header DA10F1; not yet vehicle validated.
    static double soc(String reply){double v=Decoder.read(reply,"2219BD",1,1,0);return Double.isFinite(v)&&v>=0&&v<=100?v:Double.NaN;}
    static boolean batteryFresh(boolean enabled,boolean connected,long time,long now){return enabled&&connected&&time>0&&now>=time&&now-time<PollSchedule.BATTERY_FRESH_MS;}
    static double percent(String s){if(!CarReading.validPercent(s,100))return Double.NaN;return Double.parseDouble(s.substring(0,s.lastIndexOf('%')).trim().replace(',','.'));}
    static String tankProfile(java.util.Map<String,?> p){
        Object model=p.get("model"), address=p.get("address"), since=p.get("profile_since"), transport=p.get("transport");
        return (model==null?"Stelvio":model)+"|"+(address==null?"":address)+"|"+(since==null?0:since)+"|"+(transport==null?"ble":transport);
    }
    /** A tank sample has its own freshness, independent of FAP progress/soot. */
    static final class TankReading {
        final double level; final long time; final boolean recent, enabled, connected, attempted;
        TankReading(java.util.Map<String,?> p,boolean alive,long now){
            enabled=!Boolean.FALSE.equals(p.get("adblue_read"));
            connected=alive&&Boolean.TRUE.equals(p.get("connected"));
            Object stamp=p.get("adblue_time"), attempt=p.get("adblue_attempt_time"), raw=p.get("adblue");
            time=stamp instanceof Long?(Long)stamp:0L;
            long lastAttempt=attempt instanceof Long?(Long)attempt:0L;
            attempted=lastAttempt>0;
            level=enabled&&time>0&&now>=time&&tankProfile(p).equals(p.get("adblue_profile"))&&raw instanceof String?percent((String)raw):Double.NaN;
            recent=Double.isFinite(level)&&Boolean.TRUE.equals(p.get("adblue_live"))&&!Boolean.TRUE.equals(p.get("regen_active"))&&lastAttempt<=time&&PollSchedule.fresh(enabled,connected,time,now,PollSchedule.freshLimit(6,PollSchedule.values(p)));
        }
        boolean valid(){return Double.isFinite(level);}
        String value(){return valid()?String.format(Locale.ITALIAN,"%.2f%%",level):"— %";}
        String note(){return !enabled?"Lettura disattivata":valid()?(recent?"Livello rilevato":"Ultima lettura valida · non in tempo reale"):!connected?"In attesa di dati ECU":attempted?"Dato non disponibile · consulta Registro diagnostico":"In attesa della prima lettura";}
        String carText(){return "AdBlue: "+value()+(valid()&&!recent?" · ultimo dato":"");}
    }
    // SAE J1979 service 01 PID 85: 10 data bytes A..J. A bit 2 supports level; F * 100/255.
    static double adblue(String reply){
        if(reply==null)return Double.NaN;
        StringBuilder numbered=new StringBuilder();int expected=0;boolean numberedValid=true;
        for(String line:reply.toUpperCase(Locale.ROOT).split("[\\r\\n]+")){
            String s=line.replaceAll("\\s+","");
            if(s.matches("4185[0-9A-F]{20}"))return adbluePayload(s);
            if(s.matches("[0-9A-F]:[0-9A-F]+")){
                int index=Integer.parseInt(s.substring(0,1),16);if(index!=expected++||s.length()%2!=0){numberedValid=false;break;}numbered.append(s.substring(2));
            }
        }
        return numberedValid&&numbered.toString().matches("4185[0-9A-F]{20}")?adbluePayload(numbered.toString()):Double.NaN;
    }
    // ISO-TP with ATH1: separate each responder, check length and consecutive-frame order.
    // The user's Car Scanner capture reports 77.65% from 18DAF101, not 18DAF110.
    private static final class IsoTp {
        final int length; int sequence=1; boolean invalid; final StringBuilder data=new StringBuilder();
        IsoTp(int length,String first){this.length=length;data.append(first);}
        void next(int seq,String body){
            if(invalid||data.length()>=length*2||seq!=(sequence&15)){invalid=true;return;}
            sequence++;data.append(body);
        }
        double value(){
            if(invalid||length!=12||data.length()<length*2)return Double.NaN;
            String payload=data.substring(0,length*2);
            return payload.matches("4185[0-9A-F]{20}")?adbluePayload(payload):Double.NaN;
        }
    }
    static double adblueCan(String reply){return adblueCan(reply,false);}
    static double adblueTank01(String reply){return adblueCan(reply,true);}
    private static double adblueCan(String reply,boolean requireTank01){
        if(reply==null)return Double.NaN;
        java.util.Map<String,IsoTp> frames=new java.util.LinkedHashMap<>();
        for(String line:reply.toUpperCase(Locale.ROOT).split("[\\r\\n]+")){
            String s=line.replaceAll("\\s+","");
            if(!s.matches("18DAF1[0-9A-F]{2}[0-9A-F]{4,16}")||s.length()%2!=0)continue;
            String id=s.substring(0,8),body=s.substring(8);
            int pci=Integer.parseInt(body.substring(0,2),16),type=pci>>4;
            if(type==1){
                int length=Integer.parseInt(body.substring(0,4),16)&4095;
                if(length==12&&body.length()==16)frames.put(id,new IsoTp(length,body.substring(4)));
                else frames.remove(id);
            }else if(type==2){
                IsoTp f=frames.get(id);if(f!=null)f.next(pci&15,body.substring(2));
            }
        }
        // Prefer ECU 01 when present; don't silently replace an incomplete preferred answer.
        if(frames.containsKey("18DAF101"))return frames.get("18DAF101").value();
        if(requireTank01)return Double.NaN;
        double value=Double.NaN;int valid=0;
        for(IsoTp f:frames.values()){double v=f.value();if(Double.isFinite(v)){value=v;valid++;}}
        return valid==1?value:Double.NaN;
    }
    static boolean adblueFresh(boolean enabled,boolean connected,long time,long now){return enabled&&connected&&time>0&&now>=time&&now-time<240000L;}
    private static double adbluePayload(String s){int flags=Integer.parseInt(s.substring(4,6),16);return (flags&4)!=0?Integer.parseInt(s.substring(14,16),16)*100.0/255:Double.NaN;}
    static double voltage(String r){for(String l:r.split("[\\r\\n]+")){String s=l.trim().toUpperCase(Locale.ROOT);if(s.matches("[0-9]{1,2}(\\.[0-9]{1,3})?\\s*V")){double v=Double.parseDouble(s.replace("V","").trim());if(v>=0&&v<=30)return v;}}return Double.NaN;}
    static double mode01(String reply,String pid,int count,double scale,double offset){String prefix="41"+pid;for(String line:reply.toUpperCase(Locale.ROOT).split("[\\r\\n]+")){String s=line.replaceAll("\\s+","");if(!s.matches("[0-9A-F]+")||!s.startsWith(prefix)||s.length()<prefix.length()+2*count||s.length()%2!=0)continue;int n=0;for(int i=0;i<count;i++)n=n*256+Integer.parseInt(s.substring(prefix.length()+2*i,prefix.length()+2*i+2),16);return n*scale+offset;}return Double.NaN;}
}
