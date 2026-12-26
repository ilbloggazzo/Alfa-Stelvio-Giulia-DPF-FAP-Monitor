package it.stelvio.dpf;
public final class RegenContinuitySmoke {
    static void check(boolean b){if(!b)throw new AssertionError();}
    public static void main(String[] args)throws Exception{
        for(boolean partial:new boolean[]{false,true}){
            Regen r=new Regen(); CycleStats cycle=new CycleStats();
            if(!partial){r.update(0,100);r.update(0,200);check(r.allowExtras());}
            check(r.update(37,500).equals("pending")&&!r.allowExtras());
            check(r.update(39.5,1000).equals(partial?"detected":"start"));
            cycle.begin(1000,123,partial);cycle.observe(1000,628.1);
            for(int i=1;i<=88;i++){
                FapCheck f=new FapCheck(()->"NO DATA",()->"NO DATA");
                check(r.update(f.progress,i*10000L).equals("unknown"));
                if(i%2==0)r.missedSample();
                check(!r.allowExtras()&&r.confirmed==1&&r.started==1000);
                check(r.update(45,i*10000L+2500).equals("pending"));
                check(r.update(46,i*10000L+4000).equals("active"));
                cycle.observe(i*10000L+4000,600);
            }
            check(r.update(0,890000).equals("pending"));r.missedSample();
            check(r.update(0,894000).equals("pending")&&!r.allowExtras());
            check(r.update(0,895000).equals("end")&&r.allowExtras());
            CycleStats.Entry e=cycle.finish(true,895000);
            check(e.peak==628.1&&e.partial==partial&&e.seconds()==894);
            check(r.update(0,896000).equals("idle"));
            r.update(1,910000);check(r.update(2,911000).equals("start"));
            cycle.begin(911000,135,false);r.missedSample();r.missedSample();r.missedSample();
            check(cycle.finish(false,915000).outcome.equals("interrupted"));
            r.gap();r.update(0,920000);check(r.update(0,921000).equals("idle"));
        }
        check(AlertEvents.key("Ciclo non più rilevato").equals("alert_end"));
        System.out.println("RegenContinuitySmoke OK");
    }
}
