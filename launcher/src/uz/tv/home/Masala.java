package uz.tv.home;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/**
 * Math sets that earn YouTube minutes for today (docs/2026-12-09-masala-vaqt-design.md). Opened by
 * com.android.qorovul when the time is up. State lives in the "masala" prefs, saved with commit():
 * the vendor force-stops this package whenever YouTube opens.
 */
public class Masala extends Activity {
    static final int BG = 0xFF0B0D12, CARD = 0xFF161A22, BTN = 0xFF232936, GREY = 0xFF8B949E;
    static final int[] CHIP = {0xFF2EA0A0, 0xFFD29922, 0xFF8957E5};
    static final String[] LEVEL = {"Oson", "O'rta", "Qiyin"};
    static final String[] KEYS = {"1", "2", "3", "4", "5", "6", "7", "8", "9", ",", "0", "/", "1½", "⌫", "Tayyor"};

    FrameLayout root;
    List<Toplam> all;
    Set<Integer> solved = new HashSet<>();
    int pending = -1, ok, hints;
    Toplam set;
    String[] ans;
    Javob[] fields;
    TextView[] hintBtn, hintText;
    View[] cards;
    TextView reward, msg;
    ScrollView scroll;
    LinearLayout col;
    FrameLayout keypad;
    Javob shown;
    MediaPlayer mp;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        try (InputStreamReader r = new InputStreamReader(getResources().openRawResource(R.raw.masala), StandardCharsets.UTF_8)) {
            all = Toplam.parse(r);
        } catch (IOException e) {
            throw new IllegalStateException("res/raw/masala.txt", e); // checked by test/Check.java at build time
        }
        root = new FrameLayout(this);
        root.setBackgroundColor(BG);
        setContentView(root);
        offer();
    }

    @Override protected void onNewIntent(Intent i) {
        super.onNewIntent(i);
        offer();
    }

    @Override protected void onPause() {
        super.onPause();
        if (set != null) prefs().edit().putString("answers", String.join("\n", ans)).commit();
    }

    SharedPreferences prefs() { return getSharedPreferences("masala", MODE_PRIVATE); }

    void load() {
        SharedPreferences p = prefs();
        solved.clear();
        for (String s : p.getString("solved", "").split(",")) if (!s.isEmpty()) solved.add(Integer.parseInt(s));
        pending = p.getInt("pending", -1);
    }

    // ---- screens ----

    void offer() {
        load();
        set = null;
        LinearLayout v = column();
        v.addView(label("Bugungi YouTube vaqti tugadi", 40, Color.WHITE));
        int left = Toplam.pick(all, solved, pending, new Random());
        if (left < 0) {
            v.addView(label("Hamma to'plamlar ishlandi! Yangilari qo'shilishini kuting.", 26, Color.WHITE), gap(24));
            show(v, null);
            return;
        }
        v.addView(label("Masala va misollarni ishlab, qo'shimcha daqiqa oling!", 26, Color.WHITE), gap(24));
        v.addView(label("Oson: 5 ta topshiriq, +10 daqiqa · O'rta: 10 ta, +20 daqiqa · Qiyin: 5 ta, +40 daqiqa", 22, GREY), gap(24));
        v.addView(label("Ishlangan to'plamlar: " + solved.size() + " / " + all.size(), 22, GREY), gap(12));
        boolean resume = left == pending;
        TextView go = button(resume ? "Davom ettirish" : "Boshlash", 28);
        go.setOnClickListener(x -> start());
        v.addView(go, gap(48));
        show(v, go);
    }

    void start() {
        load();
        int id = Toplam.pick(all, solved, pending, new Random());
        if (id < 0) {
            offer();
            return;
        }
        SharedPreferences p = prefs();
        if (id != pending) p.edit().putInt("pending", id).putString("answers", "").putInt("ok", 0).putInt("hints", 0).commit();
        pending = id;
        for (Toplam t : all) if (t.id == id) set = t;
        int n = set.tasks.size();
        ans = new String[n];
        String[] saved = p.getString("answers", "").split("\n", -1);
        for (int i = 0; i < n; i++) ans[i] = i < saved.length ? saved[i] : "";
        ok = p.getInt("ok", 0);
        hints = p.getInt("hints", 0);
        tasks();
    }

    void tasks() {
        int n = set.tasks.size();
        fields = new Javob[n];
        hintBtn = new TextView[n];
        hintText = new TextView[n];
        cards = new View[n];
        col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(80, 36, 80, 36);

        LinearLayout head = new LinearLayout(this);
        head.setGravity(Gravity.CENTER_VERTICAL);
        TextView chip = label(LEVEL[set.level], 24, Color.WHITE);
        chip.setPadding(16, 4, 16, 4);
        chip.setBackground(round(CHIP[set.level], 8));
        head.addView(chip);
        reward = label("", 28, Color.WHITE);
        head.addView(reward, margins(new LinearLayout.LayoutParams(-2, -2), 16, 0));
        col.addView(head);
        updateReward();

        for (int i = 0; i < n; i++) col.addView(card(i), gap(20));
        TextView check = button("Tekshirish", 28);
        check.setOnClickListener(x -> check());
        LinearLayout.LayoutParams lp = gap(28);
        lp.gravity = Gravity.CENTER_HORIZONTAL;
        col.addView(check, lp);

        scroll = new ScrollView(this);
        scroll.addView(col);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        msg = label("", 24, Color.WHITE);
        msg.setGravity(Gravity.CENTER);
        msg.setPadding(24, 14, 24, 14);
        msg.setBackgroundColor(CARD);
        msg.setVisibility(View.GONE);
        page.addView(msg, new LinearLayout.LayoutParams(-1, -2));
        View first = firstOpen();
        show(page, first != null ? first : check);
    }

    View card(int i) {
        Toplam.Topshiriq t = set.tasks.get(i);
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setPadding(28, 20, 28, 24);
        c.setBackground(round(CARD, 16));
        cards[i] = c;
        String type = t.type.equals("misol") ? "Misol" : t.type.equals("masala") ? "Masala" : "Geometriya";
        c.addView(label((i + 1) + ". " + type, 18, CHIP[set.level]));
        c.addView(label(t.text, 24, Color.WHITE), gap(8));
        if (!t.figs.isEmpty()) c.addView(new Shakl(this, t.figs), margins(new LinearLayout.LayoutParams(360, 240), 0, 8));

        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        Javob f = new Javob(this, i, true);
        fields[i] = f;
        f.set(ans[i], (ok >> i & 1) != 0 ? Javob.TOGRI : Javob.ODDIY);
        f.setOnClickListener(x -> openKeypad(f));
        f.setOnFocusChangeListener((x, has) -> { if (has) scrollTo(c); });
        row.addView(f, new LinearLayout.LayoutParams(420, 96));
        if (!t.unit.isEmpty()) row.addView(label(t.unit, 24, Color.WHITE), margins(new LinearLayout.LayoutParams(-2, -2), 16, 0));
        View space = new View(this);
        row.addView(space, new LinearLayout.LayoutParams(0, 1, 1));
        TextView h = button("Maslahat (-" + Toplam.cost(set.level) + " daqiqa)", 20);
        h.setOnClickListener(x -> openHint(i));
        hintBtn[i] = h;
        row.addView(h);
        c.addView(row, gap(14));

        TextView ht = label("Maslahat: " + t.hint, 20, 0xFFC9D1D9);
        hintText[i] = ht;
        c.addView(ht, gap(12));
        refresh(i);
        return c;
    }

    /** Solved answers are locked green; an opened hint stays open. */
    void refresh(int i) {
        boolean done = (ok >> i & 1) != 0, open = (hints >> i & 1) != 0;
        fields[i].setFocusable(!done);
        hintBtn[i].setVisibility(done || open ? View.GONE : View.VISIBLE);
        hintText[i].setVisibility(open ? View.VISIBLE : View.GONE);
    }

    void updateReward() {
        reward.setText("to'plam · +" + Toplam.reward(set.level, Integer.bitCount(hints)) + " daqiqa");
    }

    void openHint(int i) {
        hints |= 1 << i;
        prefs().edit().putInt("hints", hints).commit();
        refresh(i);
        updateReward();
        fields[i].requestFocus();
    }

    void check() {
        int empty = 0, wrong = 0;
        View firstEmpty = null, firstWrong = null;
        for (int i = 0; i < ans.length; i++)
            if ((ok >> i & 1) == 0 && ans[i].isEmpty()) {
                empty++;
                if (firstEmpty == null) firstEmpty = fields[i];
            }
        if (empty > 0) {
            say("Avval hamma javoblarni kiriting: " + empty + " ta javob bo'sh");
            firstEmpty.requestFocus();
            return;
        }
        for (int i = 0; i < ans.length; i++) {
            if ((ok >> i & 1) != 0) continue;
            if (Kasr.same(ans[i], set.tasks.get(i).answer)) {
                ok |= 1 << i;
                fields[i].set(ans[i], Javob.TOGRI);
            } else {
                wrong++;
                fields[i].set(ans[i], Javob.XATO);
                if (firstWrong == null) firstWrong = fields[i];
            }
            refresh(i);
        }
        prefs().edit().putInt("ok", ok).putString("answers", String.join("\n", ans)).commit();
        if (wrong > 0) {
            play(R.raw.lose);
            say(wrong + " ta javob xato. Qizil ramkadagilarni qayta ishlab ko'ring.");
            firstWrong.requestFocus();
            return;
        }
        int min = Toplam.reward(set.level, Integer.bitCount(hints));
        if (min > 0) {
            try { // earn first: the set is marked solved only when the minutes are saved
                Bundle x = new Bundle();
                x.putInt("min", min);
                getContentResolver().call(Uri.parse("content://com.android.qorovul"), "earn", null, x);
            } catch (RuntimeException e) {
                Log.w("uz.tv.home", "earn failed", e);
                say("Vaqtni qo'shib bo'lmadi. Kattalarga ayting.");
                return;
            }
        }
        solved.add(set.id);
        StringBuilder sb = new StringBuilder();
        for (int id : solved) sb.append(sb.length() > 0 ? "," : "").append(id);
        prefs().edit().putString("solved", sb.toString()).putInt("pending", -1).putString("answers", "").putInt("ok", 0).putInt("hints", 0).commit();
        pending = -1;
        set = null;
        play(R.raw.win);
        result(min);
    }

    void result(int min) {
        LinearLayout v = column();
        v.addView(label("Barakalla! Hammasi to'g'ri!", 44, Javob.GREEN));
        v.addView(label(min > 0 ? "+" + min + " daqiqa YouTube vaqti qo'shildi" : "To'plam ishlandi, lekin maslahatlar butun vaqtni oldi.", 28, Color.WHITE), gap(24));
        LinearLayout row = new LinearLayout(this);
        TextView yt = button("YouTube'ni ochish", 26), more = button("Yana to'plam ishlash", 26);
        yt.setOnClickListener(x -> {
            Home.launchPkg(this, "com.google.android.youtube.tv");
            finish();
        });
        more.setOnClickListener(x -> start());
        row.addView(yt);
        row.addView(more, margins(new LinearLayout.LayoutParams(-2, -2), 24, 0));
        v.addView(row, gap(48));
        show(v, yt);
    }

    // ---- keypad ----

    void openKeypad(Javob f) {
        shown = new Javob(this, f.index, false);
        shown.set(ans[f.index], Javob.ODDIY);
        keypad = new FrameLayout(this);
        keypad.setBackgroundColor(0xCC000000);
        keypad.setClickable(true);
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(28, 24, 28, 28);
        panel.setBackground(round(CARD, 16));
        panel.addView(label((f.index + 1) + "-javob", 24, Color.WHITE));
        panel.addView(shown, margins(new LinearLayout.LayoutParams(420, 96), 0, 12));
        View first = null;
        for (int r = 0; r < 5; r++) {
            LinearLayout row = new LinearLayout(this);
            for (int k = 0; k < 3; k++) {
                String key = KEYS[r * 3 + k];
                TextView b = button(key, 28);
                b.setGravity(Gravity.CENTER);
                b.setOnClickListener(x -> {
                    if (key.equals("Tayyor")) closeKeypad(true);
                    else type(key.equals("1½") ? ' ' : key.equals("⌫") ? '<' : key.charAt(0));
                });
                row.addView(b, margins(new LinearLayout.LayoutParams(132, 64), k > 0 ? 12 : 0, 0));
                if (first == null) first = b;
            }
            panel.addView(row, gap(12));
        }
        keypad.addView(panel, new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER));
        ((ViewGroup) root.getChildAt(0)).setDescendantFocusability(ViewGroup.FOCUS_BLOCK_DESCENDANTS); // D-pad stays on the keypad
        root.addView(keypad);
        first.requestFocus();
    }

    /** next: "Tayyor" moves on to the next open answer (or "Tekshirish"); Back returns to the same one. */
    void closeKeypad(boolean next) {
        int i = shown.index;
        root.removeView(keypad);
        keypad = null;
        shown = null;
        ((ViewGroup) root.getChildAt(0)).setDescendantFocusability(ViewGroup.FOCUS_AFTER_DESCENDANTS);
        prefs().edit().putString("answers", String.join("\n", ans)).commit();
        View to = fields[i];
        if (next) {
            to = col.getChildAt(col.getChildCount() - 1); // Tekshirish
            for (int j = i + 1; j < ans.length; j++)
                if ((ok >> j & 1) == 0) {
                    to = fields[j];
                    break;
                }
        }
        to.requestFocus();
    }

    void type(char key) {
        Javob f = keypad != null ? fields[shown.index] : (Javob) getCurrentFocus();
        String v = Kasr.type(ans[f.index], key);
        ans[f.index] = v;
        f.set(v, Javob.ODDIY);
        if (shown != null) shown.set(v, Javob.ODDIY);
    }

    @Override public boolean dispatchKeyEvent(KeyEvent e) {
        int k = e.getKeyCode();
        boolean typing = keypad != null || getCurrentFocus() instanceof Javob;
        char c = 0;
        if (k >= KeyEvent.KEYCODE_0 && k <= KeyEvent.KEYCODE_9) c = (char) ('0' + k - KeyEvent.KEYCODE_0);
        else if (k >= KeyEvent.KEYCODE_NUMPAD_0 && k <= KeyEvent.KEYCODE_NUMPAD_9) c = (char) ('0' + k - KeyEvent.KEYCODE_NUMPAD_0);
        else if (k == KeyEvent.KEYCODE_DEL) c = '<';
        else if (k == KeyEvent.KEYCODE_COMMA || k == KeyEvent.KEYCODE_PERIOD || k == KeyEvent.KEYCODE_NUMPAD_DOT) c = ',';
        else if (k == KeyEvent.KEYCODE_SLASH || k == KeyEvent.KEYCODE_NUMPAD_DIVIDE) c = '/';
        else if (k == KeyEvent.KEYCODE_SPACE) c = ' ';
        if (typing && c != 0) {
            if (e.getAction() == KeyEvent.ACTION_DOWN) type(c);
            return true;
        }
        if (keypad != null && k == KeyEvent.KEYCODE_BACK) {
            if (e.getAction() == KeyEvent.ACTION_UP) closeKeypad(false);
            return true;
        }
        return super.dispatchKeyEvent(e);
    }

    // ---- helpers ----

    void play(int res) {
        if (mp != null) mp.release(); // a new check cuts the previous sound
        mp = MediaPlayer.create(this, res);
        if (mp == null) return;
        MediaPlayer m = mp;
        m.setOnCompletionListener(x -> {
            x.release();
            if (mp == m) mp = null;
        });
        m.start();
    }

    @Override protected void onDestroy() {
        super.onDestroy();
        if (mp != null) mp.release();
        mp = null;
    }

    void say(String s) {
        msg.setText(s);
        msg.setVisibility(View.VISIBLE);
    }

    void scrollTo(View card) {
        scroll.post(() -> scroll.smoothScrollTo(0, Math.max(0, card.getTop() - 24)));
    }

    void show(View v, View focus) {
        root.removeAllViews();
        keypad = null;
        shown = null;
        root.addView(v, new FrameLayout.LayoutParams(-1, -1));
        if (focus != null) focus.requestFocus();
    }

    View firstOpen() {
        for (int i = 0; i < fields.length; i++) if ((ok >> i & 1) == 0) return fields[i];
        return null;
    }

    LinearLayout column() {
        LinearLayout v = new LinearLayout(this);
        v.setOrientation(LinearLayout.VERTICAL);
        v.setGravity(Gravity.CENTER);
        v.setPadding(120, 60, 120, 60);
        return v;
    }

    TextView label(String s, int px, int color) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_PX, px);
        t.setTextColor(color);
        return t;
    }

    TextView button(String s, int px) {
        TextView b = label(s, px, Color.WHITE);
        b.setPadding(28, 12, 28, 12);
        b.setFocusable(true);
        b.setClickable(true);
        GradientDrawable bg = round(BTN, 12);
        b.setBackground(bg);
        b.setOnFocusChangeListener((v, f) -> {
            bg.setColor(f ? Color.WHITE : BTN);
            b.setTextColor(f ? BG : Color.WHITE);
        });
        return b;
    }

    static GradientDrawable round(int color, int r) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(r);
        return d;
    }

    static LinearLayout.LayoutParams gap(int top) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
        lp.topMargin = top;
        return lp;
    }

    static LinearLayout.LayoutParams margins(LinearLayout.LayoutParams lp, int left, int top) {
        lp.leftMargin = left;
        lp.topMargin = top;
        return lp;
    }
}
