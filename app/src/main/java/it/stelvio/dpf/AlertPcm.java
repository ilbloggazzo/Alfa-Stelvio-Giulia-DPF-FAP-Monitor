package it.stelvio.dpf;

import java.io.*;
import java.nio.*;

/** Convert short Android TTS WAVE prompts to signed PCM16 with a silent routing lead-in. */
final class AlertPcm {
    final int rate, channels, leadFrames, frames;
    final short[] samples;

    private AlertPcm(int hz,int ch,short[] speech,int tone) {
        rate=hz; channels=ch; leadFrames=hz*4/10;
        int prefix=tone==0?0:hz/2;
        frames=leadFrames+prefix+speech.length/ch;
        samples=new short[frames*ch];
        if(tone!=0){
            int pulse=hz/8;
            for(int i=0;i<prefix;i++){
                int t=i%(hz/5);
                if(t>=pulse || (tone==1 && i>=hz/5) || i>=hz*2/5)continue;
                double ramp=Math.min(1,Math.min(t,pulse-t)*200.0/hz);
                double freq=tone==3?1040:880;
                short value=(short)(9500*ramp*Math.sin(2*Math.PI*freq*t/hz));
                for(int c=0;c<ch;c++)samples[(leadFrames+i)*ch+c]=value;
            }
        }
        System.arraycopy(speech,0,samples,(leadFrames+prefix)*ch,speech.length);
    }

    static AlertPcm beep(int tone){return new AlertPcm(24000,1,new short[0],tone);}
    static AlertPcm read(File file,int tone)throws IOException {
        long size=file.length();
        if(size<44 || size>5000000)throw new IOException("Dimensione voce");
        byte[] raw=new byte[(int)size];
        try(DataInputStream in=new DataInputStream(new FileInputStream(file))){in.readFully(raw);}
        ByteBuffer b=ByteBuffer.wrap(raw).order(ByteOrder.LITTLE_ENDIAN);
        if(b.getInt(0)!=0x46464952||b.getInt(8)!=0x45564157)throw new IOException("Formato voce");
        int hz=0,ch=0,fmt=0,bits=0;
        for(int p=12;p<=raw.length-8;){
            int tag=b.getInt(p),len=b.getInt(p+4);p+=8;
            if(len<0||len>raw.length-p)throw new IOException("Voce incompleta");
            if(tag==0x20746d66&&len>=16){
                fmt=b.getShort(p);ch=b.getShort(p+2);hz=b.getInt(p+4);bits=b.getShort(p+14);
            }else if(tag==0x61746164){
                if(hz<8000||hz>96000||(ch!=1&&ch!=2)||
                   !((fmt==1&&(bits==8||bits==16))||(fmt==3&&bits==32)))break;
                int width=bits/8;
                if(len==0||len%(width*ch)!=0||len/width>hz*ch*10)break;
                short[] pcm=new short[len/width];b.position(p);
                for(int i=0;i<pcm.length;i++){
                    if(bits==16)pcm[i]=b.getShort();
                    else if(bits==8)pcm[i]=(short)(((b.get()&255)-128)<<8);
                    else pcm[i]=(short)(32767*Math.max(-1f,Math.min(1f,b.getFloat())));
                }
                return new AlertPcm(hz,ch,pcm,tone);
            }
            p+=len+(len&1);
        }
        throw new IOException("Formato voce non supportato");
    }
}
