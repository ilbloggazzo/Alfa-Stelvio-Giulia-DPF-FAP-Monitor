package it.stelvio.dpf;
import java.util.*;
public class OilRetrySmoke {
 static void check(boolean test){if(!test)throw new AssertionError();}
 static void run(Map<String,Object> p,long wait){
    OilProbe.Recovery r=new OilProbe.Recovery();
    check(OilProbe.Recovery.waitMs(p)==wait);
    for(long t=0;t<wait;t+=5000)check(!r.ready(p,true,t));
    check(r.ready(p,true,wait));
 }
 public static void main(String[] args){
    Map<String,Object> p=new HashMap<>();
    p.put("oil_read",true);p.put("oil_auto_blocked",true);
    run(p,60000);
    p.put("oil_retry_used",true);run(p,120000);
    p.put("oil_retry_stage",2);run(p,300000);
    for(String k:new String[]{"regen_active","dtc_busy","dtc_request","oil_read","oil_auto_blocked"}){
        OilProbe.Recovery r=new OilProbe.Recovery();
        for(long t=0;t<300000;t+=5000)check(!r.ready(p,true,t));
        Map<String,Object> unsafe=new HashMap<>(p);
        unsafe.put(k,k.equals("dtc_request")?1L:!(k.equals("oil_read")||k.equals("oil_auto_blocked")));
        check(!r.ready(unsafe,true,300000));check(!r.ready(p,true,305000));
    }
    p.remove("oil_retry_used");p.remove("oil_retry_stage");run(p,60000);
    System.out.println("OilRetrySmoke OK");
 }
}
