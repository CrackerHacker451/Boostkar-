package com.boostkar.app;

import android.app.job.*;
import android.content.*;

final class ScanScheduler {
    static final int DAILY=2701, MANUAL=2702;
    private static JobScheduler scheduler(Context c){return c.getSystemService(JobScheduler.class);}
    static boolean enabled(Context c){return scheduler(c).getPendingJob(DAILY)!=null;}
    static boolean enable(Context c){
        JobInfo info=new JobInfo.Builder(DAILY,new ComponentName(c,ScanJobService.class))
                .setPeriodic(24L*60*60*1000).setPersisted(true).setRequiresBatteryNotLow(true).build();
        return scheduler(c).schedule(info)==JobScheduler.RESULT_SUCCESS;
    }
    static void disable(Context c){scheduler(c).cancel(DAILY);}
    static boolean now(Context c){
        if(scheduler(c).getPendingJob(MANUAL)!=null)return true;
        return scheduler(c).schedule(new JobInfo.Builder(MANUAL,new ComponentName(c,ScanJobService.class))
                .setRequiresBatteryNotLow(true).setMinimumLatency(0).build())==JobScheduler.RESULT_SUCCESS;
    }
    static void cancelNow(Context c){scheduler(c).cancel(MANUAL);}
}
