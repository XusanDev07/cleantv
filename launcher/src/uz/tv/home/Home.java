package uz.tv.home;

import android.Manifest;
import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextClock;
import android.widget.TextView;

import java.io.File;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class Home extends Activity implements Runnable {
    static final ZoneId TZ = ZoneId.of("Asia/Tashkent");
    static final int W = 1280, H = 720, PERIOD = 60000, FADE = 2000;

    final Handler ui = new Handler(Looper.getMainLooper());
    final ExecutorService bg = Executors.newSingleThreadExecutor();
    FrameLayout root;
    ImageView cur, nxt;
    LinearLayout leftPanel, rightPanel;
    TextView date, next, capTitle, capCredit;
    int idx = 0;
    boolean running, asked;
    LocalDate cacheDay;
    int[] today, tomorrow;

    BroadcastReceiver clock;

    // ponytail: named class, d8 8.2.2 crashes on javac's MethodParameters of inner (non-static) classes
    static class Clock extends BroadcastReceiver {
        final Home h;
        Clock(Home h) { this.h = h; }
        public void onReceive(Context c, Intent i) { h.refreshText(); }
    }

    public void run() {
        final int i = idx;
        bg.execute(() -> load(i));
        ui.postDelayed(this, PERIOD);
    }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        clock = new Clock(this);
        root = new FrameLayout(this);
        root.setBackgroundColor(Color.BLACK);
        cur = img();
        nxt = img();
        nxt.setAlpha(0f);
        root.addView(cur);
        root.addView(nxt);

        leftPanel = panel();
        TextClock clk = new TextClock(this);
        clk.setFormat12Hour("HH:mm");
        clk.setFormat24Hour("HH:mm");
        clk.setTimeZone(TZ.getId());
        clk.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, 104);
        clk.setTypeface(Typeface.create("sans-serif-light", Typeface.NORMAL));
        clk.setTextColor(Color.WHITE);
        clk.setIncludeFontPadding(false);
        date = text(24);
        next = text(20);
        leftPanel.addView(clk);
        leftPanel.addView(date);
        leftPanel.addView(next);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM | Gravity.START);
        lp.leftMargin = 56;
        lp.bottomMargin = 48;
        root.addView(leftPanel, lp);

        rightPanel = panel();
        capTitle = text(20);
        capCredit = text(14);
        rightPanel.addView(capTitle);
        rightPanel.addView(capCredit);
        rightPanel.setVisibility(View.GONE);
        FrameLayout.LayoutParams rp = new FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM | Gravity.END);
        rp.rightMargin = 56;
        rp.bottomMargin = 48;
        root.addView(rightPanel, rp);
        setContentView(root);
        refreshText();
    }

    ImageView img() {
        ImageView v = new ImageView(this);
        v.setScaleType(ImageView.ScaleType.CENTER_CROP);
        return v;
    }

    LinearLayout panel() {
        LinearLayout p = new LinearLayout(this);
        p.setOrientation(LinearLayout.VERTICAL);
        p.setPadding(28, 18, 28, 20);
        GradientDrawable g = new GradientDrawable();
        g.setColor(0x6B000000);
        g.setCornerRadius(22);
        p.setBackground(g);
        return p;
    }

    TextView text(float size) {
        TextView t = new TextView(this);
        t.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, size);
        t.setTextColor(Color.WHITE);
        return t;
    }

    @Override protected void onResume() {
        super.onResume();
        if (checkSelfPermission(Manifest.permission.READ_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED && !asked) {
            asked = true;
            requestPermissions(new String[]{Manifest.permission.READ_EXTERNAL_STORAGE}, 1);
        }
        IntentFilter f = new IntentFilter();
        f.addAction(Intent.ACTION_TIME_TICK);
        f.addAction(Intent.ACTION_TIME_CHANGED);
        f.addAction(Intent.ACTION_TIMEZONE_CHANGED);
        f.addAction(Intent.ACTION_DATE_CHANGED);
        registerReceiver(clock, f);
        refreshText();
        running = true;
        ui.post(this);
    }

    @Override protected void onPause() {
        running = false;
        ui.removeCallbacksAndMessages(null);
        unregisterReceiver(clock);
        super.onPause();
    }

    @Override protected void onDestroy() {
        bg.shutdownNow();
        super.onDestroy();
    }

    // UI thread only: Namoz keeps static mutable state.
    void refreshText() {
        ZonedDateTime now = ZonedDateTime.now(TZ);
        LocalDate d = now.toLocalDate();
        if (!d.equals(cacheDay)) {
            today = Namoz.times(d);
            tomorrow = Namoz.times(d.plusDays(1));
            cacheDay = d;
        }
        date.setText(Uz.dateLine(d));
        next.setText(Uz.nextLine(now.getHour() * 60 + now.getMinute(), today, tomorrow));
    }

    // Background thread: list, decode, read caption.
    void load(int i) {
        File dir = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), "Fon");
        List<File> files = Fon.list(dir);
        Bitmap bmp = null;
        String[] cap = null;
        int n = files.size(), pos = i;
        for (int k = 0; k < n && bmp == null; k++) {
            pos = (i + k) % n;
            bmp = decode(files.get(pos));
            if (bmp != null) cap = Fon.caption(files.get(pos));
        }
        final Bitmap b = bmp;
        final String[] c = cap;
        final int nextIdx = n == 0 ? 0 : (pos + 1) % n;
        ui.post(() -> show(b, c, nextIdx));
    }

    static Bitmap decode(File f) {
        try {
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(f.getPath(), o);
            int w = o.outWidth, h = o.outHeight;
            if (w <= 0 || h <= 0) return null;
            int s = Fon.sampleSize(w, h, W, H);
            while ((long) (w / s) * (h / s) > 2560L * 1440) s *= 2;
            o = new BitmapFactory.Options();
            o.inSampleSize = s;
            Bitmap raw = BitmapFactory.decodeFile(f.getPath(), o);
            if (raw == null) return null;
            // center-crop scale to exactly W x H
            float k = Math.max((float) W / raw.getWidth(), (float) H / raw.getHeight());
            int cw = Math.min(raw.getWidth(), Math.round(W / k)), ch = Math.min(raw.getHeight(), Math.round(H / k));
            Bitmap crop = Bitmap.createBitmap(raw, (raw.getWidth() - cw) / 2, (raw.getHeight() - ch) / 2, cw, ch);
            Bitmap out = Bitmap.createScaledBitmap(crop, W, H, true);
            if (crop != raw) crop.recycle();
            if (out != raw) raw.recycle();
            return out;
        } catch (Throwable t) { // includes OOM: skip this image
            return null;
        }
    }

    void show(Bitmap b, String[] cap, int nextIdx) {
        if (!running) {
            if (b != null) b.recycle();
            return;
        }
        idx = nextIdx;
        if (cap == null) {
            rightPanel.setVisibility(View.GONE);
        } else {
            capTitle.setText(cap[0]);
            capCredit.setText(cap[1]);
            capCredit.setVisibility(cap[1].isEmpty() ? View.GONE : View.VISIBLE);
            rightPanel.setVisibility(View.VISIBLE);
        }
        final ImageView old = cur, in = nxt;
        Bitmap stale = bmpOf(in); // left over if a fade was interrupted
        in.setImageDrawable(null);
        if (stale != null) stale.recycle();
        final Bitmap oldBmp = bmpOf(old);
        if (b == null) { // nothing to show: black
            old.setImageDrawable(null);
            in.setImageDrawable(null);
            if (oldBmp != null) oldBmp.recycle();
            return;
        }
        in.setImageBitmap(b);
        in.setAlpha(0f);
        in.animate().alpha(1f).setDuration(FADE);
        old.animate().alpha(0f).setDuration(FADE).withEndAction(() -> {
            old.setImageDrawable(null);
            if (oldBmp != null) oldBmp.recycle();
        });
        cur = in;
        nxt = old;
    }

    static Bitmap bmpOf(ImageView v) {
        return v.getDrawable() instanceof android.graphics.drawable.BitmapDrawable
                ? ((android.graphics.drawable.BitmapDrawable) v.getDrawable()).getBitmap() : null;
    }
}
