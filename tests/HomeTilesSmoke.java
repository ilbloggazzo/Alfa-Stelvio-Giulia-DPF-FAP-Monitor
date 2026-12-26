package it.stelvio.dpf;
import java.util.*;
public class HomeTilesSmoke {
    static void check(boolean b){if(!b)throw new AssertionError();}
    public static void main(String[] args){
        Map<String,String> p=new HashMap<>();
        check(Arrays.equals(HomeTiles.load(p,true),new int[]{1,5,0,2,3,6}));
        check(Arrays.equals(HomeTiles.load(p,false),new int[]{1,5,0,2,3,4}));
        for(boolean oil:new boolean[]{false,true}){
            int[] a=HomeTiles.defaults(oil);
            HomeTiles.choose(a,0,5,oil);check(a[1]==1&&a[0]==5);
            for(int i=0;i<6;i++)for(int j=0;j<11;j++){
                HomeTiles.choose(a,i,j,oil);
                check(Arrays.stream(a).distinct().count()==6);
                check(HomeTiles.allowed(a[i],oil));
                check(!HomeTiles.allowed(j,oil)||a[i]==j);
                p.put(HomeTiles.key(oil),HomeTiles.encode(a));
                check(Arrays.equals(a,HomeTiles.load(p,oil)));
            }
            String[][] v=new String[11][3];
            for(int id=0;id<11;id++)v[id]=new String[]{"name",""+id,"info"};
            for(boolean active:new boolean[]{true,false}){
                String[][] r=HomeTiles.arrange(v,a,active);
                for(int i=0;i<6;i++)check(r[i][1].equals(""+a[i])&&r[i][3].equals(r[i][1])&&r[i][4].equals(active?"1":"0"));
            }
            for(String bad:new String[]{"0,1,1,3,4,5","1,5,0,3,-2,7","2,3,abc","99,1,2,3,4,5"}){
                p.put(HomeTiles.key(oil),bad);check(Arrays.equals(HomeTiles.load(p,oil),HomeTiles.defaults(oil)));
            }
        }
        System.out.println("HomeTilesSmoke OK");
    }
}
