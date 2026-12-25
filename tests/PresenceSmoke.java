package it.stelvio.dpf;
public class PresenceSmoke {
    static void check(boolean b){if(!b)throw new AssertionError();}
    public static void main(String[] args){
        MonitorPresence m=new MonitorPresence();
        m.lost(100);check(!m.active(101));
        m.connected();check(m.active(50000));
        m.lost(50000);m.lost(60000);check(m.active(79999));check(!m.active(80000));
        m.connected();m.lost(90000);m.connected();check(m.active(120001));
        check(!MonitorPresence.LIVE.equals(MonitorPresence.WAIT));
        check(MonitorPresence.LIVE_ID!=MonitorPresence.WAIT_ID);
        for(int mask=0;mask<16;mask++)
            check(MonitorPresence.invite((mask&1)!=0,(mask&2)!=0,(mask&4)!=0,(mask&8)!=0)==(mask==6));
        System.out.println("PresenceSmoke OK");
    }
}
