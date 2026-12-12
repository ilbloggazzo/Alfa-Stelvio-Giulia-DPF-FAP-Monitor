package it.stelvio.dpf;

import java.util.*;
import java.io.IOException;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/** SAE OBD emission-related services over 29-bit CAN. No security unlock or proprietary erase. */
final class DtcDiagnostics {
    static final String MOTOR="18DAF110", FUNCTIONAL="ATSHDB33F1", PHYSICAL="ATSHDA10F1";
    static final class Cancelled extends IOException { Cancelled(){super("Diagnosi annullata");} }
    interface Exchange { String command(String command) throws Exception; }
    static final class Frame {
        final int length; int sequence=1; boolean bad; final StringBuilder data=new StringBuilder();
        Frame(int length,String first){this.length=length;data.append(first);}
        void next(int seq,String body){if(bad||data.length()>=length*2||seq!=(sequence&15)){bad=true;return;}sequence++;data.append(body);}
        String payload(){return bad||data.length()<length*2?null:data.substring(0,length*2);}
    }
    static final class Replies {
        final Map<String,List<String>> payloads=new LinkedHashMap<>();
        final Set<String> incomplete=new LinkedHashSet<>();
        boolean adapterError;
        void add(String ecu,String payload){payloads.computeIfAbsent(ecu,k->new ArrayList<>()).add(payload);}
    }
    static Replies parse(String raw){
        Replies out=new Replies();Map<String,Frame> pending=new LinkedHashMap<>();
        if(raw==null){out.adapterError=true;return out;}
        for(String line:raw.toUpperCase(Locale.ROOT).split("[\\r\\n]+")){
            String s=line.replaceAll("\\s+","").replace(">","");if(s.isEmpty()||s.equals("SEARCHING..."))continue;
            if(!s.matches("18DAF1[0-9A-F]{2}[0-9A-F]{2,16}")||s.length()%2!=0){out.adapterError=true;continue;}
            String ecu=s.substring(0,8),body=s.substring(8);int pci=Integer.parseInt(body.substring(0,2),16),type=pci>>4;
            if(type==0){int n=pci&15;if(pending.containsKey(ecu)||n<1||n>7||body.length()<2+n*2)out.incomplete.add(ecu);else out.add(ecu,body.substring(2,2+n*2));}
            else if(type==1&&body.length()>=4){int n=Integer.parseInt(body.substring(0,4),16)&4095;if(n<=7||pending.containsKey(ecu))out.incomplete.add(ecu);else pending.put(ecu,new Frame(n,body.substring(4)));}
            else if(type==2){Frame f=pending.get(ecu);if(f==null)out.incomplete.add(ecu);else{f.next(pci&15,body.substring(2));String full=f.payload();if(full!=null){out.add(ecu,full);pending.remove(ecu);}}}
            else out.incomplete.add(ecu);
        }
        out.incomplete.addAll(pending.keySet());return out;
    }
    static String code(String hex){int n=Integer.parseInt(hex,16);return String.format(Locale.ROOT,"%c%d%03X","PCBU".charAt(n>>>14),(n>>>12)&3,n&4095);}
    static String description(String code){switch(code){
        case "P2002":return "Efficienza filtro antiparticolato insufficiente (banco 1)";
        case "P2452":return "Circuito sensore pressione differenziale FAP A";
        case "P2453":return "Sensore pressione differenziale FAP A: campo/prestazioni";
        case "P2454":return "Segnale basso sensore pressione FAP A";
        case "P2455":return "Segnale alto sensore pressione FAP A";
        case "P2463":return "Accumulo di fuliggine nel filtro antiparticolato";
        case "P242F":return "Restrizione filtro antiparticolato: accumulo di cenere";
        case "P2458":return "Durata rigenerazione filtro antiparticolato";
        case "P2459":return "Frequenza rigenerazione filtro antiparticolato";
        case "P0401":return "Flusso EGR insufficiente";
        case "P0402":return "Flusso EGR eccessivo";
        case "P0403":return "Circuito di comando EGR";
        case "P0299":return "Pressione sovralimentazione insufficiente";
        case "P0234":return "Pressione sovralimentazione eccessiva";
        case "P0101":return "Misuratore massa aria: campo/prestazioni";
        case "P0102":return "Segnale basso misuratore massa aria";
        case "P0103":return "Segnale alto misuratore massa aria";
        case "P0087":return "Pressione carburante nel rail troppo bassa";
        case "P0088":return "Pressione carburante nel rail troppo alta";
        case "P0191":return "Sensore pressione rail: campo/prestazioni";
        case "P20EE":return "Efficienza catalizzatore SCR NOx sotto soglia (banco 1)";
        case "P204F":return "Prestazioni sistema riducente (banco 1)";
        case "P20E8":return "Pressione riducente troppo bassa";
        case "P203B":return "Sensore livello riducente: campo/prestazioni";
        case "P2200":return "Circuito sensore NOx (banco 1)";
        case "P2201":return "Sensore NOx: campo/prestazioni (banco 1)";
        case "P0562":return "Tensione sistema bassa";
        case "P0563":return "Tensione sistema alta";
        case "P0520":return "Circuito sensore/interruttore pressione olio motore";
        case "P0521":return "Sensore pressione olio: campo/prestazioni";
        case "P0522":return "Segnale basso pressione olio";
        case "P0523":return "Segnale alto pressione olio";
        case "P0115":return "Circuito sensore temperatura liquido refrigerante";
        case "P0128":return "Temperatura refrigerante sotto la regolazione termostato";
        case "P0300":return "Mancate accensioni multiple/casuali";
        case "P0700":return "Sistema controllo cambio: richiesta segnalazione guasto";
        case "U0100":return "Comunicazione persa con centralina motore";
        case "U0101":return "Comunicazione persa con centralina cambio";
        case "U0121":return "Comunicazione persa con centralina ABS";
        default:return "Descrizione non disponibile nel database locale; verificare documentazione del costruttore";
    }}
    static String ecu(String id){return MOTOR.equals(id)?"Motore · ECU 10":"ECU "+id.substring(6);}
    static List<String> codes(String payload,int mode){String prefix=String.format(Locale.ROOT,"%02X",mode+64);if(!payload.startsWith(prefix)||payload.length()<4)return null;int n=Integer.parseInt(payload.substring(2,4),16);if(payload.length()!=4+4*n)return null;List<String> result=new ArrayList<>();for(int i=0;i<n;i++){String word=payload.substring(4+i*4,8+i*4);if(word.equals("0000"))return null;result.add(code(word));}return result;}
    static String reason(String payload){if(payload.length()!=6||!payload.startsWith("7F"))return "Risposta inattesa";switch(payload.substring(4)){case "33":return "Accesso negato (sicurezza/SGW possibile)";case "22":return "Condizioni non corrette";case "11":return "Servizio non supportato";case "12":return "Sottofunzione non supportata";case "31":return "Richiesta non supportata";case "78":return "Risposta ancora in attesa";default:return "Risposta negativa "+payload.substring(4);}}
    static String label(int mode){return mode==3?"Confermati":mode==7?"In attesa":"Permanenti";}
    static final class Scan {
        final int[] totals=new int[3]; final boolean[] complete=new boolean[3];
        boolean motorStored,motorPending;int motorClearable;final List<String> rows=new ArrayList<>(); final StringBuilder raw=new StringBuilder();
        void accept(int index,int mode,String response){
            raw.append(String.format(Locale.ROOT,"%02X",mode)).append(" → ").append(response).append('\n');Replies parsed=parse(response);boolean good=false, bad=parsed.adapterError||!parsed.incomplete.isEmpty();
            for(Map.Entry<String,List<String>> entry:parsed.payloads.entrySet()){
                String id=entry.getKey();if(parsed.incomplete.contains(id))continue;
                if(entry.getValue().size()!=1){bad=true;rows.add(label(mode)+" · "+ecu(id)+" · Risposta multipla non univoca");continue;}
                String payload=entry.getValue().get(0);List<String> decoded=codes(payload,mode);
                if(decoded==null){bad=true;rows.add(label(mode)+" · "+ecu(id)+" · "+reason(payload));continue;}
                good=true;totals[index]+=decoded.size();if(MOTOR.equals(id)){if(mode==3)motorStored=true;if(mode==7)motorPending=true;if(mode!=10)motorClearable+=decoded.size();}
                if(decoded.isEmpty())rows.add(label(mode)+" · "+ecu(id)+" · Nessun codice restituito");
                for(String code:decoded)rows.add(label(mode)+" · "+ecu(id)+" · "+code+"\n"+description(code));
            }
            complete[index]=good&&!bad;if(!complete[index])rows.add(label(mode)+" · Risposta assente, incompleta o non supportata; non equivale a zero guasti.");
        }
        boolean hasClearableMotor(){return (motorStored||motorPending)&&motorClearable>0;}
        String summary(int i){return (complete[i]?"":"≥ ")+totals[i]+(complete[i]?"":" · parziale");}
        String report(){return "OBD-II · guasti emissioni (solo ECU rispondenti)\nConfermati: "+summary(0)+"\nIn attesa: "+summary(1)+"\nPermanenti: "+summary(2)+"\n\n"+String.join("\n\n",rows)+"\n\nRisposte grezze:\n"+raw;}
    }
    private static void ok(Exchange e,String c)throws Exception{String r=e.command(c);if(r==null||!r.trim().equalsIgnoreCase("OK"))throw new IOException("Configurazione OBD non riuscita: "+c);}
    private static void restore(Exchange e)throws Exception{try{ok(e,PHYSICAL);}finally{ok(e,"ATH0");}}
    static Scan scan(Exchange e,BooleanSupplier allowed)throws Exception{
        try{ok(e,"ATH1");ok(e,FUNCTIONAL);Scan s=new Scan();int[] modes={3,7,10};for(int i=0;i<3;i++){if(!allowed.getAsBoolean())throw new Cancelled();s.accept(i,modes[i],e.command(String.format(Locale.ROOT,"%02X",modes[i])));}return s;}finally{restore(e);}
    }
    static String motorPayload(String raw){Replies p=parse(raw);List<String> l=p.payloads.get(MOTOR);return p.adapterError||p.incomplete.contains(MOTOR)||l==null||l.size()!=1?null:l.get(0);}
    static String freeze(Exchange e,BooleanSupplier allowed)throws Exception{
        try{ok(e,"ATH1");ok(e,PHYSICAL);StringBuilder b=new StringBuilder("Freeze Frame motore · fotogramma 00\n");String[] req={"020200","020C00","020D00","020500"};String[] headers={"420200","420C00","420D00","420500"};for(int i=0;i<req.length;i++){if(!allowed.getAsBoolean())throw new Cancelled();String raw=e.command(req[i]);String p=motorPayload(raw);int n=i<2?4:2;if(p==null||!p.startsWith(headers[i])||p.length()!=6+n){b.append(req[i]).append(": non disponibile\n");continue;}int value=Integer.parseInt(p.substring(6),16);if(i==0){b.append("DTC: ").append(value==0?"nessun fotogramma segnalato":code(p.substring(6))).append('\n');if(value==0)break;}else if(i==1)b.append("Giri: ").append(value/4.0).append(" rpm\n");else if(i==2)b.append("Velocità: ").append(value).append(" km/h\n");else b.append("Refrigerante: ").append(value-40).append(" °C\n");}return b.toString();}finally{restore(e);}
    }
    // Explicit, current zero from ECU 10 is required. Other ECUs must not report a
    // conflicting nonzero value. NO DATA is never interpreted as zero.
    private static boolean confirmedZero(String raw,String expected){
        if(!expected.equals(motorPayload(raw)))return false;
        Replies parsed=parse(raw);String prefix=expected.substring(0,4);
        if(!parsed.incomplete.isEmpty())return false;
        for(List<String> values:parsed.payloads.values())for(String value:values)
            if(value.startsWith(prefix)&&!expected.equals(value))return false;
        return true;
    }
    // A supported-PID reply from the engine proves diagnostic connectivity, not that it is stopped.
    static boolean motorAvailable(String raw){
        String payload=motorPayload(raw);
        return payload!=null&&payload.matches("4100[0-9A-F]{8}");
    }
    static boolean functionalEngineStopped(Exchange e)throws Exception{
        try{ok(e,"ATH1");ok(e,FUNCTIONAL);ok(e,"ATAR");return confirmedZero(e.command("010C"),"410C0000");}finally{restore(e);}
    }
    // Mode 04 is sent once. A 7F0478 is provisional, not a rejection; a later 44
    // from the same ECU in the ELM transaction is the final positive response.
    static String clearOutcome(String raw){
        Replies parsed=parse(raw);StringBuilder details=new StringBuilder();boolean motorAccepted=false,motorDenied=false;
        for(Map.Entry<String,List<String>> entry:parsed.payloads.entrySet()){
            String id=entry.getKey();boolean accepted=false,waiting=false,negative=false,unexpected=false;String refusal="";
            for(String payload:entry.getValue()){
                if(payload.equals("7F0478")){if(accepted||negative)unexpected=true;waiting=true;}
                else if(payload.equals("44")){if(negative)unexpected=true;accepted=true;}
                else if(payload.matches("7F04[0-9A-F]{2}")){if(accepted)unexpected=true;negative=true;refusal=reason(payload);}
                else unexpected=true;
            }
            String result;
            if(parsed.incomplete.contains(id)||unexpected||parsed.adapterError)result="risposta ambigua/incompleta";
            else if(accepted){result="cancellazione accettata (44)"+(waiting?" dopo attesa (78)":"");if(MOTOR.equals(id))motorAccepted=true;}
            else if(negative){result="cancellazione rifiutata: "+refusal;if(MOTOR.equals(id))motorDenied=true;}
            else result=waiting?"risposta in attesa senza conferma finale":"risposta non confermata";
            details.append("\n").append(ecu(id)).append(": ").append(result);
        }
        for(String id:parsed.incomplete)if(!parsed.payloads.containsKey(id))details.append("\n").append(ecu(id)).append(": risposta incompleta");
        String summary=motorAccepted?"ECU motore: cancellazione accettata (44). Verificare con nuova scansione.":motorDenied?"ECU motore: cancellazione rifiutata.":"Cancellazione motore non confermata: risposta assente, in attesa o inattesa.";
        return summary+" Nessuna ripetizione automatica."+details;
    }
    static String clear(Exchange e,BooleanSupplier allowed,Consumer<String> record)throws Exception{
        boolean timeoutChanged=false;
        try{
            ok(e,"ATH1");ok(e,FUNCTIONAL);ok(e,"ATAR");
            if(!allowed.getAsBoolean())return "Cancellazione non eseguita: richiesta non più valida.";
            // Car Scanner uses ATST96 (600 ms) during functional diagnostics.
            // Some ELM clones reject it; log the response and keep their original timeout.
            String timeoutReply=e.command("ATST96");timeoutChanged="OK".equalsIgnoreCase(timeoutReply==null?"":timeoutReply.trim());
            String trace="Funzionale 18DB33F1 (ricezione automatica):\nATST96 → "+timeoutReply;
            if(!allowed.getAsBoolean())return "Cancellazione non eseguita: richiesta non più valida.\n"+trace;
            String available=e.command("0100");trace+="\n0100 → "+available;
            if(!motorAvailable(available)||!allowed.getAsBoolean())return "Cancellazione non eseguita: risposta diagnostica motore non confermata. Nessun comando 04 inviato.\n"+trace;
            // Require current explicit zero from ECU 10; never treat NO DATA as zero.
            String speedRaw=e.command("010D");
            if(!allowed.getAsBoolean())return "Cancellazione non eseguita: richiesta non più valida.\n"+trace+"\n010D → "+speedRaw;
            String rpmRaw=e.command("010C");
            trace+="\n010D → "+speedRaw+"\n010C → "+rpmRaw;
            if(!confirmedZero(speedRaw,"410D00")||!confirmedZero(rpmRaw,"410C0000")||!allowed.getAsBoolean())return "Cancellazione non eseguita: occorrono velocità 0, motore spento, quadro acceso e dati confermati. Nessun comando 04 inviato.\n"+trace;
            // Keep functional addressing for the erase itself, as in the actual log.
            ok(e,"ATAR");
            record.accept("Invio Mode 04 funzionale alle ECU OBD-II emissioni rispondenti; esito da verificare. Nessun nuovo tentativo automatico.\n"+trace);
            if(!allowed.getAsBoolean())return "Cancellazione non eseguita: autorizzazione locale scaduta.\n"+trace;
            String raw=e.command("04");
            return clearOutcome(raw)+"\n"+trace+"\n04 → "+raw;
        }finally{try{if(timeoutChanged)ok(e,"ATST32");}finally{restore(e);}}
    }
}
