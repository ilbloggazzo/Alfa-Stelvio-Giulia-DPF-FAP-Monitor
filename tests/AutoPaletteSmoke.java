package it.stelvio.dpf;
public class AutoPaletteSmoke {
    public static void main(String[] args){
        int[] tones={0xffef454d,0xffff5356,0xffff6888,0xff62bcff,0xff8caeff,0xff46dc95,0xff72c5ab,0xffafb8c6,0xff98a6bb,0xfff2f1e9};
        for(int i=0;i<tones.length;i++){
            AutoPalette p=new AutoPalette(i==0,tones[i]);
            if(i==0 && (p.accent!=0xfff3384e || p.border!=0xffc42c40 || p.idle!=0xffa52b3c || p.fill!=0xff741c29))throw new AssertionError();
            if(i>0 && p.accent!=tones[i])throw new AssertionError();
            if((p.fill>>>24)!=255 || (p.fill&255)>110 || ((p.fill>>8)&255)>110 || ((p.fill>>16)&255)>116)throw new AssertionError();
        }
        System.out.println("AutoPaletteSmoke OK "+tones.length);
    }
}
