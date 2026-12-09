package uz.tv.home;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;

/** One answer box: whole and decimal numbers grouped in threes, fractions stacked, a mixed number as both. */
public class Javob extends View {
    static final int ODDIY = 0, XATO = 1, TOGRI = 2;
    static final int GREEN = 0xFF3FB950, RED = 0xFFF85149, DIM = 0xFF5A6270;

    final int index;
    String s = "";
    int state = ODDIY;
    final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG), fill = new Paint(Paint.ANTI_ALIAS_FLAG), line = new Paint(Paint.ANTI_ALIAS_FLAG);

    Javob(Context c, int index, boolean input) {
        super(c);
        this.index = index;
        setFocusable(input);
        setClickable(input);
        fill.setColor(0xFF0B0D12);
        line.setStyle(Paint.Style.STROKE);
    }

    void set(String v, int st) {
        s = v;
        state = st;
        invalidate();
    }

    @Override protected void onFocusChanged(boolean f, int dir, android.graphics.Rect prev) {
        super.onFocusChanged(f, dir, prev);
        invalidate();
    }

    @Override protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight(), sw = isFocused() ? (state != ODDIY ? 7 : 4) : state != ODDIY ? 4 : 2; // focus on a red box: thicker
        c.drawRoundRect(sw / 2, sw / 2, w - sw / 2, h - sw / 2, 12, 12, fill);
        line.setStrokeWidth(sw);
        line.setColor(state == TOGRI ? GREEN : state == XATO ? RED : isFocused() ? 0xFFFFFFFF : 0xFF3A4150);
        c.drawRoundRect(sw / 2, sw / 2, w - sw / 2, h - sw / 2, 12, 12, line);

        float x = 20, mid = h / 2;
        int sp = s.indexOf(' ');
        if (s.isEmpty() || (sp < 0 && s.indexOf('/') < 0)) {
            String g = s.isEmpty() ? "?" : Kasr.group(s);
            draw(c, g, x, mid + 12, Math.min(34, 34 * (w - 2 * x) / width(g, 34))); // 15 digits still fit
            return;
        }
        if (sp >= 0) x += draw(c, s.substring(0, sp), x, mid + 12, 34) + 10;
        String rest = s.substring(sp + 1);
        int k = rest.indexOf('/');
        String num = k < 0 ? rest : rest.substring(0, k), den = k < 0 ? "" : rest.substring(k + 1);
        float nw = width(num.isEmpty() ? "?" : num, 26), dw = width(den.isEmpty() ? "?" : den, 26), bw = Math.max(Math.max(nw, dw), 24);
        draw(c, num.isEmpty() ? "?" : num, x + (bw - nw) / 2, mid - 9, 26);
        line.setStrokeWidth(3);
        line.setColor(0xFFFFFFFF);
        c.drawLine(x - 2, mid, x + bw + 2, mid, line);
        draw(c, den.isEmpty() ? "?" : den, x + (bw - dw) / 2, mid + 31, 26);
    }

    float width(String t, float size) {
        text.setTextSize(size);
        return text.measureText(t);
    }

    /** Draws t ("?" = empty slot, dimmed); returns its width. */
    float draw(Canvas c, String t, float x, float y, float size) {
        text.setTextSize(size);
        text.setColor(t.equals("?") ? DIM : 0xFFFFFFFF);
        c.drawText(t, x, y, text);
        return text.measureText(t);
    }
}
