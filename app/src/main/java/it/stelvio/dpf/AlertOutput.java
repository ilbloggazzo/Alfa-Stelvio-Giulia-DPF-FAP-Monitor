package it.stelvio.dpf;

import android.app.NotificationManager;
import android.content.Context;
import android.media.AudioAttributes;
import android.media.AudioFocusRequest;
import android.media.AudioManager;
import android.media.ToneGenerator;
import android.os.*;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import java.util.Locale;
import java.util.function.Consumer;

/** Independent audible and haptic outputs; all entry points run on main looper. */
final class AlertOutput {
    private final Context ctx;
    private final Handler h=new Handler(Looper.getMainLooper());
    private final AudioManager audio;
    private final NotificationManager nm;
    private final AudioAttributes attrs=new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build();
    private final AudioFocusRequest focus=new AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK).setAudioAttributes(attrs).setOnAudioFocusChangeListener(change->{if(change==AudioManager.AUDIOFOCUS_LOSS||change==AudioManager.AUDIOFOCUS_LOSS_TRANSIENT)h.post(()->{if(this.held&&this.current!=null)retryCurrent(AppLanguage.tr(this.prefs,"Focus audio perso"));});},h).build();
    private TextToSpeech tts;
    private ToneGenerator tone;
    private PhoneSpeaker phone;
    private java.io.File speechFile;
    private int phoneTone;
    private final java.util.concurrent.ExecutorService decoder=java.util.concurrent.Executors.newSingleThreadExecutor();
    private boolean ready, initialized, closed, held;
    private static AlertOutput audioOwner;
    private int originalVolume=-1, boostedVolume=-1;
    private boolean originalMuted, mutedAfterAdjustment;
    private android.content.SharedPreferences prefs;
    private long generation;
    private final java.util.ArrayDeque<Job> queue=new java.util.ArrayDeque<>();
    private Job current;
    private boolean drainScheduled;
    private static final long MAX_AGE=30000L;
    private static final class Job {
        final String message; final boolean beep,voice,forceMinimum; final Consumer<String> report;
        final long created=SystemClock.elapsedRealtime(); int retries;
        Job(String message,boolean beep,boolean voice,boolean forceMinimum,Consumer<String> report){this.message=message;this.beep=beep;this.voice=voice;this.forceMinimum=forceMinimum;this.report=report;}
    }
    AlertOutput(Context context){
        ctx=context.getApplicationContext();prefs=ctx.getSharedPreferences(MonitorService.PREF,0);audio=ctx.getSystemService(AudioManager.class);nm=ctx.getSystemService(NotificationManager.class);
        tts=new TextToSpeech(ctx,result->h.post(()->{
            if(closed||tts==null)return;
            initialized=true;
            if(result==TextToSpeech.SUCCESS){ready=tts.setLanguage(AppLanguage.locale(prefs))>=TextToSpeech.LANG_AVAILABLE;tts.setAudioAttributes(attrs);tts.setOnUtteranceProgressListener(new UtteranceProgressListener(){
                @Override public void onStart(String id){h.post(()->{if(speechFile==null&&current!=null&&Long.toString(generation).equals(id))current.report.accept(AppLanguage.tr(prefs,"Riproduzione vocale avviata. ")+diagnostic());});}
                @Override public void onDone(String id){h.post(()->finish(id));}
                @Override public void onError(String id){h.post(()->{if(Long.toString(generation).equals(id)&&current!=null)voiceFailed(AppLanguage.tr(prefs,"Errore voce"));});}
            });}
            drain();
        }));
    }
    private Vibrator vibrator(){if(Build.VERSION.SDK_INT>=31){VibratorManager m=ctx.getSystemService(VibratorManager.class);return m==null?null:m.getDefaultVibrator();}return ctx.getSystemService(Vibrator.class);}
    String testVibration(){return testVibration(prefs.getBoolean("priority_vibration",true));}
    String testVibration(boolean priority){return vibratePattern(priority,AlertChannel.PATTERN.clone()," (2,64 s)");}
    String playDisconnectVibration(){return vibratePattern(prefs.getBoolean("priority_vibration",true),AlertEvents.disconnectPattern(),AppLanguage.tr(prefs," (due impulsi)"));}
    private String vibratePattern(boolean priority,long[] pattern,String description){
        if(quiet())return AppLanguage.tr(prefs,"Non disturbare attivo: vibrazione non richiesta.");
        try{Vibrator v=vibrator();if(v==null||!v.hasVibrator())return AppLanguage.tr(prefs,"Motore vibrazione non rilevato.");
            int[] amplitudes=new int[pattern.length];for(int i=1;i<amplitudes.length;i+=2)amplitudes[i]=255;
            VibrationEffect effect=v.hasAmplitudeControl()?VibrationEffect.createWaveform(pattern,amplitudes,-1):VibrationEffect.createWaveform(pattern,-1);
            if(Build.VERSION.SDK_INT>=33)v.vibrate(effect,new VibrationAttributes.Builder().setUsage(priority?VibrationAttributes.USAGE_ALARM:VibrationAttributes.USAGE_NOTIFICATION).build());
            else v.vibrate(effect,new AudioAttributes.Builder().setUsage(priority?AudioAttributes.USAGE_ALARM:AudioAttributes.USAGE_NOTIFICATION).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build());
            return (priority?AppLanguage.tr(prefs,"Vibrazione prioritaria (profilo allarme)"):AppLanguage.tr(prefs,"Vibrazione diretta"))+AppLanguage.tr(prefs," richiesta")+description+AppLanguage.tr(prefs,". Conferma al tatto; Android può limitarla.");
        }catch(RuntimeException e){return AppLanguage.tr(prefs,"Errore vibrazione: ")+e.getClass().getSimpleName()+" · "+e.getMessage();}
    }
    private boolean quiet(){return nm.getCurrentInterruptionFilter()!=NotificationManager.INTERRUPTION_FILTER_ALL && nm.getCurrentInterruptionFilter()!=NotificationManager.INTERRUPTION_FILTER_UNKNOWN;}
    String diagnostic(){return AppLanguage.tr(prefs,"Voce: ")+(ready?(AppLanguage.name(prefs)+" OK"):initialized?AppLanguage.tr(prefs,"lingua non disponibile"):AppLanguage.tr(prefs,"inizializzazione…"))+AppLanguage.tr(prefs," · Volume media: ")+audio.getStreamVolume(AudioManager.STREAM_MUSIC)+"/"+audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC)+AppLanguage.tr(prefs," · Media muto: ")+(audio.isStreamMute(AudioManager.STREAM_MUSIC)?AppLanguage.tr(prefs,"sì"):AppLanguage.tr(prefs,"no"))+AppLanguage.tr(prefs," · Vibrazione: ")+(vibrator()!=null&&vibrator().hasVibrator()?AppLanguage.tr(prefs,"disponibile"):AppLanguage.tr(prefs,"assente"))+(audio.getRingerMode()==AudioManager.RINGER_MODE_SILENT?AppLanguage.tr(prefs," · Suoneria silenziosa"):audio.getRingerMode()==AudioManager.RINGER_MODE_VIBRATE?AppLanguage.tr(prefs," · Suoneria in vibrazione"):AppLanguage.tr(prefs," · Suoneria normale"))+(quiet()?AppLanguage.tr(prefs," · Non disturbare attivo"):"")+channelDiagnostic();}
    String channelDiagnostic(){android.app.NotificationChannel c=nm.getNotificationChannel(AlertChannel.HAPTIC);return AppLanguage.tr(prefs," · Notifiche: ")+(nm.areNotificationsEnabled()?AppLanguage.tr(prefs,"abilitate"):AppLanguage.tr(prefs,"bloccate"))+AppLanguage.tr(prefs," · Canale vibrazione: ")+(c==null?AppLanguage.tr(prefs,"non creato"):c.getImportance()==NotificationManager.IMPORTANCE_NONE?AppLanguage.tr(prefs,"bloccato"):c.shouldVibrate()?AppLanguage.tr(prefs,"attivo"):"disattivato");}
    void play(String message,boolean beep,boolean voice,boolean vibrate,Consumer<String> report){
        play(message,beep,voice,vibrate,false,report);
    }
    void playConnection(Consumer<String> report){playConnection(false,report);}
    void playConnection(boolean voice,Consumer<String> report){
        String model="Giulia".equals(prefs.getString("model","Stelvio"))?"Giulia":"Stelvio";
        play(model+" connessa. Monitoraggio FAP attivo.",true,voice,false,true,report);
    }
    private void play(String message,boolean beep,boolean voice,boolean vibrate,boolean forceMinimum,Consumer<String> report){
        if(closed)return;
        if(quiet()){report.accept(AppLanguage.tr(prefs,"Non disturbare attivo: avvisi diretti sospesi. ")+diagnostic());return;}
        if(vibrate){String result=testVibration();report.accept(result);if(!beep&&!voice)return;}
        if(!beep&&!voice){report.accept(diagnostic());return;}
        if(queue.size()>=12){report.accept(AppLanguage.tr(prefs,"Coda audio piena: avviso sonoro non accodato."));return;}
        queue.addLast(new Job(message,beep,voice,forceMinimum,report));
        if(current!=null||audioOwner!=null)report.accept(AppLanguage.tr(prefs,"Avviso audio in coda."));
        drain();
    }
    private void scheduleDrain(long delay){
        if(closed||drainScheduled)return;
        drainScheduled=true;h.postDelayed(()->{drainScheduled=false;drain();},delay);
    }
    private void drain(){
        if(closed||current!=null||drainScheduled)return;
        while(!queue.isEmpty()&&SystemClock.elapsedRealtime()-queue.peekFirst().created>MAX_AGE){queue.removeFirst().report.accept(AppLanguage.tr(prefs,"Avviso audio scaduto in coda."));}
        if(queue.isEmpty())return;
        if(audioOwner!=null&&audioOwner!=this){scheduleDrain(350);return;}
        Job job=queue.peekFirst();
        if(job.voice&&!initialized&&SystemClock.elapsedRealtime()-job.created<5000){scheduleDrain(350);return;}
        current=queue.removeFirst();
        if(quiet()){job.report.accept(AppLanguage.tr(prefs,"Non disturbare attivo: avviso audio sospeso."));complete();return;}
        int granted;try{granted=audio.requestAudioFocus(focus);}catch(RuntimeException e){granted=AudioManager.AUDIOFOCUS_REQUEST_FAILED;}
        if(granted!=AudioManager.AUDIOFOCUS_REQUEST_GRANTED){retryCurrent(AppLanguage.tr(prefs,"Focus audio non disponibile"));return;}
        held=true;audioOwner=this;long token=++generation;

        if(job.voice&&tts!=null&&initialized)ready=tts.setLanguage(AppLanguage.locale(prefs))>=TextToSpeech.LANG_AVAILABLE;
        boolean actualVoice=job.voice&&ready,actualBeep=job.beep||(job.voice&&!ready);
        h.postDelayed(()->{if(current==job&&generation==token)retryCurrent(AppLanguage.tr(prefs,"Timeout audio"));},13000);
        if(prefs.getBoolean("phone_speaker",true)){
            phoneTone=actualBeep?2:0;
            if(actualBeep&&prefs.getBoolean("distinct_tones",false)){
                if(job.forceMinimum)phoneTone=3;
                else if(job.message.startsWith("Ciclo non più"))phoneTone=1;
            }
            if(actualVoice){
                try{
                    speechFile=java.io.File.createTempFile("fap-voice-", ".wav",ctx.getCacheDir());
                    int result=tts.synthesizeToFile(AppLanguage.tr(prefs,job.message),new Bundle(),speechFile,Long.toString(token));
                    if(result==TextToSpeech.ERROR)voiceFailed(AppLanguage.tr(prefs,"Sintesi vocale non disponibile"));
                }catch(java.io.IOException|RuntimeException e){voiceFailed(AppLanguage.tr(prefs,"Preparazione voce non riuscita"));}
            }else playPhone(AlertPcm.beep(phoneTone),job,token,job.voice?AppLanguage.tr(prefs,"Voce non disponibile, solo tono"):AppLanguage.tr(prefs,"Tono"));
            return;
        }
        String volumeResult=raiseVolume(job.forceMinimum);
        if(actualBeep){try{tone=new ToneGenerator(AudioManager.STREAM_MUSIC,85);int type=ToneGenerator.TONE_PROP_BEEP2;if(prefs.getBoolean("distinct_tones",false)){if(job.forceMinimum)type=ToneGenerator.TONE_PROP_ACK;else if(job.message.startsWith("Ciclo non più"))type=ToneGenerator.TONE_PROP_BEEP;else if(job.message.startsWith("Possibile rigenerazione FAP"))type=ToneGenerator.TONE_PROP_BEEP2;}tone.startTone(type,450);}catch(RuntimeException e){job.report.accept(AppLanguage.tr(prefs,"Tono non disponibile: ")+e.getMessage());}}
        h.postDelayed(()->{
            if(closed||current!=job||generation!=token)return;
            releaseTone();
            if(quiet()){job.report.accept(AppLanguage.tr(prefs,"Non disturbare attivo: avviso sospeso."));complete();return;}
            if(actualVoice){
                // Some TTS engines choose a notification stream when no explicit stream is supplied.
                // Keep speech on the same media stream as the tone and audio focus, including vibrate mode.
                try{
                    tts.setAudioAttributes(attrs);
                    Bundle params=new Bundle();params.putInt(TextToSpeech.Engine.KEY_PARAM_STREAM,AudioManager.STREAM_MUSIC);params.putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME,1f);
                    int result=tts.speak(AppLanguage.tr(prefs,job.message),TextToSpeech.QUEUE_FLUSH,params,Long.toString(token));
                    if(result==TextToSpeech.ERROR)retryCurrent(AppLanguage.tr(prefs,"Errore sintetizzatore vocale"));else job.report.accept(AppLanguage.tr(prefs,"Avviso vocale richiesto (stream media). ")+volumeResult+diagnostic());
                }catch(RuntimeException e){retryCurrent(AppLanguage.tr(prefs,"Errore voce: ")+e.getClass().getSimpleName());}
            }
            else{job.report.accept((job.voice?AppLanguage.tr(prefs,"Voce nella lingua scelta non disponibile; richiesto tono sostitutivo. "):(job.forceMinimum?AppLanguage.tr(prefs,"Tono connessione richiesto. "):AppLanguage.tr(prefs,"Tono richiesto. ")))+volumeResult+diagnostic());complete();}
        },actualBeep?550:0);
    }
    private void voiceFailed(String reason){
        Job job=current;
        if(job==null||phone!=null)return;
        if(job.retries>0&&prefs.getBoolean("phone_speaker",true)){
            job.report.accept(reason+AppLanguage.tr(prefs,". Tono sostitutivo richiesto."));
            playPhone(AlertPcm.beep(phoneTone==0?2:phoneTone),job,generation,AppLanguage.tr(prefs,"Tono sostitutivo"));
        }else retryCurrent(reason);
    }
    private void finish(String id){
        if(current==null||!Long.toString(generation).equals(id))return;
        if(speechFile==null){current.report.accept(AppLanguage.tr(prefs,"Riproduzione vocale terminata. ")+diagnostic());complete();return;}
        final java.io.File source=speechFile;
        final Job job=current;
        final long token=generation;
        final int beep=phoneTone;
        decoder.execute(()->{
            try{
                AlertPcm clip=AlertPcm.read(source,beep);
                h.post(()->playPhone(clip,job,token,AppLanguage.tr(prefs,"Avviso vocale")));
            }catch(java.io.IOException|RuntimeException e){
                h.post(()->{
                    if(current==job&&generation==token)voiceFailed(AppLanguage.tr(prefs,"Formato voce non disponibile"));
                });
            }finally{source.delete();}
        });
    }
    private void playPhone(AlertPcm clip,Job job,long token,String kind){
        if(closed||current!=job||generation!=token||phone!=null)return;
        if(quiet()){job.report.accept(AppLanguage.tr(prefs,"Non disturbare attivo: avviso sospeso."));complete();return;}
        phone=new PhoneSpeaker(h,audio,attrs);
        phone.start(clip,()->{
            if(quiet()){job.report.accept(AppLanguage.tr(prefs,"Non disturbare attivo: avviso sospeso."));complete();return;}
            String result=raiseVolume(job.forceMinimum);
            job.report.accept(kind+AppLanguage.tr(prefs," · uscita rilevata: altoparlante telefono. ")+result+diagnostic());
        },()->{
            if(current!=job||generation!=token)return;
            job.report.accept(kind+AppLanguage.tr(prefs," terminato · altoparlante telefono. ")+diagnostic());
            complete();
        },why->{if(current==job&&generation==token)retryCurrent(why);});
    }
    private void complete(){current=null;releaseAudio();scheduleDrain(200);}
    private void retryCurrent(String reason){
        Job job=current;if(job==null)return;current=null;releaseAudio();
        if(job.retries++==0&&!closed&&!quiet()&&SystemClock.elapsedRealtime()-job.created<MAX_AGE){queue.addFirst(job);job.report.accept(reason+AppLanguage.tr(prefs,": nuovo tentativo audio in 1,5 s."));scheduleDrain(1500);}
        else{job.report.accept(reason+AppLanguage.tr(prefs,": avviso audio non completato. ")+diagnostic());scheduleDrain(200);}
    }
    private void releaseTone(){if(tone!=null){tone.stopTone();tone.release();tone=null;}}
    private String raiseVolume(boolean forceMinimum){
        if(!forceMinimum&&!prefs.getBoolean("priority_audio",true))return "";
        if(audio.isVolumeFixed())return AppLanguage.tr(prefs,"Volume fisso: regola l’uscita audio. ");
        try{
            int stream=AudioManager.STREAM_MUSIC,current=audio.getStreamVolume(stream),max=audio.getStreamMaxVolume(stream);
            int percent=Math.max(20,Math.min(80,prefs.getInt("priority_level",70)));
            int target=Math.max(1,(int)Math.ceil(max*percent/100.0));boolean muted=audio.isStreamMute(stream);
            if(current>=target&&!muted)return AppLanguage.tr(prefs,"Volume già sufficiente. ");
            originalVolume=current;originalMuted=muted;
            try{
                // Only adjust the media stream; never change the ringer mode or DND.
                if(muted&&!quiet()){
                    audio.adjustStreamVolume(stream,AudioManager.ADJUST_UNMUTE,0);
                    // Read the remembered audible level before boosting it, when available.
                    if(!audio.isStreamMute(stream))originalVolume=audio.getStreamVolume(stream);
                }
                int audibleLevel=audio.getStreamVolume(stream);
                if(audibleLevel<target||audio.isStreamMute(stream))audio.setStreamVolume(stream,Math.max(audibleLevel,target),0);
            }finally{boostedVolume=audio.getStreamVolume(stream);mutedAfterAdjustment=audio.isStreamMute(stream);}
            if(mutedAfterAdjustment)return AppLanguage.tr(prefs,"Media ancora muto: limitazione Android. ");
            return originalMuted?AppLanguage.tr(prefs,"Media temporaneamente riattivato. "):boostedVolume>current?AppLanguage.tr(prefs,"Volume temporaneamente aumentato. "):AppLanguage.tr(prefs,"Aumento volume limitato da Android. ");
        }catch(RuntimeException e){return AppLanguage.tr(prefs,"Aumento volume non disponibile: ")+e.getClass().getSimpleName()+". ";}
    }
    private void restoreVolume(){
        if(originalVolume>=0&&boostedVolume>=0)try{
            int stream=AudioManager.STREAM_MUSIC;
            // Do not overwrite a volume or mute setting the user changed while the alert played.
            if(audio.getStreamVolume(stream)==boostedVolume&&audio.isStreamMute(stream)==mutedAfterAdjustment){
                audio.setStreamVolume(stream,originalVolume,0);
                if(originalMuted&&!audio.isStreamMute(stream))audio.adjustStreamVolume(stream,AudioManager.ADJUST_MUTE,0);
                else if(!originalMuted&&originalVolume>0&&audio.isStreamMute(stream)&&!quiet())audio.adjustStreamVolume(stream,AudioManager.ADJUST_UNMUTE,0);
            }
        }catch(RuntimeException ignored){}
        originalVolume=-1;boostedVolume=-1;originalMuted=false;mutedAfterAdjustment=false;
    }
    private void releaseAudio(){generation++;if(phone!=null){phone.close();phone=null;}releaseTone();if(tts!=null)tts.stop();if(speechFile!=null){speechFile.delete();speechFile=null;}restoreVolume();if(held){audio.abandonAudioFocusRequest(focus);held=false;}if(audioOwner==this)audioOwner=null;}
    void stopTest(){queue.clear();current=null;releaseAudio();}
    void close(){closed=true;decoder.shutdownNow();queue.clear();current=null;releaseAudio();if(tts!=null){tts.shutdown();tts=null;}h.removeCallbacksAndMessages(null);}
}
