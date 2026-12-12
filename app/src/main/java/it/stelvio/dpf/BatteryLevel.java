package it.stelvio.dpf;

/** Presentation only: never estimates charge from voltage. */
final class BatteryLevel {
    enum Band { UNKNOWN, CRITICAL, LOW, MEDIUM, HIGH }
    static boolean valid(double pct){return Double.isFinite(pct)&&pct>=0&&pct<=100;}
    static float fraction(double pct){return valid(pct)?(float)(pct/100.0):0f;}
    static Band band(double pct){return !valid(pct)?Band.UNKNOWN:pct<25?Band.CRITICAL:pct<50?Band.LOW:pct<80?Band.MEDIUM:Band.HIGH;}
    static int color(double pct,boolean light){
        switch(band(pct)){
            case HIGH:return light?0xff167443:0xff51c98b;
            case MEDIUM:return light?0xff597522:0xffb5d86b;
            case LOW:return light?0xffa65300:0xffffa34d;
            case CRITICAL:return light?0xffb71c2e:0xffef454d;
            default:return light?0xff675d62:0xffa1aab7;
        }
    }
    static String description(double pct){switch(band(pct)){
        case CRITICAL:return "Carica indicativa molto bassa";
        case LOW:return "Carica indicativa bassa";
        case MEDIUM:return "Carica indicativa intermedia";
        case HIGH:return "Carica indicativa buona";
        default:return "SOC non disponibile: compatibilità da verificare";
    }}
}
