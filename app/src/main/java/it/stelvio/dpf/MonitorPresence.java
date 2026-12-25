package it.stelvio.dpf;

/** Notification visibility only. Never used to determine live readings or alarms. */
final class MonitorPresence {
    static final String WAIT="obd_waiting", LIVE="monitor";
    static final int WAIT_ID=53, LIVE_ID=1;
    static final long GRACE_MS=30_000L;
    private boolean session;
    private long until;
    synchronized void connected(){session=true;until=0;}
    synchronized void lost(long now){
        if(session){session=false;until=now+GRACE_MS;}
    }
    synchronized boolean active(long now){return session || now<until;}
    static boolean invite(boolean seen,boolean home,boolean safe,boolean blocked){
        return !seen && home && safe && !blocked;
    }
}
