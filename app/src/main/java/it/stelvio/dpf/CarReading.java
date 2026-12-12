package it.stelvio.dpf;

/** Read-only snapshot policy for the car display. No ECU or Bluetooth operations. */
final class CarReading {
    static boolean fresh(boolean alive, boolean connected, long updated, long now) {
        return alive && connected && updated > 0 && now >= updated && now - updated < 35000L;
    }
    static boolean validPercent(String s, double max) {
        if (s == null || !s.trim().endsWith("%")) return false;
        try {
            double d = Double.parseDouble(s.substring(0, s.lastIndexOf('%')).trim().replace(',', '.'));
            return Double.isFinite(d) && d >= 0 && d <= max;
        } catch (NumberFormatException e) { return false; }
    }
    static boolean ready(boolean fresh, String progress, String clog) {
        return fresh && validPercent(progress,100) && validPercent(clog,1000);
    }
    static String value(boolean fresh, String raw) {
        return fresh && raw != null && !raw.trim().isEmpty() ? raw : "—";
    }
}
