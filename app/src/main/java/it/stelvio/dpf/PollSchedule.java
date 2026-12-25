package it.stelvio.dpf;
/** Minimum intervals on the monotonic clock. No queued or catch-up requests. */
final class PollSchedule {
    static final long FAP_PAUSE_MS=2500L, METRICS_MS=5000L, DISTANCE_MS=15000L, BATTERY_MS=60000L, ENGINE_MS=15000L, ADBLUE_MS=120000L, BATTERY_FRESH_MS=120000L;
    static final String[] KEYS={"poll_clog_ms","poll_regen_ms","poll_temp_ms","poll_pressure_ms","poll_distance_ms","poll_battery_ms","poll_adblue_ms"};
    static final String[] LABELS={"Intasamento FAP","Stato e avanzamento rigenerazione","Temperatura FAP","Pressione differenziale","Distanza ultima rigenerazione","Batteria auto","Livello AdBlue"};
    static final int[] DEFAULTS={2500,2500,5000,5000,15000,60000,120000};
    static final int[] MIN={1000,1000,2000,2000,5000,15000,30000};
    static final int[] MAX={10000,5000,30000,30000,60000,180000,300000};
    static final int[] STEP={500,500,1000,1000,5000,15000,30000};
    static final String MANUAL="poll_explicit_v28";
    private static final int[] LEGACY_FAST={1000,1000,2000,2000,5000,15000,30000};
    static final int[][] PROFILES={DEFAULTS,{3000,3000,10000,15000,30000,120000,300000}};
    static final String[] NAMES={"Bilanciato","Risparmio"};
    static int clamp(int index,int ms){int n=Math.max(MIN[index],Math.min(MAX[index],ms));return MIN[index]+((n-MIN[index])/STEP[index])*STEP[index];}
    static int[] values(java.util.Map<String,?> p){
        int[] v=DEFAULTS.clone();
        boolean legacy=!Boolean.TRUE.equals(p.get(MANUAL));
        for(int i=0;i<v.length;i++){
            Object n=p.get(KEYS[i]);
            if(n instanceof Integer)v[i]=clamp(i,(Integer)n);
            legacy &= Integer.valueOf(LEGACY_FAST[i]).equals(n);
        }
        // Also cover service startup before the settings activity and legacy backups.
        return legacy?DEFAULTS.clone():v;
    }
    static String profile(int[] values){for(int i=0;i<PROFILES.length;i++)if(java.util.Arrays.equals(values,PROFILES[i]))return NAMES[i];return "Personalizzato";}
    static long freshLimit(int index,int[] v){return Math.max(index==5?120000L:index==6?240000L:35000L,2L*v[index]);}
    static boolean fresh(boolean enabled,boolean connected,long time,long now,long limit){return enabled&&connected&&time>0&&now>=time&&now-time<limit;}
    private final long[] last={-1,-1,-1,-1,-1,-1,-1,-1};
    // slots: temperature, distance, voltage, SOC, RPM, coolant, pressure, clog
    private long[] intervals={METRICS_MS,DISTANCE_MS,BATTERY_MS,BATTERY_MS,ENGINE_MS,ENGINE_MS,METRICS_MS,FAP_PAUSE_MS};
    void configure(int[] v){intervals[0]=v[2];intervals[1]=v[4];intervals[2]=intervals[3]=v[5];intervals[6]=v[3];intervals[7]=v[0];}
    boolean due(int slot,long now){return last[slot]<0||now-last[slot]>=intervals[slot];}
    void mark(int slot,long now){last[slot]=now;}
    void resetFap(){for(int slot:new int[]{0,1,6,7})last[slot]=-1L;}
    void reset(){java.util.Arrays.fill(last,-1L);}
}
