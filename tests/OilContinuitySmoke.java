package it.stelvio.dpf;
import java.util.*;
import java.nio.file.*;

public class OilContinuitySmoke {
    static void check(boolean ok){if(!ok)throw new AssertionError();}
    public static void main(String[] args)throws Exception{
        String code=Files.readString(Path.of("app/src/main/java/it/stelvio/dpf/MonitorService.java"));
        int begin=code.indexOf("putBoolean(\"oil_can_busy\",true)");
        int end=code.indexOf("poll.resetFap()",begin);
        String capture=code.substring(begin,end);
        check(capture.contains("OilProbe.capture("));
        Map<String,Object> p=new HashMap<>();
        long t=100000L;
        for(String k:new String[]{"updated","clog_updated","metrics_updated","pressure_updated","km_time"}){
            check(!capture.contains("\""+k+"\""));
            p.put(k,t);
        }
        p.put("connected",true);p.put("status","Monitoraggio attivo");
        p.put("clog","90,4 %");p.put("progress","0,0 %");p.put("temp","145,8 °C");
        p.put("pressure","8,0 mbar");p.put("km","245,0 km");
        for(int i=0;i<5;i++){
            p.put("oil_can_busy",true);
            for(long delay=0;delay<=OilProbe.AUTO_WINDOW_MS;delay+=500){
                CarDashboard a=new CarDashboard(p,true,t+delay);
                check(a.state==CarDashboard.State.NORMAL&&a.clog.equals(p.get("clog"))&&a.progress.equals(p.get("progress")));
                check(a.temp.equals(p.get("temp"))&&a.pressure.equals(p.get("pressure"))&&a.distance.equals(p.get("km")));
            }
            p.put("oil_can_busy",false);
            PollSchedule poll=new PollSchedule();
            for(int j=0;j<8;j++)poll.mark(j,t);
            poll.resetFap();
            for(int j:new int[]{0,1,6,7})check(poll.due(j,t));
            t+=15000;
            for(String k:new String[]{"updated","clog_updated","metrics_updated","pressure_updated","km_time"})p.put(k,t);
            p.put("clog",(91+i)+",0 %");
        }
        p.put("oil_can_busy",true);
        check(new CarDashboard(p,true,t+35000).clog.equals("—"));
        p.put("connected",false);
        CarDashboard lost=new CarDashboard(p,true,t+100);
        check(lost.state==CarDashboard.State.WAITING&&lost.progress.equals("—")&&lost.pressure.equals("—"));
        System.out.println("OilContinuitySmoke OK");
    }
}
