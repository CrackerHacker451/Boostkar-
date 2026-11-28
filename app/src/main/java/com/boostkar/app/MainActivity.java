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
    private static final int BG=0xff0b101a,CARD=0xff172334,WHITE=0xffeef5ff,MUTED=0xffa9bbcd,GREEN=0xff62f5bd;
    private static final int PICK_FILE=42, PICK_FOLDER=43;
    private LinearLayout body; private ScrollView scroll;
    private String page="Home", scanResult="No file inspected yet.";
    private boolean busy=false;
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private final android.os.Handler handler=new android.os.Handler(android.os.Looper.getMainLooper());
    private final Runnable refresh=new Runnable(){public void run(){if(page.equals("Home"))render();handler.postDelayed(this,5000);}};
    @Override public void onCreate(Bundle state){super.onCreate(state);getWindow().setStatusBarColor(BG);getWindow().setNavigationBarColor(BG);selectPage(getIntent());render();}
    @Override protected void onNewIntent(Intent intent){super.onNewIntent(intent);setIntent(intent);selectPage(intent);render();}
    private void selectPage(Intent intent){String value=intent==null?null:intent.getStringExtra("page");if("Scan".equals(value)||"Gaming".equals(value))page=value;}
    @Override protected void onResume(){super.onResume();render();handler.removeCallbacks(refresh);handler.postDelayed(refresh,5000);}
    @Override protected void onPause(){handler.removeCallbacks(refresh);super.onPause();}
    @Override protected void onDestroy(){worker.shutdownNow();super.onDestroy();}
    private int dp(float n){return (int)(n*getResources().getDisplayMetrics().density+0.5f);}
    private GradientDrawable shape(int c,int r){GradientDrawable d=new GradientDrawable();d.setColor(c);d.setCornerRadius(dp(r));return d;}
    private TextView text(String s,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextColor(color);t.setTextSize(size);if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);t.setPadding(0,dp(3),0,dp(3));return t;}
    private void section(String title,String details){LinearLayout box=new LinearLayout(this);box.setOrientation(1);box.setPadding(dp(16),dp(13),dp(16),dp(13));box.setBackground(shape(CARD,16));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.bottomMargin=dp(10);body.addView(box,p);box.addView(text(title,19,WHITE,true));box.addView(text(details,14,MUTED,false));}
    private Button button(String label,Runnable action){Button b=new Button(this);b.setText(label);b.setAllCaps(false);b.setTextColor(BG);b.setTypeface(Typeface.DEFAULT,Typeface.BOLD);b.setBackground(shape(GREEN,12));b.setMinHeight(dp(48));b.setOnClickListener(v->action.run());return b;}
    private void action(String label,Runnable r){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,dp(49));p.bottomMargin=dp(10);body.addView(button(label,r),p);}
    private void settings(String name){open(new Intent(name));}
    private void open(Intent i){try{startActivity(i);}catch(ActivityNotFoundException|SecurityException e){Toast.makeText(this,"Unavailable on this device",Toast.LENGTH_SHORT).show();}}
    private DeviceStats stats(){return new DeviceStats(this,getWindowManager().getDefaultDisplay().getRefreshRate());}
    private void render(){if(isFinishing()||isDestroyed())return;int previous=scroll==null?0:scroll.getScrollY();LinearLayout root=new LinearLayout(this);root.setOrientation(1);root.setBackgroundColor(BG);root.setPadding(dp(16),dp(12),dp(16),dp(12));root.setOnApplyWindowInsetsListener((v,insets)->{v.setPadding(dp(16),dp(12)+insets.getSystemWindowInsetTop(),dp(16),dp(12)+insets.getSystemWindowInsetBottom());return insets.consumeSystemWindowInsets();});
        root.addView(text("⚡ BOOSTKAR",26,GREEN,true));root.addView(text("PERFORMANCE  /  PRIVACY  /  HEALTH",11,MUTED,true));
        LinearLayout nav=new LinearLayout(this);for(String item:new String[]{"Home","Gaming","Privacy","Scan"}){Button b=new Button(this);b.setAllCaps(false);b.setTextSize(12);b.setText(item);b.setTextColor(item.equals(page)?BG:WHITE);b.setBackground(shape(item.equals(page)?GREEN:CARD,10));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,dp(44),1);p.setMargins(dp(2),dp(8),dp(2),dp(8));nav.addView(b,p);b.setOnClickListener(v->{page=item;scroll=null;render();});}root.addView(nav);
        scroll=new ScrollView(this);body=new LinearLayout(this);body.setOrientation(1);scroll.addView(body);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));setContentView(root);
        switch(page){case "Gaming": gaming();break;case "Privacy": privacy();break;case "Scan": scanner();break;default:home();}
        if(previous>0)scroll.post(()->{if(scroll!=null)scroll.scrollTo(0,previous);});
    }
    private void home(){DeviceStats s=stats();section("Device overview",android.os.Build.MANUFACTURER+" "+android.os.Build.MODEL+" • Android "+android.os.Build.VERSION.RELEASE);section("Memory available",DeviceStats.gb(s.freeRam)+" / "+DeviceStats.gb(s.totalRam));section("Internal storage available",DeviceStats.gb(s.freeStorage)+" / "+DeviceStats.gb(s.totalStorage));section("Battery & thermal",(s.battery<0?"Unknown":s.battery+"%")+" • "+(Float.isNaN(s.temperature)?"Temperature unavailable":s.temperature+" °C")+"\nThermal status: "+s.thermalLabel());section("Display refresh rate",String.format(Locale.US,"%.1f Hz • not game FPS",s.refresh));section("Device recommendations",s.advice());section("Adaptive smart advisor",SmartAdvisor.explain(this,s));section("Background protection",ScanScheduler.enabled(this)?"Daily checks enabled (Android decides timing).":"Daily checks off. Enable in Scan.");action("Refresh diagnostics",this::render);action("Manage storage",()->settings(Settings.ACTION_INTERNAL_STORAGE_SETTINGS));}
    private List<ResolveInfo> launchable(){Intent i=new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);List<ResolveInfo> apps=getPackageManager().queryIntentActivities(i,0);apps.sort(new ResolveInfo.DisplayNameComparator(getPackageManager()));return apps;}
    private void gaming(){section("Game preparation",stats().advice());section("Adaptive gaming advisor",SmartAdvisor.explain(this,stats()));action("Select optimization profile",this::chooseProfile);section("Floating gaming panel",GamingOverlayService.active?"Session is running. Use floating controls or stop here.":"Start a movable panel with live RAM, thermal, battery and display readings. Android may hide overlays in some games. No FPS meter.");action("Start floating gaming panel",this::startGamingPanel);action("Stop floating session",()->{stopService(new Intent(this,GamingOverlayService.class));Toast.makeText(this,"Stop requested",Toast.LENGTH_SHORT).show();});long last=SmartAdvisor.prefs(this).getLong("last_session_seconds",-1);if(last>=0)section("Last session",last/60+" min "+last%60+" sec");section("Performance tools","Choose display settings, Battery Saver, or Do Not Disturb. Boostkar cannot directly change game FPS or CPU/GPU clocks. Profiles give recommendations, not forced tweaks.");action("Display settings",()->settings(Settings.ACTION_DISPLAY_SETTINGS));action("Battery Saver settings",()->settings(Settings.ACTION_BATTERY_SAVER_SETTINGS));action("Do Not Disturb settings",()->settings("android.settings.ZEN_MODE_SETTINGS"));section("Launch a game or app","Choose an installed launchable app. Not all apps are visible to Boostkar.");action("Select app",()->{List<ResolveInfo> apps=launchable();String[] labels=new String[apps.size()];for(int j=0;j<labels.length;j++)labels[j]=apps.get(j).loadLabel(getPackageManager()).toString();if(labels.length==0){Toast.makeText(this,"No visible apps",Toast.LENGTH_SHORT).show();return;}new android.app.AlertDialog.Builder(this).setTitle("Launch app").setItems(labels,(d,n)->{ActivityInfo a=apps.get(n).activityInfo;open(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setClassName(a.packageName,a.name));}).show();});}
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
