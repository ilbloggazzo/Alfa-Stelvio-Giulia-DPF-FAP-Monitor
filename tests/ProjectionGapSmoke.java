package it.stelvio.dpf;
import java.util.*;
public class ProjectionGapSmoke {
 static void check(boolean ok){if(!ok)throw new AssertionError();}
 static CarDashboard show(ProjectionGap g,Map<String,Object> p,boolean alive,long now){
    return g.previous(p,new CarDashboard(p,alive,now),now);
 }
 public static void main(String[] args){
    long t=100000;
    Map<String,Object> p=new HashMap<>();
    p.put("connected",true);p.put("status","Monitoraggio attivo");
    p.put("progress","0,0 %");p.put("clog","45,3 %");p.put("soc","42 %");
    p.put("temp","338,8 °C");p.put("pressure","40,0 mbar");p.put("km","63,0 km");
    for(String k:new String[]{"updated","clog_updated","soc_time","pressure_updated","metrics_updated","km_time"})p.put(k,t);
    Map<String,Object> fail=new HashMap<>();
    fail.put("connected",false);fail.put("aa_first_miss",t+3000);
    ProjectionGap g=new ProjectionGap();
    check(show(g,fail,true,t+3000)==null);
    check(show(g,p,true,t)==null);
    CarDashboard old=show(g,fail,true,t+3000);
    check(old!=null && old.clog.equals(p.get("clog")) && old.batteryPercent==42 && old.temp.equals(p.get("temp")) && old.distance.equals(p.get("km")) && old.pressure.equals(p.get("pressure")));
    check(show(g,fail,true,t+7999)!=null);
    check(show(g,fail,true,t+8000)==null);
    show(g,p,true,t);check(show(g,fail,false,t+4000)==null);
    show(g,p,true,t);check(show(g,new HashMap<>(),true,t+4000)==null);
    show(g,p,true,t);check(show(g,Map.of("connected",false),true,t+4000)==null);
    show(g,p,true,t);check(show(g,Map.of("connected",false,"aa_first_miss",t+34000),true,t+35000)==null);
    show(g,p,true,t);check(show(g,Map.of("connected",false,"aa_first_miss",t+3000,"model","Giulia"),true,t+4000)==null);
    show(g,p,true,t);check(show(g,fail,true,t+3100)!=null);
    Map<String,Object> next=new HashMap<>(p);next.put("clog","45,4 %");next.put("updated",t+6000);
    check(show(g,next,true,t+6000)==null && new CarDashboard(next,true,t+6000).clog.equals("45,4 %"));
    System.out.println("ProjectionGapSmoke OK");
 }
}
