package it.stelvio.dpf;
import java.util.*;
public class DtcSmoke {
  static void check(boolean value){if(!value)throw new AssertionError();}
  static String sf(String ecu,String payload){return ecu+String.format(Locale.ROOT,"%02X",payload.length()/2)+payload;}
  public static void main(String[] args)throws Exception{
    String m=DtcDiagnostics.MOTOR, a="18DAF101";
    check(DtcDiagnostics.code("2002").equals("P2002"));check(DtcDiagnostics.code("C100").equals("U0100"));check(DtcDiagnostics.code("4001").equals("C0001"));check(DtcDiagnostics.code("8001").equals("B0001"));
    check(DtcDiagnostics.codes("4300",3).isEmpty());check(DtcDiagnostics.codes("43012002",3).equals(List.of("P2002")));check(DtcDiagnostics.codes("43022002",3)==null);check(DtcDiagnostics.codes("43010000",3)==null);
    // Interleaved ISO-TP data: ECU motor has 4 confirmed DTC, other ECU has 1.
    String multi=m+"100A430420022453\r"+sf(a,"4301C100")+"\r"+m+"2124630401000000";
    DtcDiagnostics.Scan scan=new DtcDiagnostics.Scan();scan.accept(0,3,multi);check(scan.complete[0]&&scan.totals[0]==5&&scan.motorStored&&scan.motorClearable==4);
    scan.accept(1,7,sf(m,"4700"));check(scan.motorPending&&scan.complete[1]);scan.accept(2,10,sf(m,"4A012002"));check(scan.totals[2]==1&&scan.motorClearable==4);
    DtcDiagnostics.Scan bad=new DtcDiagnostics.Scan();bad.accept(0,3,m+"100A430420022453\r"+m+"2224630401000000");check(!bad.complete[0]&&!bad.motorStored&&bad.summary(0).contains("parziale"));
    DtcDiagnostics.Scan no=new DtcDiagnostics.Scan();no.accept(0,3,"NO DATA");check(!no.complete[0]&&!no.motorStored);no.accept(1,7,sf(m,"7F0733"));check(!no.complete[1]&&no.report().contains("Accesso negato"));
    // A valid motor DTC in either standard mode is sufficient to request a fresh guarded erase;
    // lack of an optional response is not interpreted as zero DTC.
    DtcDiagnostics.Scan partial=new DtcDiagnostics.Scan();partial.accept(0,3,sf(m,"430124D1"));partial.accept(1,7,"NO DATA");check(partial.hasClearableMotor()&&!partial.motorPending);
    DtcDiagnostics.Scan pending=new DtcDiagnostics.Scan();pending.accept(0,3,"NO DATA");pending.accept(1,7,sf(m,"470124D1"));check(pending.hasClearableMotor());
    DtcDiagnostics.Scan permanent=new DtcDiagnostics.Scan();permanent.accept(0,3,sf(m,"4300"));permanent.accept(1,7,sf(m,"4700"));permanent.accept(2,10,sf(m,"4A0124D1"));check(!permanent.hasClearableMotor());
    DtcDiagnostics.Scan other=new DtcDiagnostics.Scan();other.accept(0,3,sf(a,"430124D1"));check(!other.hasClearableMotor());
    check(DiagnosticGate.scanRecent(42,42,100000,100001));check(!DiagnosticGate.scanRecent(42,41,100000,100001));check(!DiagnosticGate.scanRecent(42,42,100000,400001));check(!DiagnosticGate.scanRecent(42,42,100000,99999));
    List<String> commands=new ArrayList<>();
    DtcDiagnostics.Exchange e=c->{commands.add(c);switch(c){case "03":return sf(m,"43012002");case "07":return sf(m,"4700");case "0A":return sf(m,"4A00");default:return "OK";}};
    DtcDiagnostics.Scan r=DtcDiagnostics.scan(e,()->true);check(r.motorClearable==1&&commands.equals(List.of("ATH1","ATSHDB33F1","03","07","0A","ATSHDA10F1","ATH0")));
    commands.clear();try{DtcDiagnostics.scan(e,()->false);throw new AssertionError();}catch(java.io.IOException expected){}check(commands.equals(List.of("ATH1","ATSHDB33F1","ATSHDA10F1","ATH0")));
    String available=sf(m,"410098392013")+"\r"+sf(a,"410098180011")+"\r"+sf("18DAF118","410098180001");
    // Actual successful clear response from the user's Car Scanner log (line 25317 onward).
    String realClear="18DAF1180144\r18DAF110037F0478\r18DAF101037F0478\r18DAF1100144\r18DAF1010144";
    check(DtcDiagnostics.motorAvailable(available));check(!DtcDiagnostics.motorAvailable(sf(a,"410098180011")));check(!DtcDiagnostics.motorAvailable("NO DATA"));
    commands.clear();DtcDiagnostics.Exchange safe=c->{commands.add(c);switch(c){case "0100":return available;case "010D":return sf(m,"410D00");case "010C":return sf(m,"410C0000");case "04":return realClear;default:return "OK";}};
    String outcome=DtcDiagnostics.clear(safe,()->true,t->commands.add("saved"));
    check(outcome.startsWith("ECU motore: cancellazione accettata")&&outcome.contains("dopo attesa (78)")&&outcome.contains("ECU 18: cancellazione accettata"));
    check(commands.equals(List.of("ATH1","ATSHDB33F1","ATAR","ATST96","0100","010D","010C","ATAR","saved","04","ATST32","ATSHDA10F1","ATH0")));
    // Six observed transactions all include 44; a pending-only response must never be treated as success.
    check(DtcDiagnostics.clearOutcome(sf(m,"7F0478")).startsWith("Cancellazione motore non confermata"));
    check(DtcDiagnostics.clearOutcome(sf(m,"7F0478")+"\r"+sf(a,"44")).startsWith("Cancellazione motore non confermata"));
    check(DtcDiagnostics.clearOutcome(sf(m,"7F0478")+"\r"+sf(m,"7F0433")).startsWith("ECU motore: cancellazione rifiutata"));
    check(DtcDiagnostics.clearOutcome(sf(m,"44")+"\r"+sf(m,"7F0433")).startsWith("Cancellazione motore non confermata"));
    check(DtcDiagnostics.clearOutcome(sf(m,"44")+"\r"+sf(a,"7F0433")).startsWith("ECU motore: cancellazione accettata"));
    check(DtcDiagnostics.clearOutcome(sf(m,"44")+"\r"+"CAN ERROR").startsWith("Cancellazione motore non confermata"));
    for(String response:List.of(sf(m,"7F0433"),"NO DATA",sf(m,"7F0478"))){
      commands.clear();DtcDiagnostics.Exchange e2=c->{if(c.equals("04")){commands.add(c);return response;}return safe.command(c);};
      String result=DtcDiagnostics.clear(e2,()->true,t->{});check(!result.startsWith("ECU motore: cancellazione accettata")&&Collections.frequency(commands,"04")==1);
    }
    commands.clear();boolean[] ok={true};check(DtcDiagnostics.clear(safe,()->ok[0],t->ok[0]=false).contains("non eseguita")&&!commands.contains("04"));
    commands.clear();try{DtcDiagnostics.clear(safe,()->true,t->{throw new IllegalStateException("disk");});throw new AssertionError();}catch(IllegalStateException expected){}check(!commands.contains("04")&&commands.get(commands.size()-1).equals("ATH0")&&commands.contains("ATST32"));
    DtcDiagnostics.Exchange ff=c->{switch(c){case "020200":return sf(m,"4202002002");case "020C00":return sf(m,"420C000C80");case "020D00":return sf(m,"420D0000");case "020500":return sf(m,"4205007D");default:return "OK";}};
    String f=DtcDiagnostics.freeze(ff,()->true);check(f.contains("P2002")&&f.contains("800.0 rpm")&&f.contains("85 °C"));
    // Diagnostic gate uses a recent ECU response, not the FAP snapshot timestamp.
    check(DiagnosticGate.blocked(true,true,42,100000,101000,false,false)==null);
    check(DiagnosticGate.blocked(true,true,42,100000,140000,false,false).contains("non disponibile"));
    check(DiagnosticGate.blocked(true,true,42,100000,101000,true,false).contains("Rigenerazione"));
    check(DiagnosticGate.blocked(true,true,42,100000,101000,false,true).contains("già in corso"));
    check(DiagnosticGate.blocked(false,true,42,100000,101000,false,false).contains("schermata"));
    check(!DiagnosticGate.linkReady(true,0,100000,101000));
    check(!DiagnosticGate.linkReady(false,42,100000,101000));
    // Reject absent, nonzero, conflicting, or non-motor-only speed/RPM replies.
    for(String pid:List.of("010C","010D")){
      String prefix=pid.equals("010C")?"410C":"410D",zero=pid.equals("010C")?"0000":"00",nonzero=pid.equals("010C")?"0004":"01";
      for(String unsafe:List.of("NO DATA",sf(a,prefix+zero),sf(m,prefix+nonzero),sf(m,prefix+zero)+"\r"+sf(a,prefix+nonzero),"CAN ERROR")){
        commands.clear();DtcDiagnostics.Exchange missing=c->{if(c.equals(pid)){commands.add(c);return unsafe;}return safe.command(c);};
        check(DtcDiagnostics.clear(missing,()->true,t->{throw new AssertionError();}).contains("non eseguita")&&!commands.contains("04"));
      }
    }
    commands.clear();DtcDiagnostics.Exchange noMotor=c->{if(c.equals("0100")){commands.add(c);return sf(a,"410098180011");}return safe.command(c);};
    check(DtcDiagnostics.clear(noMotor,()->true,t->{throw new AssertionError();}).contains("non eseguita")&&!commands.contains("04"));
    commands.clear();check(DtcDiagnostics.functionalEngineStopped(safe));check(commands.equals(List.of("ATH1","ATSHDB33F1","ATAR","010C","ATSHDA10F1","ATH0")));
    // Adapter timeout setting unsupported: leave its existing setting untouched.
    commands.clear();DtcDiagnostics.Exchange legacy=c->{if(c.equals("ATST96")){commands.add(c);return "?";}return safe.command(c);};
    check(DtcDiagnostics.clear(legacy,()->true,t->{}).startsWith("ECU motore: cancellazione accettata")&&!commands.contains("ATST32"));
    System.out.println("DtcSmoke OK");
  }
}
