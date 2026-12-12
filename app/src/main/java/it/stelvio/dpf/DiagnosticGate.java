package it.stelvio.dpf;
/** Diagnostic readiness is not the freshness of the proprietary FAP snapshot. */
final class DiagnosticGate {
    static boolean linkReady(boolean alive,long session,long stamp,long now){return session>0&&CarReading.fresh(alive,true,stamp,now);}
    static boolean scanRecent(long session,long scanSession,long stamp,long now){return session>0&&session==scanSession&&stamp>0&&now>=stamp&&now-stamp<=300000;}
    static String blocked(boolean visible,boolean alive,long session,long stamp,long now,boolean active,boolean busy){
        if(!visible)return "Rimani sulla schermata Guasti.";
        if(busy)return "Diagnostica già in corso. Attendi il risultato.";
        if(!linkReady(alive,session,stamp,now))return "ECU diagnostica non disponibile: quadro acceso, attendi la risposta.";
        if(active)return "Rigenerazione rilevata: attendi la fine del ciclo.";
        return null;
    }
}
