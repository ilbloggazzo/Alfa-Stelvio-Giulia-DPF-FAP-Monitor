package it.stelvio.dpf;

/** No Android dependencies: validation and daily scheduling. */
final class UpdatePolicy {
    static final String BASE="https://www.brunoriservice.it/dpf-monitor/";
    static final long DAY_MS=86400000L, MAX_APK=100L*1024*1024;
    static boolean due(long last,long now){return last<=0||now<last||now-last>=DAY_MS;}
    static boolean newer(long offered,long installed){return offered>installed&&offered<=Integer.MAX_VALUE;}
    static boolean validFile(String name){return name!=null&&name.matches("[A-Za-z0-9][A-Za-z0-9._-]{0,119}\\.apk")&&!name.contains("..");}
    static boolean validHash(String sha){return sha!=null&&sha.matches("[0-9a-fA-F]{64}");}
    static boolean validSize(long size){return size>0&&size<=MAX_APK;}
    static String hex(byte[] bytes){StringBuilder s=new StringBuilder(bytes.length*2);for(byte b:bytes){int x=b&255;s.append(Character.forDigit(x>>>4,16)).append(Character.forDigit(x&15,16));}return s.toString();}
}
