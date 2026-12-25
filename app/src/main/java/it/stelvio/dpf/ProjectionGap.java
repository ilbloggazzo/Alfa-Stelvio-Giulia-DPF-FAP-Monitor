package it.stelvio.dpf;

import java.util.Map;
import java.util.Objects;

/** Display-only cache. Never used for alerts, cycle detection or ECU state. */
final class ProjectionGap {
    static boolean engineGap(Map<String,?> p,boolean alive,long now){
        Object start=p.get("aa_first_miss");
        return alive && Boolean.FALSE.equals(p.get("connected")) && start instanceof Long
            && now>=(Long)start && now-(Long)start<5000L
            && !Boolean.TRUE.equals(p.get("dtc_busy"))
            && (!(p.get("dtc_request") instanceof Long)||(Long)p.get("dtc_request")==0L)
            && ExtraSensors.tankProfile(p).equals(p.get("display_profile"))
            && p.get("last_connection") instanceof Long
            && Objects.equals(p.get("display_session"),p.get("last_connection"));
    }
    private Map<String,?> last;
    void clear(){last=null;}
    CarDashboard previous(Map<String,?> p, CarDashboard current, long now){
        if(current.state==CarDashboard.State.NORMAL || current.state==CarDashboard.State.REGEN ||
           current.state==CarDashboard.State.CHECKING){
            last=p; // snapshot from SharedPreferences.getAll()
            return null;
        }
        Object start=p.get("aa_first_miss");
        if(last!=null && current.state==CarDashboard.State.WAITING &&
           Boolean.FALSE.equals(p.get("connected")) && start instanceof Long &&
           now>=(Long)start && now-(Long)start<5000L &&
           Objects.equals(last.get("last_connection"),p.get("last_connection")) &&
           Objects.equals(last.get("profile_since"),p.get("profile_since")) &&
           Objects.equals(last.get("address"),p.get("address")) &&
           Objects.equals(last.get("model"),p.get("model")) && Objects.equals(last.get("transport"),p.get("transport"))){
            CarDashboard old=new CarDashboard(last,true,now);
            if(old.state!=CarDashboard.State.WAITING && old.state!=CarDashboard.State.INCOMPLETE)
                return old;
        }
        clear();
        return null;
    }
}
