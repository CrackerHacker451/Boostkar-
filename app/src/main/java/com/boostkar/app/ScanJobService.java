package com.boostkar.app;

import android.app.*;
import android.app.job.*;
import android.content.*;
import android.os.*;
import java.util.*;
import java.util.concurrent.*;

public class ScanJobService extends JobService {
    private final ExecutorService executor=Executors.newSingleThreadExecutor();
    private final Map<Integer,Future<?>> tasks=new HashMap<>();
    private final Map<Integer,JobParameters> current=new HashMap<>();
    private final Handler main=new Handler(Looper.getMainLooper());

    @Override public boolean onStartJob(JobParameters params){
        int id=params.getJobId();
        current.put(id,params);
        tasks.put(id,executor.submit(()->{
            ScanEngine.Report report=null; boolean retry=false;
            try{report=ScanEngine.run(this);}
            catch(InterruptedException e){retry=true;}
            catch(Exception e){report=new ScanEngine.Report("Scan could not complete. No safety verdict.",false);}
            final ScanEngine.Report result=report; final boolean again=retry;
            main.post(()->{
                if(current.get(id)!=params)return;
                current.remove(id);tasks.remove(id);
                if(result!=null){
                    SmartAdvisor.prefs(this).edit().putString("last_report",result.text)
                            .putLong("last_scan",System.currentTimeMillis()).apply();
                    if(result.alert)notifyReview();
                }
                jobFinished(params,again);
            });
        }));
        return true;
    }
    @Override public boolean onStopJob(JobParameters params){
        if(current.get(params.getJobId())==params){
            current.remove(params.getJobId());
            Future<?> future=tasks.remove(params.getJobId());
            if(future!=null)future.cancel(true);
        }
        return true;
    }
    private void notifyReview(){
        NotificationManager nm=getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel("scan_alerts","Scan review",NotificationManager.IMPORTANCE_DEFAULT));
        if(Build.VERSION.SDK_INT>=33 && checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)!=android.content.pm.PackageManager.PERMISSION_GRANTED)return;
        Intent open=new Intent(this,MainActivity.class).putExtra("page","Scan").addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent pi=PendingIntent.getActivity(this,2703,open,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
        nm.notify(2703,new Notification.Builder(this,"scan_alerts").setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle("Boostkar: review recommended").setContentText("Open the app to read the latest diagnostics.")
                .setContentIntent(pi).setAutoCancel(true).build());
    }
    @Override public void onDestroy(){
        current.clear();tasks.clear();executor.shutdownNow();main.removeCallbacksAndMessages(null);super.onDestroy();
    }
}
