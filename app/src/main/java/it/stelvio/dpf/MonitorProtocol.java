package it.stelvio.dpf;

import java.io.IOException;
import java.util.Locale;

/** Shared ELM setup for the initial connection and the return from diagnostics. */
final class MonitorProtocol {
    interface Exchange { String command(String command) throws Exception; }
    interface Pause { void run() throws Exception; }
    static void initialize(Exchange exchange, Pause pause) throws Exception {
        exchange.command("ATZ");
        pause.run();
        for(String command:new String[]{"ATE0","ATL0","ATS0","ATH0","ATSP7","ATCAF1","ATCP18","ATSHDA10F1"}) {
            String reply=exchange.command(command);
            if(reply==null||!reply.toUpperCase(Locale.ROOT).contains("OK"))throw new IOException("Comando non supportato: "+command);
        }
    }
}
