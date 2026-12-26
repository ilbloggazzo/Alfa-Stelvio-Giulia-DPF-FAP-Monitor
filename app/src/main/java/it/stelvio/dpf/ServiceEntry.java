package it.stelvio.dpf;

import java.util.Base64;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;

final class ServiceEntry {
    // Append only. The position is the persistent bit for each job.
    static final String[] JOBS={"Olio motore","Filtro olio","Filtro aria","Filtro abitacolo","Filtro gasolio",
        "Distribuzione","Cinghia servizi","Pompa acqua","Liquido refrigerante","Liquido freni",
        "Pastiglie anteriori","Pastiglie posteriori","Dischi anteriori","Dischi posteriori",
        "Olio cambio","Filtro cambio","Olio differenziale","Olio ripartitore","Batteria auto",
        "Pneumatici","Ammortizzatori","Candelette","Spazzole tergicristallo","Climatizzatore","AdBlue","Altro"};
    static final String[] GRADES={"—","0W-16","0W-20","0W-30","0W-40","5W-20","5W-30","5W-40","5W-50","10W-30","10W-40","10W-60","15W-40","20W-50"};
    final LocalDate date;
    final String km,grade,oil,notes;
    final long jobs;
    ServiceEntry(LocalDate date,String km,long jobs,String grade,String oil,String notes){
        this.date=date;this.km=km.trim();this.jobs=jobs;this.grade=grade;this.oil=oil.trim();this.notes=notes.trim();
        if(!this.km.matches("[0-9]{0,8}")||jobs<0)throw new IllegalArgumentException();
    }
    boolean empty(){return jobs==0&&grade.isEmpty()&&oil.isEmpty()&&notes.isEmpty();}
    static String book(String model){return "service_book_v1_"+model;}
    private static String enc(String x){return Base64.getEncoder().encodeToString(x.getBytes(StandardCharsets.UTF_8));}
    private static String dec(String x){return new String(Base64.getDecoder().decode(x),StandardCharsets.UTF_8);}
    String pack(){return date+"|"+km+"|"+jobs+"|"+enc(grade)+"|"+enc(oil)+"|"+enc(notes);}
    static ServiceEntry parse(String value){
        String[] x=value.split("[|]",-1);
        if(x.length!=6)throw new IllegalArgumentException();
        return new ServiceEntry(LocalDate.parse(x[0]),x[1],Long.parseLong(x[2]),dec(x[3]),dec(x[4]),dec(x[5]));
    }
}
