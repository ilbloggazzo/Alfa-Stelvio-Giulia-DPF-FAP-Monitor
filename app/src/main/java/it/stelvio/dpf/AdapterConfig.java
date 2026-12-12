package it.stelvio.dpf;
final class AdapterConfig {
    static boolean localIp(String ip){String[] a=ip.split("\\.",-1);if(a.length!=4)return false;int[] n=new int[4];try{for(int i=0;i<4;i++){if(!a[i].matches("[0-9]{1,3}"))return false;n[i]=Integer.parseInt(a[i]);if(n[i]>255)return false;}}catch(NumberFormatException e){return false;}return n[0]==10||(n[0]==172&&n[1]>=16&&n[1]<=31)||(n[0]==192&&n[1]==168);}
    static boolean wifi(String mode){return "wifi".equals(mode);}
    static boolean classic(String mode){return "classic".equals(mode);}
}
