package it.stelvio.dpf;

import java.util.Map;
import java.util.Locale;

/** Shared, read-only presentation of recent ECU samples. */
final class CarDashboard {
    enum State { STOPPED, WAITING, INCOMPLETE, CHECKING, NORMAL, REGEN }
    final State state;
    final double batteryPercent;
    final String clog, progress, temp, pressure, distance, duration, age, lastCycle, battery, adblue;
    private static long time(Map<String,?> p,String k) { Object v=p.get(k);return v instanceof Long?(Long)v:0L; }
    private static String text(Map<String,?> p,String k) { Object v=p.get(k);return v instanceof String?(String)v:"—"; }
    CarDashboard(Map<String,?> p,boolean alive,long now) {
        boolean connected=Boolean.TRUE.equals(p.get("connected"));
        long updated=time(p,"updated");
        boolean fresh=CarReading.fresh(alive,connected,updated,now);
        boolean clogFresh=CarReading.fresh(alive,connected,time(p,"clog_updated"),now);
        int[] intervals=PollSchedule.values(p);
        boolean metricsFresh=PollSchedule.fresh(alive,connected,time(p,"metrics_updated"),now,PollSchedule.freshLimit(2,intervals));
        boolean pressureFresh=PollSchedule.fresh(alive,connected,time(p,"pressure_updated"),now,PollSchedule.freshLimit(3,intervals));
        String c=text(p,"clog"), pr=text(p,"progress");
        clog=CarReading.value(fresh&&clogFresh&&CarReading.validPercent(c,1000),c);
        progress=CarReading.value(fresh&&CarReading.validPercent(pr,100),pr);
        boolean ready=CarReading.ready(fresh,progress,clog);
        if(!alive)state=State.STOPPED;
        else if(!fresh)state=State.WAITING;
        else if(!ready)state=State.INCOMPLETE;
        else if(Boolean.TRUE.equals(p.get("regen_active")))state=State.REGEN;
        else if(text(p,"status").startsWith("Monitoraggio attivo"))state=State.NORMAL;
        else state=State.CHECKING;
        temp=CarReading.value(fresh&&metricsFresh,text(p,"temp"));
        pressure=CarReading.value(fresh&&pressureFresh,text(p,"pressure"));
        distance=CarReading.value(fresh&&PollSchedule.fresh(alive,connected,time(p,"km_time"),now,PollSchedule.freshLimit(4,intervals)),text(p,"km"));
        boolean batteryEnabled=!Boolean.FALSE.equals(p.get("battery_read"));
        boolean socEnabled=batteryEnabled&&!Boolean.FALSE.equals(p.get("battery_soc"));
        String soc=CarReading.value(PollSchedule.fresh(socEnabled,ready,time(p,"soc_time"),now,PollSchedule.freshLimit(5,intervals)),text(p,"soc"));
        double pct=ExtraSensors.percent(soc);batteryPercent=pct;
        String volts=CarReading.value(PollSchedule.fresh(batteryEnabled,ready,time(p,"volts_time"),now,PollSchedule.freshLimit(5,intervals)),text(p,"volts"));
        battery="Batteria auto: "+(Double.isFinite(pct)?String.format(Locale.ITALIAN,"%.0f%%",pct):"— %")+" · "+(volts.equals("—")?"— V":volts);
        adblue=new ExtraSensors.TankReading(p,alive,now).carText();
        long start=time(p,"cycle_start");
        long elapsed=state==State.REGEN&&start>0&&now>=start?(now-start)/1000:-1;
        duration=elapsed>=0?String.format(Locale.ROOT,"%02d:%02d",elapsed/60,elapsed%60):"—";
        Object g=p.get("quality_good"),b=p.get("quality_bad");int good=g instanceof Integer?(Integer)g:0,bad=b instanceof Integer?(Integer)b:0;
        age=fresh?"Dati ECU: "+((now-updated)/1000)+" s fa"+(good+bad>0?" · campioni "+good+"/"+(good+bad):""):"Dati ECU non disponibili";
        String recent="App creata da Stefano Bruno";long since=time(p,"profile_since");for(CycleStats.Entry entry:CycleStats.parse(text(p,CycleStats.KEY))){if(since>0&&entry.start>=since&&entry.outcome.equals("end")&&!entry.partial&&Double.isFinite(entry.clogEnd)&&entry.clogEnd>=0&&entry.clogEnd<=1000){recent=String.format(Locale.ITALIAN,"Ultimo ciclo osservato: %.0f %% residuo",entry.clogEnd);break;}}lastCycle=recent;
    }
    String status(){switch(state){case STOPPED:return "Monitoraggio non attivo";case WAITING:return "In attesa di dati ECU";case INCOMPLETE:return "Lettura FAP incompleta";case CHECKING:return "Lettura FAP OK · stato in verifica";case NORMAL:return "Monitoraggio attivo · ciclo non rilevato";default:return "Possibile rigenerazione in corso";}}
    String[] lines(){return new String[]{status(),age,"Intasamento: "+clog,"Avanzamento: "+progress,"Temperatura: "+temp,"Pressione: "+pressure,"Distanza ultimo ciclo: "+distance,state==State.REGEN?"Durata osservata: "+duration:lastCycle,battery,adblue};}
    String notification(){return status()+"\nFAP: "+clog+" · Avanzamento: "+progress+"\nTemperatura: "+temp+(state==State.REGEN?" · Durata: "+duration:"");}
}
