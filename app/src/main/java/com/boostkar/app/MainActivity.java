package com.boostkar.app;

import android.app.Activity;
import android.content.*;
import android.content.pm.*;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import java.util.*;
import java.util.concurrent.*;

public class MainActivity extends Activity {
    private static final int BG=0xfff4f3ef,CARD=0xffffffff,WHITE=0xff20262b,MUTED=0xff52616a,GREEN=0xff164c44;
    private static final int PICK_FILE=42, PICK_FOLDER=43;
    private LinearLayout body; private ScrollView scroll;
    private String page="Home", scanResult="No file inspected yet.";
    private boolean busy=false;
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private final android.os.Handler handler=new android.os.Handler(android.os.Looper.getMainLooper());
    private final Runnable refresh=new Runnable(){public void run(){if(page.equals("Home")&&!GamingOverlayService.active)render();handler.postDelayed(this,30000);}};
    @Override public void onCreate(Bundle state){super.onCreate(state);getWindow().setStatusBarColor(BG);getWindow().setNavigationBarColor(BG);getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);selectPage(getIntent());render();}
    @Override protected void onNewIntent(Intent intent){super.onNewIntent(intent);setIntent(intent);selectPage(intent);render();}
    private void selectPage(Intent intent){String value=intent==null?null:intent.getStringExtra("page");if("Scan".equals(value)||"Gaming".equals(value))page=value;}
    @Override protected void onResume(){super.onResume();render();handler.removeCallbacks(refresh);handler.postDelayed(refresh,30000);}
    @Override protected void onPause(){handler.removeCallbacks(refresh);super.onPause();}
    @Override protected void onDestroy(){worker.shutdownNow();super.onDestroy();}
    private int dp(float n){return (int)(n*getResources().getDisplayMetrics().density+0.5f);}
    private GradientDrawable shape(int c,int r){GradientDrawable d=new GradientDrawable();d.setColor(c);d.setCornerRadius(dp(r));return d;}
    private TextView text(String s,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextColor(color);t.setTextSize(size);if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);t.setPadding(0,dp(3),0,dp(3));return t;}
    private void section(String title,String details){LinearLayout box=new LinearLayout(this);box.setOrientation(1);box.setPadding(dp(16),dp(13),dp(16),dp(13));box.setBackground(shape(CARD,6));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.bottomMargin=dp(10);body.addView(box,p);box.addView(text(title,19,WHITE,true));box.addView(text(details,14,MUTED,false));}
    private Button button(String label,Runnable action){Button b=new Button(this);b.setText(label);b.setAllCaps(false);b.setTextColor(Color.WHITE);b.setTypeface(Typeface.DEFAULT,Typeface.BOLD);b.setBackground(shape(GREEN,5));b.setMinHeight(dp(48));b.setOnClickListener(v->action.run());return b;}
    private void action(String label,Runnable r){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,dp(49));p.bottomMargin=dp(10);body.addView(button(label,r),p);}
    private void settings(String name){open(new Intent(name));}
    private void open(Intent i){try{startActivity(i);}catch(ActivityNotFoundException|SecurityException e){Toast.makeText(this,"Unavailable on this device",Toast.LENGTH_SHORT).show();}}
    private DeviceStats stats(){return new DeviceStats(this,getWindowManager().getDefaultDisplay().getRefreshRate());}
    private void render(){if(isFinishing()||isDestroyed())return;int previous=scroll==null?0:scroll.getScrollY();LinearLayout root=new LinearLayout(this);root.setOrientation(1);root.setBackgroundColor(BG);root.setPadding(dp(16),dp(12),dp(16),dp(12));root.setOnApplyWindowInsetsListener((v,insets)->{v.setPadding(dp(16),dp(12)+insets.getSystemWindowInsetTop(),dp(16),dp(12)+insets.getSystemWindowInsetBottom());return insets.consumeSystemWindowInsets();});
        root.addView(text("Boostkar",30,WHITE,true));root.addView(text("Device care & game sessions",14,MUTED,false));
        LinearLayout nav=new LinearLayout(this);for(String item:new String[]{"Home","Gaming","Privacy","Scan"}){Button b=new Button(this);b.setAllCaps(false);b.setTextSize(12);b.setText(item);b.setTextColor(item.equals(page)?Color.WHITE:WHITE);b.setBackground(shape(item.equals(page)?GREEN:CARD,4));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,dp(44),1);p.setMargins(dp(2),dp(8),dp(2),dp(8));nav.addView(b,p);b.setOnClickListener(v->{page=item;scroll=null;render();});}root.addView(nav);
        scroll=new ScrollView(this);body=new LinearLayout(this);body.setOrientation(1);scroll.addView(body);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));setContentView(root);
        switch(page){case "Gaming": gaming();break;case "Privacy": privacy();break;case "Scan": scanner();break;default:home();}
        if(previous>0)scroll.post(()->{if(scroll!=null)scroll.scrollTo(0,previous);});
    }
    private void home(){DeviceStats s=stats();section("Device overview",android.os.Build.MANUFACTURER+" "+android.os.Build.MODEL+" • Android "+android.os.Build.VERSION.RELEASE);section("Memory available",DeviceStats.gb(s.freeRam)+" / "+DeviceStats.gb(s.totalRam));section("Internal storage available",DeviceStats.gb(s.freeStorage)+" / "+DeviceStats.gb(s.totalStorage));section("Battery & thermal",(s.battery<0?"Unknown":s.battery+"%")+" • "+(Float.isNaN(s.temperature)?"Temperature unavailable":s.temperature+" °C")+"\nThermal status: "+s.thermalLabel());section("Display refresh rate",String.format(Locale.US,"%.1f Hz • not game FPS",s.refresh));section("Device recommendations",s.advice());section("Adaptive smart advisor",SmartAdvisor.explain(this,s));section("Background protection",ScanScheduler.enabled(this)?"Daily checks enabled (Android decides timing).":"Daily checks off. Enable in Scan.");action("Refresh diagnostics",this::render);action("Manage storage",()->settings(Settings.ACTION_INTERNAL_STORAGE_SETTINGS));}
    private List<ResolveInfo> launchable(){Intent i=new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);List<ResolveInfo> apps=getPackageManager().queryIntentActivities(i,0);apps.sort(new ResolveInfo.DisplayNameComparator(getPackageManager()));return apps;}
    private void gaming(){
        DeviceStats d=stats();
        section("Game sessions",GamingOverlayService.active?"A session is running. End it to save the report.":"Select a game to record battery, thermal pressure and available memory.");
        if(!GamingOverlayService.active){
            action("Choose game & start session",this::chooseGame);
        }else action("End session & save report",()->{stopService(new Intent(this,GamingOverlayService.class));handler.postDelayed(this::render,500);});
        String voiceMode=SmartAdvisor.prefs(this).getString("battle_voice","off");
        section("Battle voice assistant",("off".equals(voiceMode)?"Off":"hi".equals(voiceMode)?"Hindi":"English")+" • automatic device alerts and user-selected tactical tips. Requires an installed offline speech voice; no game screen analysis. Changes apply to the next session.");
        action("Set battle assistant voice",this::chooseBattleVoice);
        section("Adaptive training",LearningProfile.summary(this));
        action("Open training arena",()->open(new Intent(this,TrainingArenaActivity.class)));
        action("Reset learned profiles",()->new android.app.AlertDialog.Builder(this).setTitle("Reset learning?").setMessage("Erase adaptive training and per-game thermal learning. Existing session reports are retained.").setPositiveButton("Reset",(x,y)->{LearningProfile.reset(this);render();}).setNegativeButton("Cancel",null).show());
        section("Preparation",d.advice());
        section("Current device state","Thermal: "+d.thermalLabel()+"\nDisplay: "+String.format(Locale.US,"%.0f Hz (not FPS)",d.refresh)+"\nBattery Saver: "+(d.powerSaver?"On":"Off"));
        action("Select advice profile",this::chooseProfile);
        section("Smart recommendations",SmartAdvisor.explain(this,d));
        action("Display settings",()->settings(Settings.ACTION_DISPLAY_SETTINGS));
        action("Battery Saver settings",()->settings(Settings.ACTION_BATTERY_SAVER_SETTINGS));
        action("Do Not Disturb settings",()->settings("android.settings.ZEN_MODE_SETTINGS"));
        action("Compare game session reports",this::chooseReport);
        section("Measurement integrity","No fabricated FPS. For actual game frame timing use Android Platform Tools and SurfaceFlinger or Perfetto. Gaming sessions defer Boostkar's scheduled scans. Overlay-free mode avoids drawing over games.");
    }
    private void chooseBattleVoice(){
        String[] labels={"Off","English (offline)","Hindi (offline)"};
        String[] values={"off","en","hi"};
        new android.app.AlertDialog.Builder(this).setTitle("Battle assistant voice").setItems(labels,(dialog,i)->{
            SmartAdvisor.prefs(this).edit().putString("battle_voice",values[i]).apply();render();
        }).show();
    }
    private void chooseGame(){
        if(busy){Toast.makeText(this,"Finish the current file inspection first",Toast.LENGTH_SHORT).show();return;}
        List<ResolveInfo> apps=launchable();
        apps.removeIf(a->getPackageName().equals(a.activityInfo.packageName));
        String[] labels=new String[apps.size()];
        for(int i=0;i<labels.length;i++)labels[i]=apps.get(i).loadLabel(getPackageManager()).toString();
        if(labels.length==0){Toast.makeText(this,"No visible apps",Toast.LENGTH_SHORT).show();return;}
        new android.app.AlertDialog.Builder(this).setTitle("Select game").setItems(labels,(dialog,i)->{
            ActivityInfo a=apps.get(i).activityInfo;
            new android.app.AlertDialog.Builder(this).setTitle(labels[i]).setMessage("Overlay-free is recommended for lowest overhead. End the session from the notification or return to Boostkar.")
                .setPositiveButton("Start without overlay",(x,y)->launchSession(a,false))
                .setNeutralButton("Start with overlay",(x,y)->launchSession(a,true))
                .setNegativeButton("Cancel",null).show();
        }).show();
    }
    private void launchSession(ActivityInfo a,boolean overlay){
        if(GamingOverlayService.active)return;
        if(overlay&&!Settings.canDrawOverlays(this)){
            open(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:"+getPackageName())));
            Toast.makeText(this,"Grant access, then select your game again",Toast.LENGTH_LONG).show();return;
        }
        try{
            startForegroundService(new Intent(this,GamingOverlayService.class).putExtra("game",a.packageName).putExtra("overlay",overlay));
            startActivity(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setClassName(a.packageName,a.name));
        }catch(RuntimeException e){stopService(new Intent(this,GamingOverlayService.class));Toast.makeText(this,"Could not launch session",Toast.LENGTH_SHORT).show();}
    }
    private void chooseReport(){
        java.util.Map<String,?> values=SmartAdvisor.prefs(this).getAll();
        java.util.List<String> games=new ArrayList<>();
        for(String k:values.keySet())if(k.startsWith("session_report:"))games.add(k.substring("session_report:".length()));
        Collections.sort(games);
        if(games.isEmpty()){Toast.makeText(this,"No completed sessions",Toast.LENGTH_SHORT).show();return;}
        String[] labels=new String[games.size()];
        for(int i=0;i<labels.length;i++){String pkg=games.get(i);try{labels[i]=getPackageManager().getApplicationLabel(getPackageManager().getApplicationInfo(pkg,0)).toString();}catch(Exception e){labels[i]=pkg.isEmpty()?"Unassigned":pkg;}}
        new android.app.AlertDialog.Builder(this).setTitle("Compare sessions").setItems(labels,(dialog,i)->new android.app.AlertDialog.Builder(this).setTitle(labels[i]).setMessage(SessionTelemetry.report(this,games.get(i))).setPositiveButton("Close",null).show()).show();
    }
    private void privacy(){section("Permission review","Review visible apps and their reported granted runtime permissions. Change access in Android Settings.");action("Android privacy settings",()->settings(Settings.ACTION_PRIVACY_SETTINGS));Set<String> seen=new HashSet<>();for(ResolveInfo r:launchable()){String pkg=r.activityInfo.packageName;if(!seen.add(pkg))continue;try{PackageInfo p=getPackageManager().getPackageInfo(pkg,PackageManager.GET_PERMISSIONS);List<String> granted=new ArrayList<>();if(p.requestedPermissions!=null&&p.requestedPermissionsFlags!=null)for(int j=0;j<Math.min(p.requestedPermissions.length,p.requestedPermissionsFlags.length);j++){String perm=p.requestedPermissions[j];if((p.requestedPermissionsFlags[j]&PackageInfo.REQUESTED_PERMISSION_GRANTED)==0)continue;try{PermissionInfo pi=getPackageManager().getPermissionInfo(perm,0);if((pi.protectionLevel&PermissionInfo.PROTECTION_MASK_BASE)==PermissionInfo.PROTECTION_DANGEROUS)granted.add(perm.substring(perm.lastIndexOf('.')+1));}catch(PackageManager.NameNotFoundException ignored){}}section(r.loadLabel(getPackageManager()).toString(),granted.isEmpty()?"No reported granted dangerous permission among visible data.":String.join(", ",granted));action("Review app settings",()->open(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+pkg))));}catch(PackageManager.NameNotFoundException|SecurityException ignored){}}}
    private void scanner(){backgroundScanControls();section("Local file inspection","Select one file. Checks executable extensions, ELF header, EICAR test signature and SHA-256. No antivirus database, no background scan, no upload. Max 100 MiB.");if(!busy)action("Choose a file",()->openForFile());section(busy?"Inspecting file…":"Inspection result",scanResult);}
    private void chooseProfile(){
        String[] names={"Balanced","Performance","Cool & stable"};
        new android.app.AlertDialog.Builder(this).setTitle("Advice profile").setItems(names,(d,i)->{SmartAdvisor.setProfile(this,names[i]);render();}).show();
    }
    private void askNotifications(){
        if(android.os.Build.VERSION.SDK_INT>=33&&checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED)
            requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS},61);
    }
    private void startGamingPanel(){
        if(!Settings.canDrawOverlays(this)){
            new android.app.AlertDialog.Builder(this).setTitle("Allow floating panel?")
                    .setMessage("Display over other apps is optional. Boostkar shows its own controls, does not read other app screens, and does not automate touches. After granting access, return and tap Start again.")
                    .setPositiveButton("Open settings",(d,n)->open(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:"+getPackageName()))))
                    .setNegativeButton("Cancel",null).show();return;
        }
        try{startForegroundService(new Intent(this,GamingOverlayService.class));Toast.makeText(this,"Gaming panel requested",Toast.LENGTH_SHORT).show();}
        catch(RuntimeException e){Toast.makeText(this,"Could not start panel",Toast.LENGTH_SHORT).show();}
    }
    private void backgroundScanControls(){
        android.content.SharedPreferences q=SmartAdvisor.prefs(this);
        section("Automatic diagnostics",ScanScheduler.enabled(this)?"Daily scan enabled. Runs when Android allows, with battery-not-low constraint.":"Daily scan disabled. Enable to schedule background checks.");
        action(ScanScheduler.enabled(this)?"Disable daily scans":"Enable daily scans",()->{
            if(ScanScheduler.enabled(this))ScanScheduler.disable(this);
            else if(ScanScheduler.enable(this))askNotifications();
            else Toast.makeText(this,"Could not schedule daily scans",Toast.LENGTH_SHORT).show();
            render();
        });
        action("Allow scan notifications",this::askNotifications);
        action("Request background scan now",()->Toast.makeText(this,ScanScheduler.now(this)?"Scan queued; Android controls start time.":"Unable to queue scan",Toast.LENGTH_SHORT).show());
        action("Cancel queued or running manual scan",()->{ScanScheduler.cancelNow(this);render();});
        section("Automatic file scope",q.getString("scan_folder","").isEmpty()?"No folder selected. Only device and permission checks run.":"One user-selected folder is authorized. Direct files only; bounded read-only checks.");
        action("Choose scan folder",()->{
            try{startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION),PICK_FOLDER);}
            catch(RuntimeException e){Toast.makeText(this,"Folder picker unavailable",Toast.LENGTH_SHORT).show();}
        });
        action("Remove folder access",()->{
            String old=q.getString("scan_folder","");
            if(!old.isEmpty()){try{getContentResolver().releasePersistableUriPermission(Uri.parse(old),Intent.FLAG_GRANT_READ_URI_PERMISSION);}catch(RuntimeException ignored){}}
            q.edit().remove("scan_folder").apply();render();
        });
        long last=q.getLong("last_scan",0);
        section("Latest background report",last==0?"No completed scan yet.":java.text.DateFormat.getDateTimeInstance().format(new java.util.Date(last))+"\n\n"+q.getString("last_report",""));
        action("Refresh scan report",this::render);
    }
    private void saveFolder(Intent data){
        Uri uri=data.getData();
        try{
            if((data.getFlags()&Intent.FLAG_GRANT_READ_URI_PERMISSION)==0)throw new SecurityException("No read grant");
            getContentResolver().takePersistableUriPermission(uri,Intent.FLAG_GRANT_READ_URI_PERMISSION);
            android.content.SharedPreferences q=SmartAdvisor.prefs(this);
            String old=q.getString("scan_folder","");
            q.edit().putString("scan_folder",uri.toString()).apply();
            if(!old.isEmpty()&&!old.equals(uri.toString()))try{getContentResolver().releasePersistableUriPermission(Uri.parse(old),Intent.FLAG_GRANT_READ_URI_PERMISSION);}catch(RuntimeException ignored){}
            render();
        }catch(RuntimeException e){Toast.makeText(this,"Persistent folder permission unavailable",Toast.LENGTH_SHORT).show();}
    }
    private void openForFile(){try{startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"),PICK_FILE);}catch(ActivityNotFoundException e){Toast.makeText(this,"No document picker",Toast.LENGTH_SHORT).show();}}
    @Override protected void onActivityResult(int request,int result,Intent data){super.onActivityResult(request,result,data);if(request==PICK_FOLDER){if(result==RESULT_OK&&data!=null&&data.getData()!=null)saveFolder(data);return;}if(request!=PICK_FILE||result!=RESULT_OK||data==null||data.getData()==null||busy)return;Uri uri=data.getData();busy=true;scanResult="Reading selected file…";render();worker.execute(()->{String s;try{s=FileInspector.inspect(this,uri);}catch(Exception e){s="Inspection failed or was cancelled. No safety verdict.";}final String done=s;runOnUiThread(()->{if(isDestroyed())return;busy=false;scanResult=done;if(page.equals("Scan"))render();});});}
}
