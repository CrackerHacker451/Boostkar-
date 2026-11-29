package com.boostkar.app;

import android.app.Activity;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.Gravity;
import android.widget.*;
import java.util.Random;
import java.util.Locale;

/** Synthetic game owned by Boostkar. Auto demo never dispatches external touches. */
public class TrainingArenaActivity extends Activity {
    private final Handler handler=new Handler(Looper.getMainLooper());
    private final Random random=new Random();
    private TextView status, target, score;
    private Button fire, start, demo;
    private BattleVoice voice;
    private int turns,hits,misses,friendly,window;
    private long shown,sumMs;
    private boolean running,automatic,enemy,visible;
    @Override public void onCreate(Bundle state){
        super.onCreate(state);
        LinearLayout root=new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);root.setPadding(24,24,24,24);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        root.setFitsSystemWindows(true);
        status=new TextView(this);status.setTextSize(18);root.addView(status);
        target=new TextView(this);target.setTextSize(30);target.setGravity(Gravity.CENTER);
        root.addView(target,new LinearLayout.LayoutParams(-1,0,1));
        score=new TextView(this);score.setTextSize(15);root.addView(score);
        fire=new Button(this);fire.setText("Fire");fire.setEnabled(false);root.addView(fire);
        fire.setOnClickListener(v->shoot());
        start=new Button(this);start.setText("Manual adaptive training");root.addView(start);start.setOnClickListener(v->begin(false));
        demo=new Button(this);demo.setText("Auto-fire demo (arena only)");root.addView(demo);demo.setOnClickListener(v->begin(true));
        setContentView(root);status.setText("Training arena • 20 targets");target.setText("Red = enemy\nBlue = teammate");score.setText(LearningProfile.summary(this));
        String lang=SmartAdvisor.prefs(this).getString("battle_voice","off");
        if(!"off".equals(lang))voice=new BattleVoice(this,"hi".equals(lang));
    }
    private void begin(boolean auto){
        handler.removeCallbacksAndMessages(null);running=true;automatic=auto;turns=hits=misses=friendly=0;sumMs=0;window=LearningProfile.window(this);
        start.setEnabled(false);demo.setEnabled(false);
        status.setText(auto?"Synthetic auto-fire demo":"Manual training");
        next();
    }
    private void next(){
        if(!running)return;
        if(turns>=20){finishRound();return;}
        turns++;enemy=random.nextInt(4)!=0;visible=true;shown=SystemClock.elapsedRealtime();
        target.setText(enemy?"ENEMY":"TEAMMATE");target.setTextColor(enemy?0xffb52025:0xff2254a3);
        fire.setEnabled(!automatic);update();
        handler.postDelayed(()->resolve(false),window);
        if(automatic&&enemy)handler.postDelayed(this::shoot,Math.min(220,window/2));
    }
    private void shoot(){if(running&&visible)resolve(true);}
    private void resolve(boolean pressed){
        if(!running||!visible)return;
        visible=false;handler.removeCallbacksAndMessages(null);fire.setEnabled(false);
        if(pressed&&enemy){hits++;sumMs+=SystemClock.elapsedRealtime()-shown;target.setText("Hit");}
        else if(pressed){friendly++;target.setText("Friendly fire — avoid blue targets");if(!automatic&&voice!=null)voice.trainingTip(false);}
        else if(enemy){misses++;target.setText("Missed");if(!automatic&&voice!=null)voice.trainingTip(true);}
        else target.setText("Correct hold");
        update();handler.postDelayed(this::next,500);
    }
    private void update(){score.setText(String.format(Locale.US,"Target %d/20   Hits %d   Misses %d   Friendly fire %d",turns,hits,misses,friendly));}
    private void finishRound(){
        running=false;visible=false;start.setEnabled(true);demo.setEnabled(true);fire.setEnabled(false);
        if(!automatic)LearningProfile.train(this,hits,misses,friendly,sumMs);
        target.setText(automatic?"Demo finished — no learning data saved":"Round complete — profile updated");
        score.setText(String.format(Locale.US,"Hits %d / misses %d / friendly fire %d\nMean reaction: %s\n\n%s",hits,misses,friendly,hits==0?"Not measured":String.format(Locale.US,"%.0f ms",sumMs/(double)hits),LearningProfile.summary(this)));
    }
    @Override protected void onPause(){super.onPause();if(running){running=false;visible=false;handler.removeCallbacksAndMessages(null);start.setEnabled(true);demo.setEnabled(true);fire.setEnabled(false);target.setText("Round cancelled — not saved");}if(voice!=null){voice.close();voice=null;}}
    @Override protected void onResume(){super.onResume();if(voice==null){String lang=SmartAdvisor.prefs(this).getString("battle_voice","off");if(!"off".equals(lang))voice=new BattleVoice(this,"hi".equals(lang));}}
    @Override protected void onDestroy(){handler.removeCallbacksAndMessages(null);if(voice!=null)voice.close();super.onDestroy();}
}
