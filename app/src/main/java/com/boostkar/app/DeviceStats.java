package com.boostkar.app;

import android.app.ActivityManager;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.os.BatteryManager;
import android.os.Build;
import android.os.PowerManager;
import android.util.DisplayMetrics;

final class DeviceStats {
    final long freeRam, totalRam, freeStorage, totalStorage;
    final int battery, thermal;
    final float temperature, refresh;
    final boolean powerSaver, lowMemory;
    final StorageInsights storageInsights;
    final String networkType;
    final String cpuAbi;
    final String screenRes;

    DeviceStats(Context c, float refresh) {
        ActivityManager.MemoryInfo m = new ActivityManager.MemoryInfo();
        ActivityManager am = c.getSystemService(ActivityManager.class);
        if (am != null) am.getMemoryInfo(m);
        freeRam = m.availMem;
        totalRam = m.totalMem;
        lowMemory = m.lowMemory;

        storageInsights = new StorageInsights();
        freeStorage = storageInsights.freeBytes;
        totalStorage = storageInsights.totalBytes;

        Intent b = c.registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        int level = b == null ? -1 : b.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
        int scale = b == null ? -1 : b.getIntExtra(BatteryManager.EXTRA_SCALE, -1);
        battery = level < 0 || scale <= 0 ? -1 : Math.round(100f * level / scale);
        temperature = b == null || !b.hasExtra(BatteryManager.EXTRA_TEMPERATURE) ? Float.NaN : b.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) / 10f;

        PowerManager p = c.getSystemService(PowerManager.class);
        powerSaver = p != null && p.isPowerSaveMode();
        thermal = (p != null && Build.VERSION.SDK_INT >= 29) ? p.getCurrentThermalStatus() : -1;
        this.refresh = refresh;

        // Record to ThermalTracker history
        ThermalTracker.record(temperature, thermal);

        // Network Connectivity Type
        ConnectivityManager cm = c.getSystemService(ConnectivityManager.class);
        String netStr = "Offline / Unknown";
        if (cm != null) {
            Network activeNet = cm.getActiveNetwork();
            if (activeNet != null) {
                NetworkCapabilities caps = cm.getNetworkCapabilities(activeNet);
                if (caps != null) {
                    if (caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) netStr = "Wi-Fi";
                    else if (caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)) netStr = "Cellular Mobile";
                    else if (caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)) netStr = "Ethernet";
                }
            }
        }
        networkType = netStr;

        // CPU ABI
        cpuAbi = (Build.SUPPORTED_ABIS != null && Build.SUPPORTED_ABIS.length > 0) ? Build.SUPPORTED_ABIS[0] : Build.CPU_ABI;

        // Screen Resolution & Density
        DisplayMetrics dm = c.getResources().getDisplayMetrics();
        screenRes = dm.widthPixels + "x" + dm.heightPixels + " (" + dm.densityDpi + " dpi)";
    }

    static String gb(long n) {
        return StorageInsights.formatBytes(n);
    }

    String thermalLabel() {
        String[] s = {"Normal", "Light", "Moderate", "Severe", "Critical", "Emergency", "Shutdown"};
        return (thermal >= 0 && thermal < s.length) ? s[thermal] : "Unavailable";
    }

    String advice() {
        StringBuilder b = new StringBuilder();
        if (lowMemory) b.append("• Memory pressure reported by Android. Close unused apps manually.\n");
        if (storageInsights.freePercent < 15.0) b.append("• Less than 15% storage free. Review large files in Settings.\n");
        if (thermal >= 3) b.append("• Severe thermal stress or higher. Stop gaming and let the phone cool.\n");
        if (!Float.isNaN(temperature) && temperature >= 42) b.append("• Battery temperature is elevated. Avoid charging while gaming and allow cooling.\n");
        if (battery >= 0 && battery < 20) b.append("• Battery is low. Charge before a long session.\n");
        if (powerSaver) b.append("• Battery Saver is on; it may limit game performance. Review settings.\n");
        if (b.length() == 0) b.append("No warning triggered by these limited checks. System running smoothly.");
        return b.toString().trim();
    }
}
