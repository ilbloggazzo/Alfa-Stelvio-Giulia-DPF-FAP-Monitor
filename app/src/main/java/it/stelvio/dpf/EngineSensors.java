package it.stelvio.dpf;

import java.io.IOException;
import java.util.List;

/** Only for the optional dashboard sensors. Never used for diagnostic interlocks. */
final class EngineSensors {
    // Start on the existing FAP engine header, with an independent fallback for each PID.
    private final boolean[] direct={true,true};
    boolean directFor(boolean rpm){return direct[rpm?0:1];}
    private final boolean[] proven=new boolean[2];
    private int next;
    private boolean yieldOil;
    void oilTurn(){yieldOil=true;}
    boolean deferOil(boolean enabled, boolean soc, PollSchedule poll,long now){
        return enabled && yieldOil && (poll.due(4,now)||poll.due(5,now)||poll.due(2,now)||(soc&&poll.due(3,now)));
    }
    // Return the existing extra slot index. Alternate even on NO DATA.
    int choose(boolean enabled, boolean soc, PollSchedule poll,long now){
        if(!enabled)return -1;
        for(int i=0;i<4;i++){
            int n=(next+i)%4;
            if(n==3&&!soc)continue;
            if(poll.due(n<2?4+n:n,now)){next=(n+1)%4;yieldOil=false;return n<2?n+1:n==2?0:3;}
        }
        return -1;
    }
    private static boolean ok(String s){return s!=null && "OK".equalsIgnoreCase(s.trim());}
    static double decode(String raw,boolean rpm,boolean physical){
        if(raw==null)return Double.NaN;
        String pid=rpm?"0C":"05";
        DtcDiagnostics.Replies replies=DtcDiagnostics.parse(raw);
        for(String ecu:new String[]{DtcDiagnostics.MOTOR,"18DAF101"}){
            if(physical && !ecu.equals(DtcDiagnostics.MOTOR))continue;
            List<String> values=replies.payloads.get(ecu);
            if(values==null||replies.incomplete.contains(ecu))continue;
            for(String s:values)if(s.startsWith("41"+pid)&&s.length()==(rpm?8:6))
                return ExtraSensors.mode01(s,pid,rpm?2:1,rpm?.25:1,rpm?0:-40);
        }
        if(physical)return ExtraSensors.mode01(raw.replace(">",""),pid,rpm?2:1,rpm?.25:1,rpm?0:-40);
        return Double.NaN;
    }
    static String send(AdblueQuery.Exchange e,String cmd,StringBuilder log)throws Exception{
        log.append(cmd).append("=");
        String raw=e.command(cmd);
        String clean=String.valueOf(raw).trim().replaceAll("[\\r\\n]+"," / ");
        log.append(clean,0,Math.min(clean.length(),180)).append(" ");
        return raw;
    }
    double read(AdblueQuery.Exchange e,boolean rpm,StringBuilder log)throws Exception{
        int i=rpm?0:1;
        String pid=rpm?"010C":"0105";
        boolean physical=direct[i];
        double result=Double.NaN;
        try{
            if(physical)result=decode(send(e,pid,log),rpm,true);
            else try{
                if(ok(send(e,"ATH1",log)) && ok(send(e,DtcDiagnostics.FUNCTIONAL,log)))
                    result=decode(send(e,pid,log),rpm,false);
            }finally{
                try{
                    if(!ok(send(e,DtcDiagnostics.PHYSICAL,log)))throw new IOException("Ripristino indirizzo FAP fallito");
                }finally{
                    if(!ok(send(e,"ATH0",log)))throw new IOException("Ripristino formato FAP fallito");
                }
            }
            if(Double.isFinite(result))proven[i]=true;
            else if(proven[i])proven[i]=false; // retry the known working address once
            else direct[i]=!physical;
            return result;
        }catch(Exception ex){log.append("Errore ").append(ex.getClass().getSimpleName());throw ex;}
    }
}
