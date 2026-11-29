package com.boostkar.app;

import android.content.Context;
import android.os.SystemClock;
import java.util.Locale;

/** Samples observable system signals, not game frames or CPU/GPU clocks. */
final class SessionTelemetry {
    private final long start = SystemClock.elapsedRealtime();
    private final String game;
    private int samples, thermalSamples, stressed, peakThermal=-1, startBattery=-1, endBattery=-1;
    private float startTemp=Float.NaN, peakTemp=Float.NaN, endTemp=Float.NaN;
    private long minRam=Long.MAX_VALUE;
    SessionTelemetry(String game) { this.game=game==null?"":game; }
    void sample(DeviceStats s) {
        if(samples++==0) { startBattery=s.battery; startTemp=s.temperature; }
        endBattery=s.battery; endTemp=s.temperature;
        if(!Float.isNaN(s.temperature)) peakTemp=Float.isNaN(peakTemp)?s.temperature:Math.max(peakTemp,s.temperature);
        if(s.thermal>=0) { thermalSamples++; if(s.thermal>=2)stressed++; peakThermal=Math.max(peakThermal,s.thermal); }
        minRam=Math.min(minRam,s.freeRam);
    }
    private static String temp(float value){return Float.isNaN(value)?"Unavailable":String.format(Locale.US,"%.1f °C",value);}
    private static String battery(int value){return value<0?"Unavailable":value+"%";}
    private String key(){return "session_report:"+game;}
    void finish(Context c) {
        if(samples==0)return;
        long seconds=(SystemClock.elapsedRealtime()-start)/1000;
        String report=String.format(Locale.US,"%d min %d sec • %d samples\nBattery: %s → %s\nBattery temperature: %s → %s; peak %s\nThermal stress (moderate or above): %d/%d valid samples\nPeak Android thermal level: %s\nMinimum available RAM: %s\nGame FPS: not measured.",
            seconds/60,seconds%60,samples,battery(startBattery),battery(endBattery),temp(startTemp),temp(endTemp),temp(peakTemp),stressed,thermalSamples,peakThermal<0?"Unavailable":String.valueOf(peakThermal),DeviceStats.gb(minRam));
        LearningProfile.learnGame(c,game,thermalSamples,stressed);
        android.content.SharedPreferences p=SmartAdvisor.prefs(c);
        p.edit().putString("previous_"+key(),p.getString(key(),"No earlier session")).putString(key(),report).putString("last_game",game).apply();
    }
    static String report(Context c, String game){
        android.content.SharedPreferences p=SmartAdvisor.prefs(c);
        return LearningProfile.gameAdvice(c,game)+"\n\nLatest\n"+p.getString("session_report:"+game,"No completed session")+"\n\nPrevious\n"+p.getString("previous_session_report:"+game,"No earlier session");
    }
}
