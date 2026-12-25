package it.stelvio.dpf;
import java.util.*;
public class OilRunningSmoke {
    static void check(boolean ok){if(!ok)throw new AssertionError();}
    public static void main(String[] args){
        Map<String,Object> p=new HashMap<>();
        check(!OilProbe.automaticWindow(p));
        p.put("oil_read",true);
        p.put("rpm","1850 rpm");
        check(OilProbe.automaticWindow(p));
        check(!OilProbe.autoDue(0,4999,OilProbe.autoInterval(p)));
        check(OilProbe.autoDue(0,5000,OilProbe.autoInterval(p)));
        for(String flag:new String[]{"regen_active","dtc_busy","oil_auto_blocked"}){
            p.put(flag,true);check(!OilProbe.automaticWindow(p));p.remove(flag);
        }
        for(String flag:new String[]{"dtc_request"}){
            p.put(flag,5000L);check(!OilProbe.automaticWindow(p));p.remove(flag);
        }
        p.put("oil_auto",false);p.put("oil_can_request",120L);check(OilProbe.automaticWindow(p));
        p.put("oil_auto_blocked",true);check(OilProbe.detailWindow(p));p.remove("oil_auto_blocked");
        OilProbe.Details d=new OilProbe.Details();
        int n=0;
        for(String raw:new String[]{"62194E0231","623813F0A3","622001166BFD","62380E161BA6","6238100B04"}){
            check(d.due(n,"car"));check(raw.startsWith("62"+d.request().substring(2)));
            check(d.accept(raw,n)==(n==4));n++;
        }
        check(d.level().equals("56,1 mm")&&d.degrade().equals("94,0 %")&&d.since().equals("2057 km")&&d.remaining().equals("28200 km"));
        check(!d.due(60003,"car")&&d.due(60004,"car"));
        d.accept("NO DATA",60005);check(d.due(60006,"other")&&d.request().equals("22194E"));
        d.accept("NO DATA",60007);check(d.level().equals("— mm"));
        check(d.due(160000,"other")&&d.request().equals("22194E"));
        p.put("oil_detail_time",1000L);p.put("oil_detail_epoch",0L);p.put("oil_detail_profile",ExtraSensors.tankProfile(p));p.put("oil_level","56,1 mm");
        check(OilProbe.display(p,true,2000L,"oil_level","mm").equals("56,1 mm"));
        check(OilProbe.display(p,true,182000L,"oil_level","mm").equals("— mm"));
        p.put("oil_read",false);check(!OilProbe.detailWindow(p));p.put("oil_read",true);
        p.put("oil_auto",true);check(OilProbe.automaticWindow(p));
        p.put("oil_profile",ExtraSensors.tankProfile(p));p.put("oil_sample_epoch",0L);
        p.put("oil_can_value","2,3 bar");p.put("oil_can_auto_sample",true);p.put("oil_can_time",1000L);
        check(OilProbe.canDisplay(p,true,2000L).equals("2,3 bar"));
        check(OilProbe.canDisplay(p,false,2000L).equals("— bar"));
        check(OilProbe.canDisplay(p,true,36001L).equals("— bar"));
        p.put("regen_active",true);check(OilProbe.canDisplay(p,true,2000L).equals("— bar"));
        p.remove("regen_active");p.put("oil_auto_blocked",true);
        OilProbe.Recovery r=new OilProbe.Recovery();
        for(long t=0;t<60000;t+=5000)check(!r.ready(p,true,t));
        check(r.ready(p,true,60000));
        p.put("oil_retry_used",true);
        for(long t=60000;t<150000;t+=5000)check(!r.ready(p,true,t));
        p.remove("oil_retry_used");
        for(String flag:new String[]{"regen_active","dtc_busy"}){
            p.put(flag,true);check(!r.ready(p,true,0));p.remove(flag);
            for(long t=5000;t<=60000;t+=5000)check(!r.ready(p,true,t));
            check(!r.ready(p,false,65000));
        }
        check(!r.ready(p,true,0));check(!r.ready(p,true,60000));
        p.put("oil_read",false);check(!r.ready(p,true,65000));
        System.out.println("OilRunningSmoke OK");
    }
}
