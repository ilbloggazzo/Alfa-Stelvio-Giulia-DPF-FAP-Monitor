package it.stelvio.dpf;
import java.time.LocalDate;
public class ServiceEntrySmoke{
    static void check(boolean b){if(!b)throw new AssertionError();}
    public static void main(String[] args){
        LocalDate d=LocalDate.of(2024,2,29);
        for(int i=0;i<ServiceEntry.JOBS.length;i++){
            ServiceEntry a=new ServiceEntry(d,"82500",1L<<i,"0W-30","Olio | è","1\n2");
            ServiceEntry b=ServiceEntry.parse(a.pack());
            check(b.jobs==a.jobs&&b.date.equals(d)&&b.km.equals("82500")&&b.notes.equals(a.notes)&&b.oil.equals(a.oil)&&b.grade.equals(a.grade));
        }
        check(ServiceEntry.parse(new ServiceEntry(d,"",0,"","","").pack()).empty());
        check(!new ServiceEntry(d,"",0,"","","Lavoro").empty());
        check(!ServiceEntry.book("Giulia").equals(ServiceEntry.book("Stelvio")));
        try{new ServiceEntry(d,"-1",1,"","","");throw new AssertionError();}catch(IllegalArgumentException ok){}
        System.out.println("ServiceEntrySmoke OK");
    }
}
