package it.stelvio.dpf;
import java.util.*;
public class ProfileSmoke {
    static void check(boolean ok){if(!ok)throw new AssertionError();}
    public static void main(String[] args){
        Map<String,Object> p=new HashMap<>();
        check(Arrays.equals(PollSchedule.NAMES,new String[]{"Bilanciato","Risparmio"}));
        check(PollSchedule.PROFILES.length==2);
        check(Arrays.equals(PollSchedule.values(p),PollSchedule.DEFAULTS));
        int[] fast={1000,1000,2000,2000,5000,15000,30000};
        for(int i=0;i<7;i++)p.put(PollSchedule.KEYS[i],fast[i]);
        check(Arrays.equals(PollSchedule.values(p),PollSchedule.DEFAULTS));
        p.put(PollSchedule.MANUAL,true);
        check(Arrays.equals(PollSchedule.values(p),fast));
        check(PollSchedule.profile(PollSchedule.values(p)).equals("Personalizzato"));
        p.put(PollSchedule.MANUAL,false);
        p.put(PollSchedule.KEYS[0],1500);
        check(PollSchedule.values(p)[0]==1500&&PollSchedule.values(p)[1]==1000);
        for(int i=0;i<7;i++)p.put(PollSchedule.KEYS[i],PollSchedule.PROFILES[1][i]);
        check(PollSchedule.profile(PollSchedule.values(p)).equals("Risparmio"));
        System.out.println("ProfileSmoke OK");
    }
}
