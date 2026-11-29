package com.boostkar.app;

import android.content.Context;
import android.media.AudioAttributes;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.speech.tts.TextToSpeech;
import android.speech.tts.Voice;
import java.util.Locale;
import java.util.Set;

/** Opt-in, local voice coaching. No microphone or screen access. */
final class BattleVoice implements AutoCloseable {
    private final Handler main=new Handler(Looper.getMainLooper());
    private final boolean hindi;
    private TextToSpeech tts;
    private boolean ready, closed;
    private int lastWarning;
    private long lastWarningAt=-60000, lastManualAt=-5000;
    BattleVoice(Context c, boolean hindi) {
        this.hindi=hindi;
        tts=new TextToSpeech(c.getApplicationContext(), status->main.post(()->init(status)));
    }
    private void init(int status){
        if(closed||tts==null||status!=TextToSpeech.SUCCESS)return;
        String lang=hindi?"hi":"en";
        Set<Voice> voices=tts.getVoices();
        if(voices==null)return;
        for(Voice v:voices){
            if(lang.equals(v.getLocale().getLanguage())&&!v.isNetworkConnectionRequired()
                    &&(v.getFeatures()==null||!v.getFeatures().contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED))
                    &&tts.setVoice(v)==TextToSpeech.SUCCESS){
                tts.setAudioAttributes(new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build());
                ready=true;
                say("Battle assistant ready.","बैटल असिस्टेंट तैयार है।");
                return;
            }
        }
    }
    boolean ready(){return ready;}
    private void say(String en,String hi){
        if(ready&&!closed)tts.speak(hindi?hi:en,TextToSpeech.QUEUE_FLUSH,null,"battle-"+SystemClock.elapsedRealtime());
    }
    void observe(DeviceStats s){
        if(!ready)return;
        int warning=s.thermal>=3||(!Float.isNaN(s.temperature)&&s.temperature>=42)?3:
            s.lowMemory?2:s.battery>=0&&s.battery<=15?1:0;
        if(warning==0){lastWarning=0;return;}
        long now=SystemClock.elapsedRealtime();
        if(warning==lastWarning||now-lastWarningAt<60000)return;
        lastWarning=warning;lastWarningAt=now;
        if(warning==3)say("Phone is overheating. Take a cooling break.","फोन गर्म हो रहा है। थोड़ा ब्रेक लें।");
        else if(warning==2)say("Memory pressure detected. Close unused apps after the match.","मेमोरी कम है। मैच के बाद गैरज़रूरी ऐप बंद करें।");
        else say("Battery is low. Finish the session soon.","बैटरी कम है। जल्द ही सेशन खत्म करें।");
    }
    void cue(String situation){
        long now=SystemClock.elapsedRealtime();
        if(!ready||now-lastManualAt<5000)return;
        lastManualAt=now;
        switch(situation){
            case "health":say("Find cover and heal when safe.","कवर लें और सुरक्षित होने पर हील करें।");break;
            case "ammo":say("Check your ammunition. Reload when safe.","गोली की संख्या जांचें। सुरक्षित जगह पर रीलोड करें।");break;
            case "team":say("Stay near your squad and coordinate your next move.","अपनी टीम के साथ रहें और अगला कदम मिलकर तय करें।");break;
            case "zone":say("Check the map and the safe zone timer.","मैप और सेफ ज़ोन का टाइमर जांचें।");break;
            default:say("Check cover, health and ammunition before moving.","आगे बढ़ने से पहले कवर, हेल्थ और गोलियां जांचें।");
        }
    }
    void trainingTip(boolean missed){
        long now=SystemClock.elapsedRealtime();
        if(!ready||now-lastManualAt<5000)return;
        lastManualAt=now;
        if(missed)say("Focus on the next red target.","अगले लाल टारगेट पर ध्यान दें।");
        else say("Blue targets are teammates. Hold fire.","नीले टारगेट टीम के हैं। फायर न करें।");
    }
    @Override public void close(){
        closed=true;ready=false;main.removeCallbacksAndMessages(null);
        if(tts!=null){tts.stop();tts.shutdown();tts=null;}
    }
}
