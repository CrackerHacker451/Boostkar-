package com.boostkar.app;

import android.app.*;
import android.content.*;
import android.content.pm.ServiceInfo;
import android.graphics.PixelFormat;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import java.util.Locale;

/** Explicitly started, user-visible floating session; no touch automation or game instrumentation. */
public class GamingOverlayService extends Service {
    static volatile boolean active=false;
    static final String STOP="com.boostkar.app.STOP_SESSION";
    private WindowManager wm;
    private LinearLayout panel, details;
    private TextView stats, handle;
    private WindowManager.LayoutParams lp;
    private final Handler handler=new Handler(Looper.getMainLooper());
    private long started;
    private boolean expanded, overlay;
    private SessionTelemetry telemetry;
    private BattleVoice voice;
    private final Runnable tick=new Runnable(){public void run(){
        if(overlay&&!Settings.canDrawOverlays(GamingOverlayService.this)){stopSelf();return;}
        DeviceStats sample=new DeviceStats(GamingOverlayService.this,wm.getDefaultDisplay().getRefreshRate());
        if(telemetry!=null)telemetry.sample(sample);
        if(voice!=null)voice.observe(sample);
        if(expanded)refresh();
        handler.postDelayed(this,15000);
    }};
    @Override public IBinder onBind(Intent i){return null;}
    @Override public int onStartCommand(Intent intent,int flags,int startId){
        if(intent!=null&&STOP.equals(intent.getAction())){stopSelf();return START_NOT_STICKY;}
        if(active)return START_NOT_STICKY;
        overlay=intent==null||intent.getBooleanExtra("overlay",true);
        if(overlay&&!Settings.canDrawOverlays(this)){stopSelf();return START_NOT_STICKY;}
        try{
            NotificationManager nm=getSystemService(NotificationManager.class);
            nm.createNotificationChannel(new NotificationChannel("gaming","Gaming session",NotificationManager.IMPORTANCE_LOW));
            PendingIntent stop=PendingIntent.getService(this,1,new Intent(this,GamingOverlayService.class).setAction(STOP),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
            PendingIntent open=PendingIntent.getActivity(this,2,new Intent(this,MainActivity.class).putExtra("page","Gaming").addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
            Notification n=new Notification.Builder(this,"gaming").setSmallIcon(android.R.drawable.ic_dialog_info)
                    .setContentTitle("Boostkar gaming session").setContentText("Tap to open Boostkar, or stop the session.")
                    .setContentIntent(open).setOngoing(true).addAction(new Notification.Action.Builder(null,"Stop",stop).build()).build();
            if(Build.VERSION.SDK_INT>=34)startForeground(2704,n,ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
            else startForeground(2704,n);
            wm=getSystemService(WindowManager.class);
            started=SystemClock.elapsedRealtime();
            telemetry=new SessionTelemetry(intent==null?null:intent.getStringExtra("game"));
            String language=SmartAdvisor.prefs(this).getString("battle_voice","off");
            if(!"off".equals(language))voice=new BattleVoice(this,"hi".equals(language));
            if(overlay)createPanel();
            active=true;
            handler.post(tick);
        }catch(RuntimeException e){stopSelf();}
        return START_NOT_STICKY;
    }
    private int dp(float x){return (int)(x*getResources().getDisplayMetrics().density+.5f);}
    private GradientDrawable background(int color,int radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));return d;}
    private TextView label(String text,int size){
        TextView t=new TextView(this);t.setText(text);t.setTextColor(0xffeef5ff);t.setTextSize(size);t.setPadding(dp(10),dp(8),dp(10),dp(8));return t;
    }
    private void button(String name,Runnable action){
        Button b=new Button(this);b.setText(name);b.setAllCaps(false);b.setOnClickListener(v->action.run());details.addView(b,new LinearLayout.LayoutParams(-1,dp(48)));
    }
    private void createPanel(){
        panel=new LinearLayout(this);panel.setOrientation(LinearLayout.VERTICAL);panel.setBackground(background(0xff172334,16));
        handle=label("⚡",21);handle.setGravity(Gravity.CENTER);handle.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
        handle.setTextColor(0xff0b101a);handle.setBackground(background(0xff62f5bd,16));handle.setContentDescription("Boostkar floating panel. Tap to expand, drag to move.");
        panel.addView(handle,new LinearLayout.LayoutParams(dp(56),dp(56)));
        details=new LinearLayout(this);details.setOrientation(LinearLayout.VERTICAL);details.setPadding(dp(6),0,dp(6),dp(4));
        stats=label("",13);details.addView(stats);
        if(voice!=null){
            button("Coach: low health",()->cue("health"));
            button("Coach: low ammo",()->cue("ammo"));
            button("Coach: squad",()->cue("team"));
            button("Coach: safe zone",()->cue("zone"));
            button("Mute voice coach",()->{if(voice!=null){voice.close();voice=null;}});
        }
        button("Change advice profile",()->{
            String current=SmartAdvisor.profile(this);
            SmartAdvisor.setProfile(this,"Balanced".equals(current)?"Performance":"Performance".equals(current)?"Cool & stable":"Balanced");refresh();
        });
        button("Display settings",()->open(new Intent(Settings.ACTION_DISPLAY_SETTINGS)));
        button("Battery Saver settings",()->open(new Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS)));
        button("Do Not Disturb settings",()->open(new Intent("android.settings.ZEN_MODE_SETTINGS")));
        button("Stop session",this::stopSelf);
        ScrollView container=new ScrollView(this);container.addView(details);
        panel.addView(container,new LinearLayout.LayoutParams(dp(240),dp(290)));
        container.setVisibility(View.GONE);
        lp=new WindowManager.LayoutParams(-2,-2,WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,PixelFormat.TRANSLUCENT);
        lp.gravity=Gravity.TOP|Gravity.LEFT;lp.x=dp(12);lp.y=dp(120);
        handle.setOnClickListener(v->{
            expanded=!expanded;container.setVisibility(expanded?View.VISIBLE:View.GONE);
            handle.setText(expanded?"⚡  Boostkar  −":"⚡");
            handle.setLayoutParams(new LinearLayout.LayoutParams(dp(expanded?240:56),dp(56)));
            clamp();if(expanded)refresh();
        });
        handle.setOnTouchListener(new View.OnTouchListener(){
            float x,y;int sx,sy;boolean moved;
            public boolean onTouch(View v,MotionEvent e){
                switch(e.getActionMasked()){
                    case MotionEvent.ACTION_DOWN:x=e.getRawX();y=e.getRawY();sx=lp.x;sy=lp.y;moved=false;return true;
                    case MotionEvent.ACTION_MOVE:
                        if(Math.abs(e.getRawX()-x)>dp(5)||Math.abs(e.getRawY()-y)>dp(5))moved=true;
                        if(moved){lp.x=sx+(int)(e.getRawX()-x);lp.y=sy+(int)(e.getRawY()-y);clamp();}return true;
                    case MotionEvent.ACTION_UP:if(!moved)v.performClick();return true;
                    case MotionEvent.ACTION_CANCEL:return true;
                    default:return false;
                }
            }
        });
        wm.addView(panel,lp);
    }
    private void cue(String situation){
        if(voice==null||!voice.ready()){Toast.makeText(this,"Voice muted or local speech unavailable",Toast.LENGTH_SHORT).show();return;}
        voice.cue(situation);
    }
    private void clamp(){
        android.graphics.Point size=new android.graphics.Point();wm.getDefaultDisplay().getSize(size);
        lp.x=Math.max(0,Math.min(lp.x,Math.max(0,size.x-dp(expanded?240:56))));
        lp.y=Math.max(0,Math.min(lp.y,Math.max(0,size.y-dp(expanded?346:56))));
        try{wm.updateViewLayout(panel,lp);}catch(RuntimeException e){stopSelf();}
    }
    private void refresh(){
        try{
            DeviceStats s=new DeviceStats(this,wm.getDefaultDisplay().getRefreshRate());
            long seconds=(SystemClock.elapsedRealtime()-started)/1000;
            String temp=Float.isNaN(s.temperature)?"Unknown":String.format(Locale.US,"%.1f°C",s.temperature);
            String advice=SmartAdvisor.explain(this,s);
            int end=advice.indexOf('\n',advice.indexOf('\n')+1);
            if(end>=0)advice=advice.substring(0,end);
            stats.setText(String.format(Locale.US,"%02d:%02d session\nRAM available: %s\nBattery: %s • %s\nThermal: %s\nDisplay: %.0f Hz (not FPS)\n\n%s",seconds/60,seconds%60,DeviceStats.gb(s.freeRam),s.battery<0?"Unknown":s.battery+"%",temp,s.thermalLabel(),s.refresh,advice));
        }catch(RuntimeException e){stopSelf();}
    }
    private void open(Intent intent){
        try{startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));}catch(RuntimeException e){Toast.makeText(this,"Unavailable on this device",Toast.LENGTH_SHORT).show();}
    }
    @Override public void onConfigurationChanged(android.content.res.Configuration config){
        super.onConfigurationChanged(config);if(panel!=null&&wm!=null)clamp();
    }
    @Override public void onDestroy(){
        handler.removeCallbacksAndMessages(null);
        if(active&&started>0)SmartAdvisor.prefs(this).edit().putLong("last_session_seconds",(SystemClock.elapsedRealtime()-started)/1000).apply();
        if(telemetry!=null)telemetry.finish(this);
        if(voice!=null){voice.close();voice=null;}
        active=false;
        if(panel!=null&&wm!=null){try{wm.removeView(panel);}catch(RuntimeException ignored){}}
        stopForeground(STOP_FOREGROUND_REMOVE);super.onDestroy();
    }
}
