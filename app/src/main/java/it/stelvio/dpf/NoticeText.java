package it.stelvio.dpf;

/** Presentation only. Original alert titles and diagnostic status remain unchanged. */
final class NoticeText {
    static String monitorTitle(CarDashboard.State state) {
        switch (state) {
            case STOPPED: return "Monitoraggio arrestato";
            case WAITING: return "Connessione OBD";
            case INCOMPLETE: return "Lettura FAP incompleta";
            case CHECKING: return "Verifica FAP";
            case NORMAL: return "Monitoraggio attivo";
            case REGEN: return "Rigenerazione rilevata";
            default: return "Monitoraggio FAP";
        }
    }
    static String waitingBody(String status, boolean connected) {
        if (connected) return "In attesa di dati ECU aggiornati.";
        if (status == null) return "In attesa dell’interfaccia OBD.";
        if (status.startsWith("Connessione")) return "Connessione all’interfaccia OBD in corso.";
        if (status.contains("Bluetooth non attivo")) return "Bluetooth non attivo. Attiva il Bluetooth.";
        if (status.startsWith("Centralina:")) return "Dati FAP non disponibili. Nuovo tentativo in corso.";
        return "In attesa di riconnessione all’interfaccia OBD.";
    }
    static String title(String original) {
        switch (original) {
            case "Stelvio DPF connesso": return "ECU raggiungibile";
            case "Monitoraggio FAP attivo": return "Monitoraggio attivo";
            case "Comunicazione centralina interrotta": return "Connessione interrotta";
            default: return original;
        }
    }
    static String body(String original, String message) {
        switch (original) {
            case "Stelvio DPF connesso": return "Prima risposta ECU ricevuta in background.";
            case "Monitoraggio FAP attivo": return "Centralina raggiungibile · Lettura FAP confermata.";
            case "Comunicazione centralina interrotta": return "Nuovo tentativo OBD. L’auto potrebbe essere spenta.";
            default: return message;
        }
    }
}
