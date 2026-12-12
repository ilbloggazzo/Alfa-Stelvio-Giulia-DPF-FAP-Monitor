package it.stelvio.dpf;
import java.util.*;
public class MonitorProtocolSmoke {
  static void check(boolean value){if(!value)throw new AssertionError();}
  public static void main(String[] args)throws Exception{
    List<String> sent=new ArrayList<>();
    // Same initialization at initial connect and after a diagnostic transaction.
    MonitorProtocol.Exchange e=command->{sent.add(command);return command.equals("ATZ")?"ELM327 v1.5":"OK";};
    List<String> expected=List.of("ATZ","pause","ATE0","ATL0","ATS0","ATH0","ATSP7","ATCAF1","ATCP18","ATSHDA10F1");
    for(int i=0;i<2;i++){sent.clear();MonitorProtocol.initialize(e,()->sent.add("pause"));check(sent.equals(expected));check(!sent.contains("04"));}
    sent.clear();try{MonitorProtocol.initialize(c->{sent.add(c);return c.equals("ATH0")?"?":"OK";},()->{});throw new AssertionError();}catch(java.io.IOException expectedFailure){check(!sent.contains("ATSP7")&&!sent.contains("04"));}
    System.out.println("MonitorProtocolSmoke OK");
  }
}
