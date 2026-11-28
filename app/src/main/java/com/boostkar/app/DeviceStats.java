package com.boostkar.app;

import android.app.ActivityManager;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Environment;
import android.os.PowerManager;
import android.os.StatFs;
import java.util.Locale;

final class DeviceStats {
    final long freeRam, totalRam, freeStorage, totalStorage;
    final int battery, thermal;
    final float temperature, refresh;
    final boolean powerSaver, lowMemory;
    DeviceStats(Context c, float refresh) {
        ActivityManager.MemoryInfo m = new ActivityManager.MemoryInfo();
        c.getSystemService(ActivityManager.class).getMemoryInfo(m);
        freeRam=m.availMem; totalRam=m.totalMem; lowMemory=m.lowMemory;
        StatFs fs = new StatFs(Environment.getDataDirectory().getPath());
        freeStorage=fs.getAvailableBytes(); totalStorage=fs.getTotalBytes();
        Intent b=c.registerReceiver(null,new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        int level=b==null?-1:b.getIntExtra(BatteryManager.EXTRA_LEVEL,-1);
        int scale=b==null?-1:b.getIntExtra(BatteryManager.EXTRA_SCALE,-1);
        battery=level<0||scale<=0?-1:Math.round(100f*level/scale);
        temperature=b==null||!b.hasExtra(BatteryManager.EXTRA_TEMPERATURE)?Float.NaN:b.getIntExtra(BatteryManager.EXTRA_TEMPERATURE,0)/10f;
        PowerManager p=c.getSystemService(PowerManager.class);
        powerSaver=p.isPowerSaveMode(); thermal=Build.VERSION.SDK_INT>=29?p.getCurrentThermalStatus():-1;
        this.refresh=refresh;
    }
    static String gb(long n){return String.format(Locale.US,"%.1f GiB", n/1073741824.0);}
    String thermalLabel(){String[] s={"Normal","Light","Moderate","Severe","Critical","Emergency","Shutdown"};return thermal>=0&&thermal<s.length?s[thermal]:"Unavailable";}
    String advice(){StringBuilder b=new StringBuilder();
        if(lowMemory)b.append("• Memory pressure reported by Android. Close unused apps manually.\n");
        if(totalStorage>0&&freeStorage/(double)totalStorage<0.10)b.append("• Less than 10% storage free. Review large files in Settings.\n");
        if(thermal>=3)b.append("• Severe thermal stress or higher. Stop gaming and let the phone cool.\n");
        if(!Float.isNaN(temperature)&&temperature>=42)b.append("• Battery temperature is elevated. Avoid charging while gaming and allow cooling.\n");
        if(battery>=0&&battery<20)b.append("• Battery is low. Charge before a long session.\n");
        if(powerSaver)b.append("• Battery Saver is on; it may limit game performance. Review settings.\n");
        if(b.length()==0)b.append("No warning triggered by these limited checks. This is not a full hardware diagnosis.");
        return b.toString().trim();
    }
}
