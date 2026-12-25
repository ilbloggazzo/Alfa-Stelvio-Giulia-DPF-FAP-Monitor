package it.stelvio.dpf;

import java.io.IOException;
import java.util.Locale;
import java.util.function.Consumer;

/** Serialized read-only transaction. Try physical ECU 01 or functional CAN, never both in one slot. */
final class AdblueQuery {
    static final boolean INITIAL_DIRECT=true;
    interface Exchange { String command(String command) throws Exception; }
    private static boolean ok(String reply) {
        return reply != null && reply.trim().toUpperCase(Locale.ROOT).equals("OK");
    }
    private static String traced(Exchange exchange,String command,Consumer<String> trace) throws Exception {
        try {
            String reply=exchange.command(command);
            String clean=reply==null?"(null)":reply.trim().replaceAll("[\\r\\n]+"," | ");
            trace.accept(command+" -> "+clean.substring(0,Math.min(clean.length(),600)));
            return reply;
        } catch(Exception e){trace.accept(command+" -> "+e.getClass().getSimpleName());throw e;}
    }
    static double read(Exchange exchange,boolean direct,Consumer<String> trace) throws Exception {
        try {
            if (!ok(traced(exchange,"ATH1",trace))) return Double.NaN;
            if (!ok(traced(exchange,direct?"ATSHDA01F1":"ATSHDB33F1",trace))) return Double.NaN;
            // No expected-frame suffix: let ELM collect the complete response.
            return ExtraSensors.adblueTank01(traced(exchange,"0185",trace));
        } finally {
            try {
                if (!ok(traced(exchange,"ATSHDA10F1",trace))) throw new IOException("Ripristino header FAP fallito");
            } finally {
                if (!ok(traced(exchange,"ATH0",trace))) throw new IOException("Ripristino formato FAP fallito");
            }
        }
    }
}
