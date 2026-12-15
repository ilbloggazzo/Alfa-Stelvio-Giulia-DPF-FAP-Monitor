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
        yes(Math.abs(OilProbe.canPressure("4B2 28 32 16 80 00 00 00 00\r")-2.5)<1e-9);
        yes(Math.abs(OilProbe.canPressure("4B22832168000000000\r")-2.5)<1e-9);
        yes(Math.abs(OilProbe.canPressure("4B2 28 32 16 80 00 00 00 00\r4B2 28 50 16 80 00 00 00 00\r")-4.0)<1e-9);
        for(String bad:new String[]{"NO DATA","7F2231","4B3 28 32 16 80 00 00 00 00","4B2 28 32","4B2 00 00 00 00 00 00 00 00","4B2 8 28 32 16 80 00 00 00 00"})yes(Double.isNaN(OilProbe.canPressure(bad)));
        try{
            java.util.List<String> sequence=new java.util.ArrayList<>();
            double pressure=OilProbe.capture(c->{sequence.add(c);return "OK";},()->{sequence.add("ATMA");return "4B2 28 32 16 80 00 00 00 00";},()->{},line->{});
            yes(Math.abs(pressure-2.5)<1e-9);
            yes(sequence.indexOf("ATCSM1")<sequence.indexOf("ATMA"));
            yes(sequence.indexOf("ATCRA4B2")<sequence.indexOf("ATMA"));
            yes(sequence.indexOf("ATZ")>sequence.indexOf("ATMA"));
            yes(sequence.get(sequence.size()-1).equals("ATSHDA10F1"));
            sequence.clear();
            yes(Double.isNaN(OilProbe.capture(c->{sequence.add(c);return c.equals("ATCSM1")?"?":"OK";},()->{throw new AssertionError("Silent monitor not supported");},()->{},line->{})));
            yes(sequence.contains("ATZ"));
            sequence.clear();
            try{OilProbe.capture(c->{sequence.add(c);return "OK";},()->{throw new java.io.IOException("No prompt");},()->{},line->{});throw new AssertionError("Expected transport failure");}
            catch(java.io.IOException expected){yes(!sequence.contains("ATZ"));}
        }catch(Exception e){throw new AssertionError(e);}
        yes(OilProbe.stationary("62 10 02 00 00\r"));
        yes(OilProbe.stationary("6210020000\r6210020000"));
        for(String bad:new String[]{"","NO DATA","7F0111","7F2231","6210020001","621002007C","62100200","621002000000","410D00","6210020000\r6210020001","6210020000\r7F2231","221002"})yes(!OilProbe.stationary(bad));
        yes(!OilProbe.stationary(null));
        OilProbe.CanSample can=OilProbe.sample("4B2 18 34 1D 40 00 00 00 00\r4B2 18 38 1D 40 00 00 00 00\r4B2 18 34");
        yes(can.frames==2&&Math.abs(can.pressure-2.8)<1e-9&&Math.abs(can.min-2.6)<1e-9&&Math.abs(can.max-2.8)<1e-9&&can.temperature==56);
        yes(Double.isNaN(OilProbe.sample("NO DATA").temperature));
        yes(Double.isNaN(OilProbe.sample("4B2 00 00 00 00 00 00 00 00").pressure));
        yes(Math.abs(OilProbe.did("22194E","62 19 4E 02 94",2,.1)-66)<1e-9);
        yes(Math.abs(OilProbe.did("223813","6238131EB8",2,100.0/65535)-12)<.01);
        yes(OilProbe.did("223810","6238100064",2,10)==1000);
        for(String bad:new String[]{"7F2231","NO DATA","62194E","62194E029400","62194E0294\r62194E0295","62194E0294\r7F2231"})yes(Double.isNaN(OilProbe.did("22194E",bad,2,.1)));
        yes(OilProbe.distanceSince(20000,15000)==5000);
        yes(Double.isNaN(OilProbe.distanceSince(100,200)));
        String h="";for(int i=0;i<70;i++)h=OilProbe.appendPoint(h,i);
        yes(h.split(",").length==60&&h.startsWith("10.0,"));
        java.util.Map<String,Object> settings=new java.util.HashMap<>();
        yes(OilProbe.autoInterval(settings)==5000);
        yes(!OilProbe.autoEnabled(settings));
        settings.put("oil_read",true);settings.put("oil_auto",true);
        yes(OilProbe.autoEnabled(settings));
        settings.put("oil_auto_ms",10000);yes(OilProbe.autoInterval(settings)==10000);
        settings.put("oil_auto_ms",100);yes(OilProbe.autoInterval(settings)==5000);
        yes(OilProbe.autoDue(-1,0,5000));
        yes(!OilProbe.autoDue(1000,5999,5000));yes(OilProbe.autoDue(1000,6000,5000));
        settings.put("oil_auto_blocked",true);yes(!OilProbe.autoEnabled(settings));
        System.out.println("OilSmoke OK");
    }
}
