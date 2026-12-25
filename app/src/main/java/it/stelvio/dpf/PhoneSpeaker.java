package it.stelvio.dpf;

import android.media.*;
import android.os.Handler;
import java.util.function.Consumer;

/** Main-looper, per-alert routing. No call-mode, Bluetooth or global speaker changes. */
final class PhoneSpeaker {
    private final Handler handler;
    private final AudioManager manager;
    private final AudioAttributes attributes;
    private AudioTrack track;
    private boolean verified;
    private AlertPcm data;
    private Runnable onReady,onDone;
    private Consumer<String> onFailure;
    private final Runnable poll=this::check;

    PhoneSpeaker(Handler h,AudioManager m,AudioAttributes attrs){
        handler=h;manager=m;attributes=attrs;
    }
    void start(AlertPcm clip,Runnable ready,Runnable done,Consumer<String> failure){
        data=clip;onReady=ready;onDone=done;onFailure=failure;
        try{
            AudioDeviceInfo speaker=null;
            for(AudioDeviceInfo d:manager.getDevices(AudioManager.GET_DEVICES_OUTPUTS))
                if(d.getType()==AudioDeviceInfo.TYPE_BUILTIN_SPEAKER){speaker=d;break;}
            if(speaker==null){fail("Altoparlante telefono non disponibile");return;}
            AudioFormat format=new AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setSampleRate(clip.rate).setChannelMask(clip.channels==1?AudioFormat.CHANNEL_OUT_MONO:AudioFormat.CHANNEL_OUT_STEREO).build();
            track=new AudioTrack.Builder().setAudioAttributes(attributes).setAudioFormat(format)
                .setTransferMode(AudioTrack.MODE_STATIC).setBufferSizeInBytes(clip.samples.length*2).build();
            if(track.write(clip.samples,0,clip.samples.length)!=clip.samples.length ||
               !track.setPreferredDevice(speaker)||track.setVolume(0f)!=AudioTrack.SUCCESS){
                fail("Uscita telefono non impostata");return;
            }
            track.addOnRoutingChangedListener((AudioRouting.OnRoutingChangedListener)r->{
                if(track!=null&&verified)check();
            },handler);
            track.play();
            handler.postDelayed(poll,35);
        }catch(RuntimeException e){fail("Avvio telefono: "+e.getClass().getSimpleName());}
    }
    private void check(){
        handler.removeCallbacks(poll);
        if(track==null)return;
        try{
            int pos=track.getPlaybackHeadPosition();
            if(verified&&pos>=data.frames){Runnable finished=onDone;close();finished.run();return;}
            AudioDeviceInfo d=track.getRoutedDevice();
            boolean local=d!=null&&d.getType()==AudioDeviceInfo.TYPE_BUILTIN_SPEAKER;
            if(!verified&&pos>=data.leadFrames-data.rate/20){fail("Uscita telefono non confermata");return;}
            if(local&&!verified){
                verified=true;onReady.run();
                if(track==null)return;
                if(track.setVolume(1f)!=AudioTrack.SUCCESS){fail("Volume telefono non disponibile");return;}
            }else if(!local&&verified){fail("Uscita audio cambiata");return;}
            handler.postDelayed(poll,verified?45:25);
        }catch(RuntimeException e){fail("Controllo telefono: "+e.getClass().getSimpleName());}
    }
    private void fail(String why){close();onFailure.accept(why);}
    void close(){
        handler.removeCallbacks(poll);
        AudioTrack old=track;track=null;verified=false;
        if(old!=null){
            try{old.setVolume(0f);old.pause();old.flush();}catch(RuntimeException ignored){}
            old.release();
        }
    }
}
