package uz.tv.home;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.View;
import java.util.ArrayList;
import java.util.List;

/** The "f" polygons of a task, fitted into the view (y up), with each edge's label outside its middle. */
public class Shakl extends View {
    final List<double[]> pts = new ArrayList<>();
    final List<String[]> labels = new ArrayList<>();
    final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG), edge = new Paint(Paint.ANTI_ALIAS_FLAG), text = new Paint(Paint.ANTI_ALIAS_FLAG);

    Shakl(Context c, List<String> figs) {
        super(c);
        for (String f : figs) {
            pts.add(Toplam.points(f));
            labels.add(Toplam.labels(f));
        }
        fill.setColor(0x402EA0A0);
        edge.setStyle(Paint.Style.STROKE);
        edge.setStrokeWidth(3);
        edge.setColor(0xFFFFFFFF);
        text.setTextSize(21);
        text.setColor(0xFFC9D1D9);
        text.setTextAlign(Paint.Align.CENTER);
    }

    @Override protected void onDraw(Canvas c) {
        double minX = Double.MAX_VALUE, minY = Double.MAX_VALUE, maxX = -Double.MAX_VALUE, maxY = -Double.MAX_VALUE;
        for (double[] p : pts)
            for (int i = 0; i < p.length; i += 2) {
                minX = Math.min(minX, p[i]);
                maxX = Math.max(maxX, p[i]);
                minY = Math.min(minY, p[i + 1]);
                maxY = Math.max(maxY, p[i + 1]);
            }
        float padX = 76, padY = 36, w = getWidth(), h = getHeight(); // room for labels beside / above the edges
        double s = Math.min((w - 2 * padX) / Math.max(maxX - minX, 1e-9), (h - 2 * padY) / Math.max(maxY - minY, 1e-9));
        double ox = (w - (maxX - minX) * s) / 2, oy = (h - (maxY - minY) * s) / 2;
        int m = pts.size();
        float[][] X = new float[m][], Y = new float[m][];
        for (int f = 0; f < m; f++) {
            double[] p = pts.get(f);
            int n = p.length / 2;
            X[f] = new float[n];
            Y[f] = new float[n];
            for (int i = 0; i < n; i++) {
                X[f][i] = (float) (ox + (p[2 * i] - minX) * s);
                Y[f][i] = (float) (oy + (maxY - p[2 * i + 1]) * s);
            }
        }
        for (int f = 0; f < m; f++) {
            Path path = new Path();
            path.moveTo(X[f][0], Y[f][0]);
            for (int i = 1; i < X[f].length; i++) path.lineTo(X[f][i], Y[f][i]);
            path.close();
            fill.setAlpha(new int[]{0x40, 0x66, 0x2A}[f % 3]); // a box drawn as 3 faces reads as 3D
            c.drawPath(path, fill);
            c.drawPath(path, edge);
        }
        for (int f = 0; f < m; f++) {
            float[] x = X[f], y = Y[f];
            int n = x.length;
            float cx = 0, cy = 0;
            for (int i = 0; i < n; i++) {
                cx += x[i] / n;
                cy += y[i] / n;
            }
            String[] l = labels.get(f);
            for (int i = 0; i < n; i++) {
                if (l[i].isEmpty()) continue;
                int j = (i + 1) % n;
                float mx = (x[i] + x[j]) / 2, my = (y[i] + y[j]) / 2, nx = -(y[j] - y[i]), ny = x[j] - x[i];
                float len = (float) Math.hypot(nx, ny);
                if (len == 0) continue;
                nx /= len;
                ny /= len;
                if ((mx - cx) * nx + (my - cy) * ny < 0) { // point away from the shape's centre
                    nx = -nx;
                    ny = -ny;
                }
                float off = Math.abs(nx) * (text.measureText(l[i]) / 2 + 10) + Math.abs(ny) * 20;
                // Outside would land on another face or shape (a box's side, a path around a lawn): put it inside.
                for (int g = 0; g < m; g++)
                    if (g != f && inside(X[g], Y[g], mx + nx * 6, my + ny * 6)) { // just outside the edge
                        nx = -nx;
                        ny = -ny;
                        break;
                    }
                c.drawText(l[i], mx + nx * off, my + ny * off + 7, text);
            }
        }
    }

    static boolean inside(float[] x, float[] y, float px, float py) {
        boolean in = false;
        for (int i = 0, j = x.length - 1; i < x.length; j = i++)
            if ((y[i] > py) != (y[j] > py) && px < (x[j] - x[i]) * (py - y[i]) / (y[j] - y[i]) + x[i]) in = !in;
        return in;
    }
}
