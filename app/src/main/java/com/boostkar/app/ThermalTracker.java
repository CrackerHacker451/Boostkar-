package com.boostkar.app;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

public final class ThermalTracker {
    public static class Sample {
        public final long timestampMs;
        public final float temperature;
        public final int thermalStatus;

        public Sample(long timestampMs, float temperature, int thermalStatus) {
            this.timestampMs = timestampMs;
            this.temperature = temperature;
            this.thermalStatus = thermalStatus;
        }
    }

    private static final int MAX_SAMPLES = 30;
    private static final List<Sample> history = Collections.synchronizedList(new ArrayList<>());
    private static float peakTemperature = Float.NaN;

    public static synchronized void record(float temperature, int thermalStatus) {
        long now = System.currentTimeMillis();
        if (!Float.isNaN(temperature)) {
            if (Float.isNaN(peakTemperature) || temperature > peakTemperature) {
                peakTemperature = temperature;
            }
        }
        history.add(new Sample(now, temperature, thermalStatus));
        while (history.size() > MAX_SAMPLES) {
            history.remove(0);
        }
    }

    public static synchronized List<Sample> getHistory() {
        return new ArrayList<>(history);
    }

    public static synchronized float getPeakTemperature() {
        return peakTemperature;
    }

    public static synchronized String getThermalTrend() {
        if (history.size() < 2) return "Insufficient data";
        Sample latest = history.get(history.size() - 1);
        Sample prev = history.get(history.size() - 2);
        if (Float.isNaN(latest.temperature) || Float.isNaN(prev.temperature)) {
            return "Stable ➔";
        }
        float diff = latest.temperature - prev.temperature;
        if (diff > 0.4f) return "Rising ↗";
        if (diff < -0.4f) return "Cooling ↘";
        return "Stable ➔";
    }

    public static String formatSummary() {
        List<Sample> list = getHistory();
        if (list.isEmpty()) return "No thermal samples recorded yet.";
        Sample current = list.get(list.size() - 1);
        StringBuilder sb = new StringBuilder();
        sb.append("Current Temp: ").append(Float.isNaN(current.temperature) ? "N/A" : String.format(Locale.US, "%.1f °C", current.temperature)).append("\n");
        sb.append("Peak Temp: ").append(Float.isNaN(peakTemperature) ? "N/A" : String.format(Locale.US, "%.1f °C", peakTemperature)).append("\n");
        sb.append("Thermal Trend: ").append(getThermalTrend()).append("\n");
        sb.append("Total Samples: ").append(list.size());
        return sb.toString();
    }
}
