package uz.tv.home;

import android.accessibilityservice.AccessibilityService;
import android.app.usage.UsageEvents;
import android.app.usage.UsageStatsManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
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
 * Lives in its own package com.android.qorovul, process com.hisilicon.explorer (see qorovul/AndroidManifest.xml).
 * At the limit it presses HOME, which closes YouTube, then opens uz.tv.home/.Masala, where math sets earn
 * minutes for today (Bonus). youtube.com in Chrome is blocked separately (deploy.sh).
 */
public class Qorovul extends AccessibilityService {
    static final String YT = "com.google.android.youtube.tv";
    static final long LIMIT = 30 * 60_000L; // kuniga 30 daqiqa; o'zgartirish: shu son, keyin build.sh + deploy.sh

    final Handler h = new Handler(Looper.getMainLooper());
    final Runnable later = () -> check(false);
    final Runnable openMasala = this::openMasala;

    /** Today's YouTube RESUMED/PAUSED and device SHUTDOWN/STARTUP events. */
    static final class Jurnal {
        long[] t = new long[64];
        int[] type = new int[64];
        int n;
        long midnight, now;
        int day; // yyyymmdd
    }

    static Jurnal read(Context ctx) {
        Jurnal j = new Jurnal();
        Calendar c = Calendar.getInstance();
        j.now = c.getTimeInMillis();
        j.day = c.get(Calendar.YEAR) * 10000 + (c.get(Calendar.MONTH) + 1) * 100 + c.get(Calendar.DAY_OF_MONTH);
        c.set(Calendar.HOUR_OF_DAY, 0);
        c.set(Calendar.MINUTE, 0);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        j.midnight = c.getTimeInMillis();

        // From 12 h before midnight, so a session that started yesterday still counts from 00:00.
        UsageEvents ev = ((UsageStatsManager) ctx.getSystemService(USAGE_STATS_SERVICE)).queryEvents(j.midnight - 12 * 3600_000L, j.now);
        UsageEvents.Event x = new UsageEvents.Event();
        while (ev.getNextEvent(x)) {
            int k = x.getEventType();
            boolean yt = (k == Vaqt.RESUMED || k == Vaqt.PAUSED) && YT.equals(x.getPackageName());
            if (!yt && k != Vaqt.SHUTDOWN && k != Vaqt.STARTUP) continue;
            if (j.n == j.t.length) {
                j.t = Arrays.copyOf(j.t, j.n * 2);
                j.type = Arrays.copyOf(j.type, j.n * 2);
            }
            j.t[j.n] = x.getTimeStamp();
            j.type[j.n++] = k;
        }
        return j;
    }

    /** Minutes earned today (ms); a bonus from another day is 0. */
    static long bonus(Context ctx, int day) {
        SharedPreferences p = ctx.getSharedPreferences("qorovul", MODE_PRIVATE);
        return p.getInt("day", 0) == day ? p.getLong("bonus", 0) : 0;
    }

    @Override protected void onServiceConnected() { check(false); }
    @Override public void onAccessibilityEvent(AccessibilityEvent e) { check(true); }
    @Override public void onInterrupt() {}

    void check(boolean ytShown) {
        h.removeCallbacks(later);
        Jurnal j = read(this);
        if (!ytShown && (j.n == 0 || j.type[j.n - 1] != Vaqt.RESUMED)) return; // YouTube is not on screen

        long used = Vaqt.used(j.t, j.type, j.n, j.midnight, j.now);
        long allowed = LIMIT + bonus(this, j.day);
        Log.i("uz.tv.home", "YouTube today " + used / 60_000 + " min of " + allowed / 60_000);
        if (used >= allowed) {
            // HOME first: YouTube is closed even if Masala cannot open.
            performGlobalAction(GLOBAL_ACTION_HOME);
            h.removeCallbacks(openMasala);
            h.postDelayed(openMasala, 700);
        } else {
            h.postDelayed(later, allowed - used + 1000);
        }
    }

    void openMasala() {
        try {
            startActivity(new Intent().setClassName("uz.tv.home", "uz.tv.home.Masala").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        } catch (RuntimeException e) {
            Log.w("uz.tv.home", "Masala did not open", e);
            Toast.makeText(this, "Bugungi YouTube vaqti tugadi", Toast.LENGTH_LONG).show();
        }
    }
}
