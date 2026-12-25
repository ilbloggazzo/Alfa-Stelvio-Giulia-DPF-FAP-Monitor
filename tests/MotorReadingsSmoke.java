package it.stelvio.dpf;
import java.util.*;
public class MotorReadingsSmoke {
 static void check(boolean b){if(!b)throw new AssertionError();}
 public static void main(String[] args){
  Map<String,Object> p=new HashMap<>();
  long t=1000000L;
  p.put("connected",true);p.put("show_extra",false);p.put("extra_sensors",true);p.put("oil_read",true);
  p.put("rpm","797,0 rpm");p.put("coolant","87,0 °C");p.put("volts","14,2 V");p.put("soc","79 %");
  p.put("adblue","72,55 %");p.put("oil_can_value","2,6 bar");p.put("oil_level","48,9 mm");
  for(String k:new String[]{"rpm","coolant","volts","soc","adblue","oil_can","oil_detail"})p.put(k+"_time",t);
  for(String k:new String[]{"oil","oil_detail","adblue"})p.put(k+"_profile",ExtraSensors.tankProfile(p));
  p.put("oil_sample_epoch",0L);p.put("oil_detail_epoch",0L);
  MotorReadings v=new MotorReadings(p,true,false,t+2000);
  check(v.showSensors(p)&&v.rpm.equals(p.get("rpm"))&&v.coolant.equals(p.get("coolant"))&&v.volts.equals(p.get("volts")));
  check(v.charge==79&&v.pressure.equals(p.get("oil_can_value"))&&v.level.equals(p.get("oil_level"))&&v.tank.value().equals("72,55%")&&!v.tank.recent);
  v=new MotorReadings(p,true,false,t+200000);
  check(!v.showSensors(p)&&v.pressure.startsWith("—")&&v.level.startsWith("—")&&Double.isNaN(v.charge));
  p.put("extra_sensors",false);v=new MotorReadings(p,true,false,t);
  check(v.volts.equals("14,2 V")&&v.rpm.startsWith("—")&&v.coolant.startsWith("—"));
  p.put("model","Giulia");v=new MotorReadings(p,true,false,t);
  check(!v.tank.valid()&&v.pressure.startsWith("—")&&v.level.startsWith("—"));
  p.remove("model");p.put("connected",false);v=new MotorReadings(p,true,true,t);
  check(!v.linked&&v.pressure.startsWith("—")&&v.volts.startsWith("—")&&v.tank.valid()&&!v.tank.recent);
  p.put("connected",true);p.put("regen_active",true);v=new MotorReadings(p,true,false,t);
  check(v.pressure.startsWith("—")&&v.level.startsWith("—"));
  System.out.println("MotorReadingsSmoke OK");
 }
}
