package it.stelvio.dpf;
import java.util.Map;
import java.util.Arrays;

final class HomeTiles {
    static final String KEY="aa_home_v1";
    static final int CLOG=0,STATE=1,TEMP=2,PRESSURE=3,LAST=4,PROGRESS=5,OIL=6,RPM=7,COOLANT=8,VOLTS=9,LEVEL=10;
    static final String[] LABELS={"Intasamento FAP","Stato rigenerazione","Temperatura FAP","Pressione differenziale","Ultima rigenerazione","Avanzamento ciclo","Pressione olio","Regime motore","Liquido refrigerante","Tensione OBD","Livello olio ECU"};
    static int[] defaults(boolean oil){return new int[]{STATE,PROGRESS,CLOG,TEMP,PRESSURE,oil?OIL:LAST};}
    static String key(boolean oil){return KEY+(oil?"_oil":"_base");}
    static boolean allowed(int id,boolean oil){return id>=0&&id<LABELS.length&&(oil||(id!=OIL&&id!=LEVEL));}
    static int[] load(Map<String,?> p,boolean oil){
        Object raw=p.get(key(oil));
        if(raw instanceof String){
            String[] ids=((String)raw).split(",",-1);
            if(ids.length==6)try{
                int[] out=new int[6];boolean[] used=new boolean[LABELS.length];
                for(int i=0;i<6;i++){
                    int id=Integer.parseInt(ids[i]);
                    if(!allowed(id,oil)||used[id])return defaults(oil);
                    out[i]=id;used[id]=true;
                }
                return out;
            }catch(NumberFormatException ignored){}
        }
        return defaults(oil);
    }
    static void choose(int[] ids,int slot,int id,boolean oil){
        if(!allowed(id,oil)||slot<0||slot>=ids.length)return;
        for(int i=0;i<ids.length;i++)if(ids[i]==id){ids[i]=ids[slot];break;}
        ids[slot]=id;
    }
    static String encode(int[] ids){return Arrays.toString(ids).replace(" ","").replace("[","").replace("]","");}
    static String[][] arrange(String[][] data,int[] order,boolean active){
        String[][] result=new String[6][];
        for(int i=0;i<6;i++){
            int id=order[i];String[] v=data[id];
            result[i]=new String[]{v[0],v[1],v[2],Integer.toString(id),active?"1":"0"};
        }
        return result;
    }
}
