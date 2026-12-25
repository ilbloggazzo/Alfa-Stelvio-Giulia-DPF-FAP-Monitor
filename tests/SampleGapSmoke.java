package it.stelvio.dpf;
import java.util.*;
public class SampleGapSmoke {
 static void check(boolean b){if(!b)throw new AssertionError();}
 public static void main(String[] args){
    Map<String,Object> p=new HashMap<>();
    p.put("oil_read",true);p.put("oil_profile",ExtraSensors.tankProfile(p));p.put("oil_sample_epoch",0L);
    p.put("oil_can_value","2,3 bar");p.put("oil_can_time",1000L);p.put("oil_can_gap",true);
    check(OilProbe.canDisplay(p,true,13000).equals("2,3 bar (-12s)"));
    check(OilProbe.canDisplay(p,true,26000).equals("— bar"));
    check(OilProbe.canDisplay(p,false,13000).equals("— bar"));
    for(String flag:new String[]{"regen_active","dtc_busy"}){
        p.put(flag,true);check(OilProbe.canDisplay(p,true,13000).equals("— bar"));p.remove(flag);
    }
    check(!SampleGap.keep(1000,12000,true,true));
    check(!SampleGap.keep(1000,12000,true,false));
    check(!SampleGap.keep(0,12000,false,false));
    for(String k:new String[]{"rpm","coolant"}){
        p.put(k+"_gap",true);p.put(k+"_time",1000L);
        check(SampleGap.label(p,k,17000,"X","—").equals("X (-16s)"));
        check(SampleGap.label(p,k,61000,"X","—").equals("—"));
        p.remove(k+"_gap");check(SampleGap.label(p,k,17000,"Y","—").equals("Y"));
    }
    System.out.println("SampleGapSmoke OK");
 }
}
