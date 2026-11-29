package com.boostkar.app;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.Locale;

/** Small, bounded online learner. No external model, screenshots or uploads. */
final class LearningProfile {
    static double ema(double previous,double current,int count) {
        return count==0?current:previous*0.75+current*0.25;
    }
    static int nextWindow(int current,int hits,int misses,int friendly,double meanMs) {
        int total=hits+misses+friendly;
        if(total<5)return current;
        double accuracy=hits/(double)total;
        if(accuracy>=.85&&friendly==0&&meanMs<current*.65)return Math.max(450,current-100);
        if(accuracy<.60||friendly>1)return Math.min(2200,current+150);
        return current;
    }
    private static SharedPreferences prefs(Context c){return c.getSharedPreferences("boostkar_learning",Context.MODE_PRIVATE);}
    static int window(Context c){return prefs(c).getInt("window",1300);}
    static void train(Context c,int hits,int misses,int friendly,long sumMs){
        if(hits+misses+friendly<5)return;
        SharedPreferences p=prefs(c);
        int n=p.getInt("rounds",0), measured=p.getInt("measured_rounds",0);
        double accuracy=hits/(double)(hits+misses+friendly);
        double mean=hits==0?Double.NaN:sumMs/(double)hits;
        SharedPreferences.Editor e=p.edit().putInt("rounds",n+1)
            .putFloat("accuracy",(float)ema(p.getFloat("accuracy",0),accuracy,n))
            .putInt("window",nextWindow(window(c),hits,misses,friendly,mean));
        if(hits>0)e.putFloat("reaction",(float)ema(p.getFloat("reaction",0),mean,measured)).putInt("measured_rounds",measured+1);
        e.apply();
    }
    static String summary(Context c){
        SharedPreferences p=prefs(c);int n=p.getInt("rounds",0);
        if(n==0)return "Complete a manual training round to start learning. Auto-demo results never train your profile.";
        String reaction=p.getInt("measured_rounds",0)==0?"Not measured":String.format(Locale.US,"%.0f ms",p.getFloat("reaction",0));
        return String.format(Locale.US,"Learned from %d manual rounds\nRecent weighted accuracy: %.0f%%\nRecent weighted reaction: %s\nNext target window: %d ms",n,p.getFloat("accuracy",0)*100,reaction,window(c));
    }
    static void learnGame(Context c,String game,int valid,int stressed){
        if(game.isEmpty()||valid<4)return;
        SharedPreferences p=prefs(c);String k="game:"+game+":";
        int n=p.getInt(k+"count",0);
        p.edit().putInt(k+"count",n+1).putFloat(k+"stress",(float)ema(p.getFloat(k+"stress",0),stressed/(double)valid,n)).apply();
    }
    static String gameAdvice(Context c,String game){
        SharedPreferences p=prefs(c);String k="game:"+game+":";
        int n=p.getInt(k+"count",0);float stress=p.getFloat(k+"stress",0);
        if(n<2)return "Learning thermal pattern: at least two sessions with valid thermal data are needed.";
        return String.format(Locale.US,"Learned from %d eligible sessions; weighted thermal stress %.0f%% of samples. %s",n,stress*100,
            stress>=.25?"Try a lower in-game frame cap or graphics preset and compare similar sessions.":"No persistent thermal stress signal; compare settings in controlled tests.");
    }
    static void reset(Context c){prefs(c).edit().clear().apply();}
}
