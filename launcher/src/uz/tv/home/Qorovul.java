package uz.tv.home;

import android.accessibilityservice.AccessibilityService;
import android.app.usage.UsageEvents;
import android.app.usage.UsageStatsManager;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.accessibility.AccessibilityEvent;
import android.widget.Toast;
import java.util.Arrays;
import java.util.Calendar;

/**
 * Daily YouTube limit for the kids. res/xml/qorovul.xml limits events to YouTube window changes;
 * today's screen time comes from the system usage log (appop GET_USAGE_STATS, set by deploy.sh).
 * Lives in its own package com.android.qorovul, process com.hisilicon.explorer (see qorovul/AndroidManifest.xml). At the limit it presses HOME, which closes YouTube. youtube.com in Chrome is blocked separately (deploy.sh).
 */
public class Qorovul extends AccessibilityService {
    static final String YT = "com.google.android.youtube.tv";
    static final long LIMIT = 30 * 60_000L; // kuniga 30 daqiqa; o'zgartirish: shu son, keyin build.sh + deploy.sh
    static final int START = 20261209; // limit works from this day (yyyymmdd); before it, YouTube is not limited

    final Handler h = new Handler(Looper.getMainLooper());
    final Runnable later = () -> check(false);

    @Override protected void onServiceConnected() { check(false); }
    @Override public void onAccessibilityEvent(AccessibilityEvent e) { check(true); }
    @Override public void onInterrupt() {}

    void check(boolean ytShown) {
        h.removeCallbacks(later);
        Calendar c = Calendar.getInstance();
        // ponytail: a session already open at START's midnight is first checked at its next YouTube window change
        if (c.get(Calendar.YEAR) * 10000 + (c.get(Calendar.MONTH) + 1) * 100 + c.get(Calendar.DAY_OF_MONTH) < START) return;
        long now = c.getTimeInMillis();
        c.set(Calendar.HOUR_OF_DAY, 0);
        c.set(Calendar.MINUTE, 0);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        long midnight = c.getTimeInMillis();

        // From 12 h before midnight, so a session that started yesterday still counts from 00:00.
        UsageEvents ev = ((UsageStatsManager) getSystemService(USAGE_STATS_SERVICE)).queryEvents(midnight - 12 * 3600_000L, now);
        UsageEvents.Event x = new UsageEvents.Event();
        long[] t = new long[64];
        int[] type = new int[64];
        int n = 0;
        while (ev.getNextEvent(x)) {
            int k = x.getEventType();
            boolean yt = (k == Vaqt.RESUMED || k == Vaqt.PAUSED) && YT.equals(x.getPackageName());
            if (!yt && k != Vaqt.SHUTDOWN && k != Vaqt.STARTUP) continue;
            if (n == t.length) {
                t = Arrays.copyOf(t, n * 2);
                type = Arrays.copyOf(type, n * 2);
            }
            t[n] = x.getTimeStamp();
            type[n++] = k;
        }
        if (!ytShown && (n == 0 || type[n - 1] != Vaqt.RESUMED)) return; // YouTube is not on screen

        long used = Vaqt.used(t, type, n, midnight, now);
        Log.i("uz.tv.home", "YouTube today " + used / 60_000 + " min of " + LIMIT / 60_000);
        if (used >= LIMIT) {
            performGlobalAction(GLOBAL_ACTION_HOME);
            Toast.makeText(this, "Bugungi YouTube vaqti tugadi", Toast.LENGTH_LONG).show();
        } else {
            h.postDelayed(later, LIMIT - used + 1000);
        }
    }
}
