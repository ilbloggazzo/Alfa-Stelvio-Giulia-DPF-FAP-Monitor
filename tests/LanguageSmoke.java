package it.stelvio.dpf;
import java.util.*;
import android.content.SharedPreferences;
public class LanguageSmoke {
 public static void main(String[] args) throws Exception {
  var field=AppLanguage.class.getDeclaredField("TEXT");field.setAccessible(true);
  Map<?,?> m=(Map<?,?>)field.get(null);
  var en=AppLanguage.class.getDeclaredField("EN");en.setAccessible(true);
  if(!((Map<?,?>)en.get(null)).keySet().equals(m.keySet()))throw new AssertionError("different keys");
  for(String code:AppLanguage.CODES){
   SharedPreferences p=(SharedPreferences)java.lang.reflect.Proxy.newProxyInstance(LanguageSmoke.class.getClassLoader(),new Class[]{SharedPreferences.class},(a,b,c)->code);
   for(Object key:m.keySet()){
     String k=(String)key,v=AppLanguage.tr(p,k);
     if(v==null||v.trim().isEmpty()||v.startsWith("null")||code.equals("it")&&!k.equals(v))throw new AssertionError(k+" "+code);
     if(k.equals("%d s fa")||k.contains("%d s se")){if(!String.format(AppLanguage.locale(p),v,45L).contains("45"))throw new AssertionError(v);}
     if(k.contains("%s salvata")){if(!String.format(AppLanguage.locale(p),v,"Giulia").contains("Giulia"))throw new AssertionError(v);}
   }
   if(!String.format(AppLanguage.locale(p), AppLanguage.tr(p,"Intervallo indicativo: %.0f–%.0f km"),100d,300d).contains("100–300"))throw new AssertionError(code);
   for(String label:HomeTiles.LABELS)if(!m.containsKey(label))throw new AssertionError(label);
   for(String job:ServiceEntry.JOBS)if(!job.equals("AdBlue")&&!m.containsKey(job))throw new AssertionError(job);
   for(String k:new String[]{"Possibile rigenerazione FAP","Ciclo non più rilevato","Riquadri Android Auto","In corso","Tempo trascorso","Verifica stato in corso","Interrompi","La voce annuncia gli eventi attivi, come l’inizio e la fine della rigenerazione.","Prova a riprodurre voce e segnali dal telefono anche con Android Auto collegato.","Chiede ad Android di non inviare le notifiche all’auto o allo smartwatch. La voce si regola separatamente.","Per nascondere la notifica fuori dall’auto, disattiva solo questa categoria in Android. La ricerca del lettore resta attiva.","Aggiunge un tono agli avvisi FAP. Puoi usarlo anche con la voce disattivata.","Fa vibrare il telefono per gli avvisi attivi. Attivala per usare le modalità qui sotto.","L’app comanda la vibrazione direttamente. Provala se le notifiche Android non vibrano.","Se il volume è basso, l’app lo alza per l’avviso. Poi lo ripristina se non lo hai cambiato.","Con Vibrazione attiva, usa la vibrazione degli allarmi se Android lo consente. La modalità Non disturbare può limitarla.","Ti avvisa una volta per sessione se il FAP raggiunge o supera il 90%. La soglia da sola non indica che la rigenerazione sia iniziata.","Il tono conferma che l’app ha letto intasamento e avanzamento dalla centralina.","Ti avvisa quando rileva una rigenerazione, anche se era già iniziata al collegamento.","Ti avvisa quando l’app rileva la fine del ciclo.","Segnala che la lettura si è interrotta durante un ciclo prima di poterne confermare la fine.","Usa lo storico per stimare quando potrebbe iniziare il prossimo ciclo. È una previsione.","Segnala un tentativo di lettura non riuscito tramite il lettore OBD.","Segnala la perdita di contatto con la centralina. Se la vibrazione è attiva, richiede due impulsi senza avviso vocale.","Apri KingInstaller su GitHub","Registro interventi","Viscosità olio","Scegli interventi","Modifica intervento","Mostra i sensori anche senza dati","Ricordamelo tra 7 giorni","Impossibile aprire PayPal","Cicli osservati: ","%d s fa","Notifica di attesa OBD","Apri Telegram","Unisciti alla community Telegram","Copia invito","La mia auto","Colore dell’app","Salva parcheggio automaticamente","Usa l’altoparlante del telefono","Notifiche solo sul telefono","Temperatura olio","Ultimi dati","5 secondi","Lettura disattivata"})
       if(!code.equals("it")&&k.equals(AppLanguage.tr(p,k)))throw new AssertionError(k+" "+code);
   System.out.println(code+" "+m.size()+" "+AppLanguage.tr(p,"La mia auto")+" / "+AppLanguage.tr(p,"5 secondi"));
  }
 }
}
