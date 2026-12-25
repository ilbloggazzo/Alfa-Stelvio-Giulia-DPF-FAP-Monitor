package it.stelvio.dpf;
import java.util.*;
public class DirectReadSmoke {
 static void check(boolean b){if(!b)throw new AssertionError();}
 public static void main(String[] args)throws Exception{
    EngineSensors e=new EngineSensors();
    List<String> sent=new ArrayList<>();
    AdblueQuery.Exchange x=c->{sent.add(c);switch(c){
      case "010C":return "410C0C74";
      case "0105":return "41057F";
      case "0185":return "18DAF101100C418504000000\r18DAF1012100B900000000";
      case "22380B":return "62380B0000";
      default:return "OK";
    }};
    for(int i=0;i<3;i++){
      check(e.read(x,true,new StringBuilder())==797);
      check(new FapCheck(()->x.command("22380B"),null).progress==0);
      check(e.read(x,false,new StringBuilder())==87);
      check(new FapCheck(()->x.command("22380B"),null).progress==0);
    }
    check(sent.size()==12&&!sent.contains("ATSHDB33F1")&&!sent.contains("ATH1"));
    sent.clear();
    check(Math.abs(AdblueQuery.read(x,AdblueQuery.INITIAL_DIRECT,t->{})-72.54901960784314)<0.00001);
    check(sent.equals(List.of("ATH1","ATSHDA01F1","0185","ATSHDA10F1","ATH0")));
    check(new FapCheck(()->x.command("22380B"),null).progress==0);
    for(int k=0;k<2;k++)check(Double.isNaN(e.read(c->"NO DATA",true,new StringBuilder())));
    check(!e.directFor(true)&&e.directFor(false));
    sent.clear();
    check(e.read(c->{sent.add(c);return c.equals("010C")?"18DAF10104410C0C7A\r18DAF11004410C0C74\r18DAF11804410C0C74":"OK";},true,new StringBuilder())==797);
    check(sent.equals(List.of("ATH1","ATSHDB33F1","010C","ATSHDA10F1","ATH0")));
    System.out.println("DirectReadSmoke OK");
 }
}
