package com.boostkar.app;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.Locale;

/** Offline statistical learner plus transparent rules; no cloud or trained neural network. */
final class SmartAdvisor {
    static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("boostkar_local", Context.MODE_PRIVATE);
    }

    static String profile(Context c) {
        return prefs(c).getString("profile", "Balanced");
    }

    static void setProfile(Context c, String mode) {
        if ("Balanced".equals(mode) || "Performance".equals(mode) || "Cool & stable".equals(mode))
            prefs(c).edit().putString("profile", mode).apply();
    }

    // Online exponentially weighted baseline. Clamp invalid sensor readings.
    static double updatedMean(double old, double sample, int count) {
        return count == 0 ? sample : 0.85 * old + 0.15 * sample;
    }

    static boolean unusualHeat(double sample, double baseline, int count) {
        return count >= 5 && sample >= 35 && sample - baseline >= 5;
    }

    private static boolean valid(float t) {
        return !Float.isNaN(t) && t >= 0 && t <= 80;
    }

    static String explain(Context c, DeviceStats s) {
        SharedPreferences q = prefs(c);
        int n = q.getInt("temp_samples", 0);
        double mean = q.getFloat("temp_mean", 0);
        String mode = profile(c);
        StringBuilder b = new StringBuilder("Profile: " + mode + "\n");
        if (s.thermal >= 3 || (valid(s.temperature) && s.temperature >= 42)) {
            b.append("Cooling priority: stop intensive gaming, avoid charging and allow the device to cool.\n");
        } else if (unusualHeat(s.temperature, mean, n)) {
            b.append("Battery is warmer than your learned background baseline. Consider a lower graphics preset.\n");
        } else if ("Cool & stable".equals(mode)) {
            b.append("Choose a sustainable frame-rate cap and lower shadows/effects in the game.\n");
        } else if ("Performance".equals(mode)) {
            b.append("Choose the highest stable in-game frame rate supported by your phone; lower graphics if frames drop. Review Battery Saver and display refresh settings.\n");
        } else {
            b.append("Prefer a stable frame-rate cap and moderate graphics. Increase settings only if the game remains smooth.\n");
        }
        if (s.lowMemory) b.append("Memory pressure: close unused apps manually.\n");
        if (s.powerSaver) b.append("Battery Saver is active; review it before gaming.\n");
        if (s.totalStorage > 0 && (double)s.freeStorage/s.totalStorage < .1)
            b.append("Storage is nearly full; review large files in system settings.\n");
        if (s.battery >= 0 && s.battery < 20) b.append("Low battery: consider a shorter session.\n");
        if (n > 0) b.append(String.format(Locale.US, "Learned temperature baseline: %.1f°C (%d samples).\n", mean, n));
        if (n < 5) b.append("Learning phase: unusual-heat comparison activates after five background samples.\n");
        return b.append("Recommendations only; no measured FPS or forced system changes.").toString();
    }

    static synchronized void learn(Context c, DeviceStats s) {
        if (!valid(s.temperature) || s.thermal >= 3 || s.temperature >= 42) return;
        SharedPreferences q = prefs(c);
        long now = System.currentTimeMillis();
        if (now - q.getLong("last_learning", 0) < 60 * 60 * 1000L) return;
        int n = q.getInt("temp_samples", 0);
        double mean = updatedMean(q.getFloat("temp_mean", 0), s.temperature, n);
        q.edit().putFloat("temp_mean", (float)mean).putInt("temp_samples", Math.min(n + 1, 10000))
                .putLong("last_learning", now).apply();
    }
}
