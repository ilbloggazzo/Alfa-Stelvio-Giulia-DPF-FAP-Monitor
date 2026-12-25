package it.stelvio.dpf;

import java.util.Map;

/** One read-only sample snapshot for both displays. No ECU operations. */
final class MotorReadings {
    final boolean linked, batteryEnabled, oilEnabled, extraEnabled;
    final String rpm, coolant, volts, pressure, level;
    final double charge;
    final ExtraSensors.TankReading tank;
    MotorReadings(Map<String,?> p,boolean alive,boolean held,long now){
        linked=alive&&(Boolean.TRUE.equals(p.get("connected"))||
            (held&&ProjectionGap.engineGap(p,alive,now)));
        extraEnabled=Boolean.TRUE.equals(p.get("extra_sensors"));
        boolean battery=!Boolean.FALSE.equals(p.get("battery_read"));
        batteryEnabled=battery&&!Boolean.FALSE.equals(p.get("battery_soc"));
        oilEnabled=Boolean.TRUE.equals(p.get("oil_read"));
        long limit=PollSchedule.freshLimit(5,PollSchedule.values(p));
        rpm=value(p,"rpm",extraEnabled,60000L,now,"rpm");
        coolant=value(p,"coolant",extraEnabled,60000L,now,"°C");
        volts=value(p,"volts",battery||extraEnabled,limit,now,"V");
        charge=ExtraSensors.percent(value(p,"soc",batteryEnabled,limit,now,"%"));
        pressure=OilProbe.canDisplay(p,linked,now);
        level=OilProbe.display(p,linked,now,"oil_level","mm");
        tank=new ExtraSensors.TankReading(p,alive,now);
    }
    private String value(Map<String,?> p,String key,boolean enabled,long limit,long now,String unit){
        String blank="— "+unit;
        Object t=p.get(key+"_time"),v=p.get(key);
        if(!(t instanceof Long)||!(v instanceof String)||!PollSchedule.fresh(enabled,linked,(Long)t,now,limit))return blank;
        return SampleGap.label(p,key,now,(String)v,blank);
    }
    boolean showSensors(Map<String,?> p){
        return !Boolean.FALSE.equals(p.get("show_extra"))||!rpm.startsWith("—")||
            !coolant.startsWith("—")||!volts.startsWith("—");
    }
}
