package it.stelvio.dpf;
final class ParkingRule {
    static boolean usable(long ageMs,float accuracy,float speed){
        return ageMs>=0 && ageMs<=20000 && accuracy>0 && accuracy<=45 && speed>=0 && speed<=2.2f;
    }
    static boolean moved(float speed,float distance,float accuracy){
        return speed>3.5f || distance>Math.max(80f,accuracy*2);
    }
    static long waitMs(boolean confirm,boolean eco,boolean auto){
        return confirm?(auto?(eco?75000:45000):30000):0;
    }
}
