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
   for(String k:new String[]{"Mostra i sensori anche senza dati","Ricordamelo tra 7 giorni","Impossibile aprire PayPal","Cicli osservati: ","%d s fa","Notifica di attesa OBD","Apri Telegram","Unisciti alla community Telegram","Copia invito","La mia auto","Colore dell’app","Salva parcheggio automaticamente","Usa l’altoparlante del telefono","Notifiche solo sul telefono","Temperatura olio","Ultimi dati","5 secondi","Lettura disattivata"})
       if(!code.equals("it")&&k.equals(AppLanguage.tr(p,k)))throw new AssertionError(k+" "+code);
   System.out.println(code+" "+m.size()+" "+AppLanguage.tr(p,"La mia auto")+" / "+AppLanguage.tr(p,"5 secondi"));
  }
 }
}
