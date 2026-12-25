package it.stelvio.dpf;
import java.util.*;
public class EngineGapSmoke {
 static void check(boolean ok){if(!ok)throw new AssertionError();}
 public static void main(String[] args){
  long t=100000;
  Map<String,Object> p=new HashMap<>();
  p.put("connected",false);p.put("aa_first_miss",t);p.put("last_connection",50000L);
  p.put("display_session",50000L);p.put("display_profile",ExtraSensors.tankProfile(p));
  p.put("oil_read",true);p.put("oil_sample_epoch",0L);p.put("oil_profile",ExtraSensors.tankProfile(p));
  p.put("oil_can_value","2,6 bar");p.put("oil_can_time",t-11000);
  for(long i=0;i<5000;i+=250){
   boolean held=ProjectionGap.engineGap(p,true,t+i);
   check(held && OilProbe.canDisplay(p,held,t+i).equals("2,6 bar"));
   check(new CarDashboard(p,true,t+i).state==CarDashboard.State.WAITING);
  }
  check(!ProjectionGap.engineGap(p,true,t+5000)&&!ProjectionGap.engineGap(p,false,t)&&!ProjectionGap.engineGap(p,true,t-1));
  p.put("regen_active",true);check(OilProbe.canDisplay(p,true,t).equals("— bar"));
  for(String k:new String[]{"address","model","transport","profile_since","dtc_busy","dtc_request","last_connection","connected"}){
    Map<String,Object> q=new HashMap<>(p);q.put(k,k.equals("dtc_request")||k.equals("last_connection")?1L:true);
    check(!ProjectionGap.engineGap(q,true,t+500));
  }
  p.remove("aa_first_miss");check(!ProjectionGap.engineGap(p,true,t+3000));
  System.out.println("EngineGapSmoke OK");
 }
}
