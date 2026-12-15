package it.stelvio.dpf;
public final class OilSmoke {
    static void yes(boolean v){if(!v)throw new AssertionError();}
    public static void main(String[] args){
        yes(Math.abs(OilProbe.candidate("62 13 0A 00 64\r")-4.0)<1e-9);
        yes(OilProbe.candidate("62130A0000")==0.0);
        for(String s:new String[]{"NO DATA","7F2231","62130A64","62130A0100","62130A0064\r62130A0065","22130A","62130A0064FF",""})yes(Double.isNaN(OilProbe.candidate(s)));
        yes(OilProbe.fresh(true,true,1000,2000));
        yes(!OilProbe.fresh(false,true,1000,2000));
        yes(!OilProbe.fresh(true,false,1000,2000));
        yes(!OilProbe.fresh(true,true,1000,36000));
        yes(!OilProbe.fresh(true,true,2000,1000));
        yes(OilProbe.rawCode(OilProbe.STATUS,"62 19 4D 02")==2);
        yes(OilProbe.rawCode(OilProbe.PUMP,"62194F03")==3);
        yes(OilProbe.rawCode(OilProbe.STATUS,"7F2231")==-1);
        yes(OilProbe.rawCode(OilProbe.STATUS,"62194F03")==-1);
        yes(OilProbe.rawCode(OilProbe.STATUS,"62194D0200")==-1);
        yes(OilProbe.rawCode(OilProbe.STATUS,"62194D02\r62194D03")==-1);
        System.out.println("OilSmoke OK");
    }
}
