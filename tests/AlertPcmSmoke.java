package it.stelvio.dpf;
import java.io.*;
import java.nio.*;
import java.nio.file.Files;
public class AlertPcmSmoke {
 public static void main(String[] args)throws Exception{
    File f=File.createTempFile("voice-test-",".wav");
    try{
        for(int ch:new int[]{1,2})for(int bits:new int[]{8,16,32}){
            int rate=24000,width=ch*bits/8,len=width*240;
            ByteBuffer b=ByteBuffer.allocate(44+len).order(ByteOrder.LITTLE_ENDIAN);
            b.putInt(0x46464952).putInt(36+len).putInt(0x45564157).putInt(0x20746d66).putInt(16)
             .putShort((short)(bits==32?3:1)).putShort((short)ch).putInt(rate).putInt(rate*width)
             .putShort((short)width).putShort((short)bits).putInt(0x61746164).putInt(len);
            while(b.hasRemaining()){if(bits==32)b.putFloat(.5f);else if(bits==16)b.putShort((short)10000);else b.put((byte)180);}
            Files.write(f.toPath(),b.array());
            for(int tone=0;tone<=3;tone++){
                AlertPcm a=AlertPcm.read(f,tone);
                if(a.channels!=ch||a.frames!=9600+240+(tone==0?0:12000)||a.samples[a.samples.length-1]<=0)throw new AssertionError();
                for(int i=0;i<9600*ch;i++)if(a.samples[i]!=0)throw new AssertionError();
            }
            b.putInt(40,len+500);Files.write(f.toPath(),b.array());
            try{AlertPcm.read(f,0);throw new AssertionError();}catch(IOException ok){}
        }
    }finally{f.delete();}
    System.out.println("AlertPcmSmoke OK");
 }
}
