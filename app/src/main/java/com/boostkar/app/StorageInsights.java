package com.boostkar.app;

import android.os.Environment;
import android.os.StatFs;
import java.util.Locale;

public final class StorageInsights {
    public final long totalBytes;
    public final long freeBytes;
    public final long usedBytes;
    public final double freePercent;
    public final double usedPercent;

    public StorageInsights() {
        StatFs fs = new StatFs(Environment.getDataDirectory().getPath());
        this.freeBytes = fs.getAvailableBytes();
        this.totalBytes = fs.getTotalBytes();
        this.usedBytes = Math.max(0, totalBytes - freeBytes);
        this.freePercent = totalBytes > 0 ? (freeBytes * 100.0 / totalBytes) : 0;
        this.usedPercent = totalBytes > 0 ? (usedBytes * 100.0 / totalBytes) : 0;
    }

    public String getHealthStatus() {
        if (freePercent < 5.0) return "CRITICAL: Under 5% free space remaining!";
        if (freePercent < 15.0) return "WARNING: Low storage space available.";
        return "OPTIMAL: Storage capacity is sufficient.";
    }

    public String getProgressBarString() {
        int filled = (int) Math.round(usedPercent / 5.0); // 20 segments
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < 20; i++) {
            if (i < filled) sb.append("■");
            else sb.append("□");
        }
        sb.append("] ").append(String.format(Locale.US, "%.1f%% used", usedPercent));
        return sb.toString();
    }

    public String getAdvice() {
        if (freePercent < 15.0) {
            return "• Storage space is low. Clear app cache or delete large downloaded files to ensure games and system run smoothly.";
        }
        return "• Storage level is healthy. Periodic cleanup keeps internal storage fast.";
    }

    public static String formatBytes(long bytes) {
        return String.format(Locale.US, "%.1f GiB", bytes / (1024.0 * 1024.0 * 1024.0));
    }
}
