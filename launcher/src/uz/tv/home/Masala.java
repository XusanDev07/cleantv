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
    static final int TEXT_W = 660; // card text column: clear of the keypad, which opens on the right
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
    TextView reward, progress, msg, checkBtn;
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
        if (set != null) prefs().edit().putString("answers", String.join(";", ans)).commit();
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
        v.addView(label("Bugungi YouTube vaqti tugadi", 44, Color.WHITE), gap(0)); // gap: wrap width, so the column centres it
        int left = Toplam.pick(all, solved, pending, new Random());
        if (left < 0) {
            v.addView(label("Hamma to'plamlar ishlandi! Yangilari qo'shilishini kuting.", 28, Color.WHITE), gap(28));
            show(v, null);
            return;
        }
        v.addView(label("Masala va misollarni ishlab, qo'shimcha daqiqa oling!", 28, Color.WHITE), gap(16));
        LinearLayout levels = new LinearLayout(this);
        for (int l = 0; l < 3; l++) {
            LinearLayout c = new LinearLayout(this);
            c.setOrientation(LinearLayout.VERTICAL);
            c.setGravity(Gravity.CENTER);
            c.setPadding(20, 22, 20, 22);
            c.setBackground(round(CARD, 16));
            c.addView(chip(LEVEL[l], l), gap(0));
            c.addView(label(Toplam.SONI[l] + " ta topshiriq", 24, Color.WHITE), gap(16));
            c.addView(bold(label("+" + Toplam.MIN[l] + " daqiqa", 36, Color.WHITE)), gap(4));
            c.addView(label("Maslahat: -" + Toplam.cost(l) + " daqiqa", 18, GREY), gap(6));
            levels.addView(c, margins(new LinearLayout.LayoutParams(280, -2), l > 0 ? 24 : 0, 0));
        }
        v.addView(levels, gap(40));
        v.addView(label("To'plam tasodifan tanlanadi. Ishlangan to'plamlar: " + solved.size() + " / " + all.size(), 20, GREY), gap(32));
        TextView go = button(left == pending ? "Davom ettirish" : "Boshlash", 30);
        go.setOnClickListener(x -> start());
        v.addView(go, gap(28));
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
        // ';' not '\n': Android's prefs XML pads a value that ends in '\n' with indentation spaces.
        String[] saved = p.getString("answers", "").split(";", -1);
        for (int i = 0; i < n; i++) ans[i] = i < saved.length ? Kasr.clean(saved[i]) : "";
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

        // Header stays on screen: level, progress, minutes.
        LinearLayout head = new LinearLayout(this);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setPadding(80, 18, 80, 14);
        head.addView(chip(LEVEL[set.level] + " to'plam", set.level));
        head.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1));
        progress = label("", 24, GREY);
        head.addView(progress);
        reward = bold(label("", 32, Color.WHITE));
        head.addView(reward, margins(new LinearLayout.LayoutParams(-2, -2), 40, 0));

        col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(80, 4, 80, 36);
        for (int i = 0; i < n; i++) col.addView(card(i), margins(new LinearLayout.LayoutParams(-1, -2), 0, i > 0 ? 20 : 0));
        TextView check = button("Tekshirish", 30);
        checkBtn = check;
        check.setOnClickListener(x -> check());
        LinearLayout.LayoutParams lp = gap(28);
        lp.gravity = Gravity.CENTER_HORIZONTAL;
        col.addView(check, lp);
        updateReward();

        scroll = new ScrollView(this);
        scroll.addView(col);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.addView(head, new LinearLayout.LayoutParams(-1, -2));
        page.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        msg = label("", 24, Color.WHITE);
        msg.setGravity(Gravity.CENTER);
        msg.setPadding(24, 14, 24, 14);
        msg.setBackgroundColor(BTN);
        msg.setVisibility(View.GONE);
        page.addView(msg, new LinearLayout.LayoutParams(-1, -2));
        View first = firstOpen();
        show(page, first != null ? first : check);
    }

    /** Text, answer and hint on the left (narrow enough to stay visible beside the keypad), the drawing on the right. */
    View card(int i) {
        Toplam.Topshiriq t = set.tasks.get(i);
        LinearLayout c = new LinearLayout(this);
        c.setPadding(28, 20, 28, 24);
        c.setBackground(round(CARD, 16));
        cards[i] = c;
        LinearLayout left = new LinearLayout(this);
        left.setOrientation(LinearLayout.VERTICAL);
        c.addView(left, new LinearLayout.LayoutParams(0, -2, 1));

        LinearLayout top = new LinearLayout(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        String type = t.type.equals("misol") ? "Misol" : t.type.equals("masala") ? "Masala" : "Geometriya";
        top.addView(bold(label((i + 1) + ". " + type, 22, CHIP[set.level])));
        top.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1));
        TextView h = button("Maslahat (-" + Toplam.cost(set.level) + " daqiqa)", 20);
        h.setPadding(20, 8, 20, 8);
        h.setOnClickListener(x -> openHint(i));
        hintBtn[i] = h;
        top.addView(h);
        left.addView(top, new LinearLayout.LayoutParams(-1, -2)); // hint button at the card's right edge (or beside the drawing)

        TextView q = label(t.text, 26, Color.WHITE);
        q.setLineSpacing(4, 1);
        left.addView(q, margins(new LinearLayout.LayoutParams(TEXT_W, -2), 0, 10));

        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        Javob f = new Javob(this, i, true);
        fields[i] = f;
        f.set(ans[i], (ok >> i & 1) != 0 ? Javob.TOGRI : Javob.ODDIY);
        f.setOnClickListener(x -> openKeypad(f));
        f.setOnFocusChangeListener((x, has) -> { if (has) scrollTo(c); });
        row.addView(f, new LinearLayout.LayoutParams(380, 96));
        // The hint button sits above-right of the box: without these, RIGHT reaches the next card's hint.
        f.setId(View.generateViewId());
        h.setId(View.generateViewId());
        f.setNextFocusRightId(h.getId());
        h.setNextFocusLeftId(f.getId());
        h.setNextFocusDownId(f.getId());
        if (!t.unit.isEmpty()) row.addView(label(t.unit, 26, Color.WHITE), margins(new LinearLayout.LayoutParams(-2, -2), 16, 0));
        left.addView(row, gap(16));

        TextView ht = label("Maslahat: " + t.hint, 22, 0xFFC9D1D9);
        ht.setLineSpacing(3, 1);
        hintText[i] = ht;
        left.addView(ht, margins(new LinearLayout.LayoutParams(TEXT_W, -2), 0, 14));
        if (!t.figs.isEmpty()) {
            LinearLayout.LayoutParams fp = margins(new LinearLayout.LayoutParams(380, 260), 24, 0);
            fp.gravity = Gravity.CENTER_VERTICAL;
            c.addView(new Shakl(this, t.figs), fp);
        }
        refresh(i);
        return c;
    }

    /** Solved answers are locked green; an opened hint stays open. */
    void refresh(int i) {
        boolean done = (ok >> i & 1) != 0, open = (hints >> i & 1) != 0;
        fields[i].setFocusable(!done);
        hintBtn[i].setVisibility(done || open ? View.GONE : View.VISIBLE);
        // A GONE target makes RIGHT fall back to the default search, which finds another card's hint.
        fields[i].setNextFocusRightId(done || open ? fields[i].getId() : hintBtn[i].getId());
        hintText[i].setVisibility(open ? View.VISIBLE : View.GONE);
    }

    void updateReward() {
        reward.setText("+" + Toplam.reward(set.level, Integer.bitCount(hints)) + " daqiqa");
        progress.setText("To'g'ri: " + Integer.bitCount(ok) + " / " + set.tasks.size());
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
        prefs().edit().putInt("ok", ok).putString("answers", String.join(";", ans)).commit();
        updateReward();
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
                Bundle r = getContentResolver().call(Uri.parse("content://com.android.qorovul"), "earn", null, x);
                // null: the provider process died mid-call (ContentResolver swallows the RemoteException)
                if (r == null || !r.containsKey("bonus")) throw new IllegalStateException("earn: no reply");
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
        v.addView(label("Barakalla! Hammasi to'g'ri!", 44, Javob.GREEN), gap(0));
        if (min > 0) {
            v.addView(bold(label("+" + min + " daqiqa", 72, Color.WHITE)), gap(24));
            v.addView(label("YouTube vaqti qo'shildi", 28, Color.WHITE), gap(0));
        } else {
            v.addView(label("To'plam ishlandi, lekin maslahatlar butun vaqtni oldi.", 28, Color.WHITE), gap(28));
        }
        LinearLayout row = new LinearLayout(this);
        TextView yt = button("YouTube'ni ochish", 28), more = button("Yana to'plam ishlash", 28);
        yt.setOnClickListener(x -> {
            Home.launchPkg(this, "com.google.android.youtube.tv");
            finish();
        });
        more.setOnClickListener(x -> start());
        row.addView(yt);
        row.addView(more, margins(new LinearLayout.LayoutParams(-2, -2), 24, 0));
        v.addView(row, gap(44));
        v.addView(label("Ishlangan to'plamlar: " + solved.size() + " / " + all.size(), 20, GREY), gap(28));
        show(v, yt);
    }

    // ---- keypad ----

    void openKeypad(Javob f) {
        shown = new Javob(this, f.index, false);
        shown.set(ans[f.index], Javob.ODDIY);
        keypad = new FrameLayout(this);
        keypad.setBackgroundColor(0x66000000); // light: the question on the left stays readable
        keypad.setClickable(true);
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(28, 24, 28, 28);
        panel.setBackground(round(CARD, 16));
        panel.addView(bold(label((f.index + 1) + "-javob", 24, Color.WHITE)));
        panel.addView(shown, margins(new LinearLayout.LayoutParams(-1, 90), 0, 12));
        View first = null;
        for (int r = 0; r < 5; r++) {
            LinearLayout row = new LinearLayout(this);
            for (int k = 0; k < 3; k++) {
                String key = KEYS[r * 3 + k];
                TextView b = button(key, 28);
                b.setGravity(Gravity.CENTER);
                b.setPadding(0, 8, 0, 8);
                b.setOnClickListener(x -> {
                    if (key.equals("Tayyor")) closeKeypad(true);
                    else type(key.equals("1½") ? ' ' : key.equals("⌫") ? '<' : key.charAt(0));
                });
                row.addView(b, margins(new LinearLayout.LayoutParams(124, 60), k > 0 ? 10 : 0, 0));
                if (first == null) first = b;
            }
            panel.addView(row, gap(10));
        }
        FrameLayout.LayoutParams kp = new FrameLayout.LayoutParams(-2, -2, Gravity.END | Gravity.CENTER_VERTICAL);
        kp.rightMargin = 48;
        keypad.addView(panel, kp);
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
        prefs().edit().putString("answers", String.join(";", ans)).commit();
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
        // Up/down walks the open answers and "Tekshirish" only (hint buttons are reached with right),
        // one press per step: the default search lands on the next card's hint, and ScrollView may only scroll.
        View cur = getCurrentFocus();
        if (keypad == null && set != null && (k == KeyEvent.KEYCODE_DPAD_DOWN || k == KeyEvent.KEYCODE_DPAD_UP)) {
            int at = -1, n = fields.length;
            boolean onHint = false, onCheck = cur == checkBtn;
            for (int i = 0; i < n; i++)
                if (cur == fields[i] || cur == hintBtn[i]) {
                    at = i;
                    onHint = cur == hintBtn[i];
                }
            if (at >= 0 || onCheck) {
                if (e.getAction() == KeyEvent.ACTION_DOWN) {
                    View to = null;
                    if (k == KeyEvent.KEYCODE_DPAD_DOWN && !onCheck) {
                        if (onHint && (ok >> at & 1) == 0) to = fields[at];
                        for (int i = at + 1; to == null && i < n; i++) if ((ok >> i & 1) == 0) to = fields[i];
                        if (to == null) to = checkBtn;
                    } else if (k == KeyEvent.KEYCODE_DPAD_UP) {
                        for (int i = (onCheck ? n : at) - 1; to == null && i >= 0; i--) if ((ok >> i & 1) == 0) to = fields[i];
                        if (to == null) scroll.smoothScrollTo(0, 0); // first answer: show the header and first card
                    }
                    if (to != null) to.requestFocus();
                }
                return true;
            }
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
        scroll.post(() -> scroll.smoothScrollTo(0, card == cards[0] ? 0 : card.getTop() - 24)); // first card: keep the header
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

    TextView chip(String s, int level) {
        TextView t = bold(label(s, 24, Color.WHITE));
        t.setPadding(16, 4, 16, 6);
        t.setBackground(round(CHIP[level], 8));
        return t;
    }

    static TextView bold(TextView t) {
        t.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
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
