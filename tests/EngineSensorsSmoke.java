package it.stelvio.dpf;
import java.util.*;
import java.io.IOException;
public class EngineSensorsSmoke{
 static void check(boolean b){if(!b)throw new AssertionError();}
 public static void main(String[] args)throws Exception{
    EngineSensors e=new EngineSensors();
    PollSchedule p=new PollSchedule();
    check(e.choose(false,true,p,0)==-1);
    e.oilTurn();check(e.deferOil(true,true,p,0));
    check(e.choose(true,true,p,0)==1);p.mark(4,0);
    check(!e.deferOil(true,true,p,1));
    e.oilTurn();check(e.deferOil(true,true,p,2));
    check(e.choose(true,true,p,2)==2);p.mark(5,2);
    check(e.choose(true,true,p,4)==0);p.mark(2,4);
    check(e.choose(true,true,p,6)==3);p.mark(3,6);
    check(e.choose(true,true,p,14999)==-1);
    check(e.choose(true,true,p,15000)==1);
    List<String> sent=new ArrayList<>();
    AdblueQuery.Exchange x=c->{sent.add(c);return c.equals("010C")?"18DAF101037F0111\r18DAF11004410C0C80000000":c.equals("0105")?"18 DA F1 01 03 41 05 82 00 00 00 00":"OK";};
    // Unsupported physical replies select functional mode on the next scheduled slot.
    for(boolean rpm:new boolean[]{true,false})
        check(Double.isNaN(e.read(c->"NO DATA",rpm,new StringBuilder())));
    check(e.read(x,true,new StringBuilder())==800);
    check(sent.equals(List.of("ATH1","ATSHDB33F1","010C","ATSHDA10F1","ATH0")));
    check(e.read(x,false,new StringBuilder())==90);
    check(Double.isNaN(e.read(c->c.equals("010C")?"NO DATA":"OK",true,new StringBuilder())));
    sent.clear();
    check(Double.isNaN(e.read(c->{sent.add(c);return c.equals("010C")?"NO DATA":"OK";},true,new StringBuilder())));
    check(sent.contains("ATSHDB33F1"));
    check(e.read(c->{check(c.equals("010C"));return "41 0C 0F A0";},true,new StringBuilder())==1000);
    check(Double.isNaN(EngineSensors.decode("18DAF12203410582",false,false)));
    check(Double.isNaN(EngineSensors.decode("18DAF11004410C01",true,false)));
    sent.clear();
    try{e.read(c->{sent.add(c);if(c.equals("0105"))throw new IOException();return "OK";},false,new StringBuilder());throw new AssertionError();}catch(IOException ok){}
    check(sent.subList(sent.size()-2,sent.size()).equals(List.of("ATSHDA10F1","ATH0")));
    System.out.println("EngineSensorsSmoke OK");
 }
}
