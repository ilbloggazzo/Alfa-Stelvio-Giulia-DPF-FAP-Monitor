package it.stelvio.dpf;
public class ParkingSmoke {
 static void check(boolean ok){if(!ok)throw new AssertionError();}
 public static void main(String[] args){
  check(ParkingRule.usable(7000,12,0));check(ParkingRule.usable(9500,17,1.3f));
  check(!ParkingRule.usable(20001,10,0));check(!ParkingRule.usable(1,80,0));
  check(!ParkingRule.usable(1,10,12));check(!ParkingRule.usable(1,10,-1));
  check(!ParkingRule.moved(1.3f,40,9));check(ParkingRule.moved(6,23,10));check(ParkingRule.moved(0,120,20));
  check(ParkingRule.waitMs(false,true,true)==0);check(ParkingRule.waitMs(true,true,true)==75000);
  check(ParkingRule.waitMs(true,false,true)==45000);check(ParkingRule.waitMs(true,false,false)==30000);
  System.out.println("ParkingSmoke OK");
 }
}
