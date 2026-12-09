package uz.tv.home;

import android.Manifest;
import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextClock;
import android.widget.TextView;
import android.widget.Toast;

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
    LinearLayout row;
    boolean shown;
    final Runnable hideRow = () -> hideRow(true);
    static final int SLIDE = 250, SHIFT = 140, AUTOHIDE = 10000;
    static final String[] NAMES = {"YouTube", "Brauzer", "Telegram", "PDF", "Televizor", "Sozlamalar", "Barchasi"};
    static final int[] ICONS = {R.drawable.ic_youtube, R.drawable.ic_brauzer, R.drawable.ic_telegram,
            R.drawable.ic_pdf, R.drawable.ic_tv, R.drawable.ic_sozlamalar, R.drawable.ic_barchasi};
    static final int KEYCODE_SOURCE = 2001; // Hikeen remote SOURCE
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
        for (TextView t : new TextView[]{capTitle, capCredit}) {
            t.setMaxWidth(560);
            t.setMaxLines(2);
            t.setEllipsize(android.text.TextUtils.TruncateAt.END);
        }
        rightPanel.addView(capTitle);
        rightPanel.addView(capCredit);
        rightPanel.setVisibility(View.GONE);
        FrameLayout.LayoutParams rp = new FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM | Gravity.END);
        rp.rightMargin = 56;
        rp.bottomMargin = 48;
        root.addView(rightPanel, rp);
        buildRow();
        setContentView(root);
        refreshText();
    }

    void buildRow() {
        row = new LinearLayout(this);
        row.setPadding(16, 12, 16, 12);
        GradientDrawable g = new GradientDrawable();
        g.setColor(0xA8080A0E);
        g.setCornerRadius(24);
        row.setBackground(g);
        for (int i = 0; i < NAMES.length; i++) {
            final int n = i;
            LinearLayout b = new LinearLayout(this);
            b.setOrientation(LinearLayout.VERTICAL);
            b.setGravity(Gravity.CENTER);
            b.setFocusable(true);
            b.setClickable(true);
            ImageView ic = new ImageView(this);
            ic.setImageResource(ICONS[i]);
            ic.setImageTintList(ColorStateList.valueOf(Color.WHITE));
            TextView t = text(15);
            t.setGravity(Gravity.CENTER);
            t.setText(NAMES[i]);
            b.addView(ic, new LinearLayout.LayoutParams(32, 32));
            b.addView(t, new LinearLayout.LayoutParams(-2, -2));
            GradientDrawable bg = new GradientDrawable();
            bg.setCornerRadius(16);
            bg.setColor(Color.TRANSPARENT);
            b.setBackground(bg);
            b.setOnFocusChangeListener((v, f) -> {
                int c = f ? 0xFF0B0D12 : Color.WHITE;
                bg.setColor(f ? Color.WHITE : Color.TRANSPARENT);
                ic.setImageTintList(ColorStateList.valueOf(c));
                t.setTextColor(c);
            });
            b.setOnClickListener(v -> open(n));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(96, 84);
            if (i < NAMES.length - 1) lp.rightMargin = 8;
            row.addView(b, lp);
        }
        row.setVisibility(View.GONE);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        lp.bottomMargin = 28;
        root.addView(row, lp);
    }

    void open(int n) {
        switch (n) {
            case 0: launchPkg(this, "com.google.android.youtube.tv"); break;
            case 1: launchPkg(this, "com.android.chrome"); break;
            case 2: launch(this, new Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://web.telegram.org/a/"))
                    .setPackage("com.android.chrome").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); break;
            case 3: launchPkg(this, "uz.tv.pdf"); break;
            // Televizor: tvui needs a signature permission. Hikeen's exported HotkeyService (system uid)
            // shows the source menu over any app, focused on the last source; OK there starts tvui.
            // (Zeasn's own auto-open needs persist.sys.isTV, which HOME clears.) Zeasn is the fallback.
            case 4:
                try {
                    if (startService(new Intent().setClassName("com.hikeen.tvsettings", "com.hikeen.tvsettings.menu.HotkeyService")
                            .putExtra("keyevent_keycode", KEYCODE_SOURCE).putExtra("keyevent_keystate", 1)) != null) break;
                } catch (RuntimeException e) {
                    Log.w("uz.tv.home", "source menu failed", e);
                }
                launch(this, new Intent(Intent.ACTION_MAIN).setClassName("com.zeasn.launcher", "com.zeasn.launcher.ui.MainActivity")
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); break;
            case 5: launchPkg(this, "com.android.tv.settings"); break;
            default: startActivity(new Intent(this, AllApps.class));
        }
    }

    static void launchPkg(Activity a, String pkg) {
        Intent in = a.getPackageManager().getLeanbackLaunchIntentForPackage(pkg);
        if (in == null) in = a.getPackageManager().getLaunchIntentForPackage(pkg);
        launch(a, in);
    }

    static void launch(Activity a, Intent in) {
        try {
            if (in == null) throw new IllegalStateException("no launch intent");
            a.startActivity(in);
        } catch (RuntimeException e) { // not installed, or not allowed
            Log.w("uz.tv.home", "launch failed: " + in, e);
            Toast.makeText(a, "Ilova topilmadi", Toast.LENGTH_SHORT).show();
        }
    }

    void showRow() {
        shown = true;
        row.setTranslationY(200);
        row.setVisibility(View.VISIBLE);
        row.animate().translationY(0).setDuration(SLIDE).withEndAction(null);
        leftPanel.animate().translationY(-SHIFT).setDuration(SLIDE);
        rightPanel.animate().translationY(-SHIFT).setDuration(SLIDE);
        row.getChildAt(0).requestFocus();
        ui.removeCallbacks(hideRow);
        ui.postDelayed(hideRow, AUTOHIDE);
    }

    void hideRow(boolean animate) {
        ui.removeCallbacks(hideRow);
        shown = false;
        if (animate) {
            row.animate().translationY(200).setDuration(SLIDE).withEndAction(() -> {
                if (!shown) row.setVisibility(View.GONE);
            });
            leftPanel.animate().translationY(0).setDuration(SLIDE);
            rightPanel.animate().translationY(0).setDuration(SLIDE);
        } else {
            row.animate().cancel();
            leftPanel.animate().cancel();
            rightPanel.animate().cancel();
            row.setVisibility(View.GONE);
            leftPanel.setTranslationY(0);
            rightPanel.setTranslationY(0);
        }
    }

    @Override public boolean dispatchKeyEvent(KeyEvent e) {
        int k = e.getKeyCode();
        if (k == KEYCODE_SOURCE) {
            if (e.getAction() == KeyEvent.ACTION_UP && e.getRepeatCount() == 0) open(4);
            return true;
        }
        if (!shown) {
            if (k == KeyEvent.KEYCODE_BACK) return true; // a HOME activity never finishes
            if (k == KeyEvent.KEYCODE_DPAD_DOWN || k == KeyEvent.KEYCODE_DPAD_CENTER || k == KeyEvent.KEYCODE_ENTER) {
                if (e.getAction() == KeyEvent.ACTION_DOWN && e.getRepeatCount() == 0) showRow();
                return true;
            }
            return super.dispatchKeyEvent(e);
        }
        ui.removeCallbacks(hideRow);
        ui.postDelayed(hideRow, AUTOHIDE);
        if (k == KeyEvent.KEYCODE_BACK) {
            if (e.getAction() == KeyEvent.ACTION_DOWN) hideRow(true);
            return true;
        }
        return super.dispatchKeyEvent(e);
    }

    @Override protected void onNewIntent(Intent i) {
        super.onNewIntent(i);
        hideRow(false);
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
        hideRow(false);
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
        try {
            load0(i);
        } catch (Throwable t) { // never let a bad file kill HOME
            Log.w("uz.tv.home", "load failed", t);
        }
    }

    void load0(int i) {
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
            int rot = 0;
            try {
                int ex = new android.media.ExifInterface(f.getPath()).getAttributeInt(
                        android.media.ExifInterface.TAG_ORIENTATION, android.media.ExifInterface.ORIENTATION_NORMAL);
                rot = ex == 6 ? 90 : ex == 3 ? 180 : ex == 8 ? 270 : 0;
            } catch (Exception e) { /* no EXIF: upright */ }
            if (rot == 90 || rot == 270) { int t = w; w = h; h = t; } // upright dimensions
            int s = Fon.sampleSize(w, h, W, H);
            while ((long) (w / s) * (h / s) > 2560L * 1440) s *= 2;
            o = new BitmapFactory.Options();
            o.inSampleSize = s;
            Bitmap raw = BitmapFactory.decodeFile(f.getPath(), o);
            if (raw == null) return null;
            // center-crop + rotate + scale to exactly W x H in one allocation
            boolean sw = rot == 90 || rot == 270;
            int rw = sw ? raw.getHeight() : raw.getWidth(), rh = sw ? raw.getWidth() : raw.getHeight(); // upright size
            float k = Math.max((float) W / rw, (float) H / rh);
            int cw = Math.min(rw, Math.round(W / k)), ch = Math.min(rh, Math.round(H / k)); // crop in upright space
            int cx = (rw - cw) / 2, cy = (rh - ch) / 2;
            // map upright crop rect back to raw pixel space
            int sx = rot == 90 ? cy : rot == 270 ? rh - cy - ch : rot == 180 ? rw - cx - cw : cx;
            int sy = rot == 90 ? rw - cx - cw : rot == 270 ? cx : rot == 180 ? rh - cy - ch : cy;
            int sw2 = sw ? ch : cw, sh2 = sw ? cw : ch;
            Matrix m = new Matrix();
            m.postRotate(rot);
            m.postScale((float) W / cw, (float) H / ch);
            Bitmap out = Bitmap.createBitmap(raw, sx, sy, sw2, sh2, m, true);
            if (out != raw) raw.recycle();
            return out;
        } catch (Throwable t) { // includes OOM: skip this image
            Log.w("uz.tv.home", "decode failed: " + f, t);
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
        in.animate().cancel();
        old.animate().cancel();
        old.setAlpha(1f); // outgoing stays opaque underneath: no dip toward black
        in.setImageBitmap(b);
        in.setAlpha(0f);
        root.removeView(in); // incoming goes on top of outgoing, below the panels
        root.addView(in, 1);
        in.animate().alpha(1f).setDuration(FADE).withEndAction(() -> {
            if (bmpOf(old) == oldBmp) old.setImageDrawable(null);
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
