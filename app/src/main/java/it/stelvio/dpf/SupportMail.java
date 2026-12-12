package it.stelvio.dpf;

/** Offline composition only; the user controls the email client and sending. */
final class SupportMail {
    static final String ADDRESS="Stefano@brunoriservice.it";
    static final String GENERAL="general", PROBLEM="problem", SUGGESTION="suggestion";
    private static final String APP="Alfa Stelvio / Giulia DPF e FAP Monitor";
    static String subject(String category){
        return (PROBLEM.equals(category)?"Segnalazione problema":SUGGESTION.equals(category)?"Suggerimento":"Assistenza")+" - "+APP;
    }
    static String body(String category,String version,String confirmedDiagnostic){
        String prompt=PROBLEM.equals(category)?"Descrizione del problema:\n\nPassaggi per riprodurlo:\n\n":SUGGESTION.equals(category)?"Funzionalità proposta:\n\n":"Messaggio:\n\n";
        return "Ciao Stefano,\n\n"+prompt+"\n---\nApp: "+APP+"\nVersione: "+version+(confirmedDiagnostic==null?"":"\n\nDiagnostica autorizzata:\n"+confirmedDiagnostic);
    }
    static String feedback(String category,String description,String version,String model){
        String label=PROBLEM.equals(category)?"Descrizione del problema:":"Funzionalità proposta:";
        return "Ciao Stefano,\n\n"+label+"\n"+description+"\n\n---\nApp: "+APP+(version==null?"":"\nVersione: "+version+"\nProfilo: "+model);
    }
    static String cleanDiagnostic(String report){
        if(report==null)return "";
        String result=report.replaceAll("(?i)(?<![0-9a-f])(?:[0-9a-f]{2}[:-]){5}[0-9a-f]{2}(?![0-9a-f])","[MAC oscurato]")
                .replaceAll("(?<![0-9])(?:[0-9]{1,3}\\.){3}[0-9]{1,3}(?![0-9])","[IP oscurato]");
        return result.length()>12000?result.substring(0,12000)+"\n[Registro abbreviato]":result;
    }
}
