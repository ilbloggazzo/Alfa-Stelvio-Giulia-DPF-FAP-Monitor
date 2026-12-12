package it.stelvio.dpf;
/** One confirmation per ECU connection, requiring valid current-session DPF readings. */
final class DpfReady {
    private boolean announced;
    boolean isAnnounced(){return announced;}
    boolean accept(double progress, double clog) {
        if (announced || !Double.isFinite(progress) || progress < 0 || progress > 100
                || !Double.isFinite(clog) || clog < 0) return false;
        announced = true;
        return true;
    }
}
