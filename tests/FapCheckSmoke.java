package it.stelvio.dpf;
public class FapCheckSmoke {
    static void check(boolean b){if(!b)throw new AssertionError();}
    public static void main(String[] args)throws Exception{
        int[] n={0};
        FapCheck.Read normal=()->{n[0]++;return "62380B0000";};
        FapCheck.Read miss=()->{n[0]++;return "NO DATA";};
        FapCheck f=new FapCheck(normal,miss);
        check(n[0]==1&&f.progress==0);
        f=new FapCheck(miss,normal);check(n[0]==3&&f.progress==0&&f.trace("010C").contains("NO DATA"));
        f=new FapCheck(miss,miss);check(n[0]==5&&Double.isNaN(f.progress));
        f=new FapCheck(miss,null);check(n[0]==6&&Double.isNaN(f.progress));
        f=new FapCheck(()->"7F2231",()->"62 38 0B 80 00");check(f.progress>50&&f.progress<51);
        try{new FapCheck(()->{throw new java.io.IOException();},normal);throw new AssertionError();}catch(java.io.IOException ok){}
        check(n[0]==6);
        Regen r=new Regen();
        for(int i=0;i<17;i++)r.update(new FapCheck(miss,normal).progress,i*8000L);
        check(r.confirmed==0&&n[0]==40);
        System.out.println("FapCheckSmoke OK");
    }
}
