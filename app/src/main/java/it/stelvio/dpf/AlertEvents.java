package it.stelvio.dpf;
/** Event switches and bounded local log. Does not claim an audio request was heard. */
final class AlertEvents {
 static boolean disconnectOnly(String title){return "Comunicazione centralina interrotta".equals(title);}
 static long[] disconnectPattern(){return new long[]{0,650,220,650};}
 static String key(String title){switch(title){case "Possibile rigenerazione FAP":return "alert_start";case "Ciclo non più rilevato":return "alert_end";case "Possibile rigenerazione interrotta":return "alert_interrupted";default:return "";}}
 static String append(String old,String row,int max){StringBuilder b=new StringBuilder();int n=0;for(String line:(row.replace('\n',' ')+"\n"+old).split("\n")){if(line.trim().isEmpty())continue;if(n++>=max)break;b.append(line).append('\n');}return b.toString();}
}
