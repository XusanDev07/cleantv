package uz.tv.home;

import java.time.LocalDate;

/** Toshkent namoz vaqtlari (islom.uz parametrlari, praytimes.org usuli). */
public final class Namoz {
    static final double LAT = 41.2995, LNG = 69.2401, TZ = 5;
    private static double J, decl;

    private Namoz() {}

    private static double sin(double d) { return Math.sin(Math.toRadians(d)); }
    private static double cos(double d) { return Math.cos(Math.toRadians(d)); }
    private static double fix(double a, double n) { a -= n * Math.floor(a / n); return a; }

    /** Quyosh holati: [tenglama (soat), og'ish (daraja)]. */
    private static double[] sun(double j) {
        double D = j - 2451545.0;
        double g = fix(357.529 + 0.98560028 * D, 360);
        double q = fix(280.459 + 0.98564736 * D, 360);
        double L = fix(q + 1.915 * sin(g) + 0.020 * sin(2 * g), 360);
        double e = 23.439 - 0.00000036 * D;
        double ra = fix(Math.toDegrees(Math.atan2(cos(e) * sin(L), cos(L))) / 15, 24);
        return new double[] {q / 15 - ra, Math.toDegrees(Math.asin(sin(e) * sin(L)))};
    }

    private static double noon(double t) { return fix(12 - sun(J + t)[0], 24); }

    private static double ang(double a, double t, boolean ccw) {
        decl = sun(J + t)[1];
        double h = Math.toDegrees(Math.acos((-sin(a) - sin(decl) * sin(LAT)) / (cos(decl) * cos(LAT)))) / 15;
        return noon(t) + (ccw ? -h : h);
    }

    private static double asr(double t) {
        decl = sun(J + t)[1];
        double a = -Math.toDegrees(Math.atan(1 / (2 + Math.tan(Math.toRadians(Math.abs(LAT - decl))))));
        return ang(a, t, false);
    }

    private static double julian(int y, int m, int d) {
        if (m <= 2) { y--; m += 12; }
        int A = y / 100, B = 2 - A + A / 4;
        return Math.floor(365.25 * (y + 4716)) + Math.floor(30.6001 * (m + 1)) + d + B - 1524.5;
    }

    /** Bomdod, Quyosh, Peshin, Asr, Shom, Xufton: yarim tundan beri daqiqalar. */
    public static int[] times(LocalDate d) {
        J = julian(d.getYear(), d.getMonthValue(), d.getDayOfMonth()) - LNG / (15 * 24);
        double[] x = {
            ang(15.5, 5 / 24.0, true), ang(0.833, 6 / 24.0, true), noon(12 / 24.0),
            asr(13 / 24.0), ang(0.833, 18 / 24.0, false), ang(15.5, 18 / 24.0, false)};
        int[] r = new int[6];
        for (int i = 0; i < 6; i++) {
            double v = x[i] + TZ - LNG / 15 + (i == 4 ? 4 / 60.0 : 0);
            r[i] = (int) Math.floor(v * 60 + 0.5);
        }
        return r;
    }
}
