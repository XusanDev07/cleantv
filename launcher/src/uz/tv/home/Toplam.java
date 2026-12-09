package uz.tv.home;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import java.util.Set;

/** One math set from res/raw/masala.txt (format: docs/2026-12-09-masala-vaqt-design.md); pure, so test/Check.java can run it. */
public final class Toplam {
    public static final int OSON = 0, ORTA = 1, QIYIN = 2;
    public static final String[] DARAJA = {"oson", "orta", "qiyin"};
    public static final int[] MIN = {10, 20, 40}, SONI = {5, 10, 5};
    static final List<String> TURLAR = Arrays.asList("misol", "masala", "geo");

    public final int id, level;
    public final List<Topshiriq> tasks = new ArrayList<>();

    Toplam(int id, int level) {
        this.id = id;
        this.level = level;
    }

    public static final class Topshiriq {
        public String text, type, answer, calc, hint, unit = "";
        public final List<String> figs = new ArrayList<>();
        int line;
    }

    /** Minutes one hint costs. */
    public static int cost(int level) { return MIN[level] / SONI[level]; }

    /** Minutes the set gives after this many hints. */
    public static int reward(int level, int hints) { return Math.max(0, MIN[level] - hints * cost(level)); }

    public static List<Toplam> parse(Reader r) throws IOException {
        BufferedReader in = new BufferedReader(r);
        List<Toplam> all = new ArrayList<>();
        Toplam set = null;
        Topshiriq t = null;
        int n = 0;
        for (String s; (s = in.readLine()) != null; ) {
            n++;
            if (n == 1 && s.startsWith("﻿")) s = s.substring(1);
            if (s.trim().isEmpty() || s.startsWith("//")) continue;
            if (s.length() < 3 || s.charAt(1) != ' ') throw new IOException("line " + n + ": expected '<c> <text>'");
            char c = s.charAt(0);
            String v = s.substring(2).trim();
            if (c == '#') {
                done(t);
                t = null;
                String[] p = v.split(" ");
                int level = p.length == 2 ? Arrays.asList(DARAJA).indexOf(p[1]) : -1;
                if (level < 0 || !p[0].matches("\\d{1,4}")) throw new IOException("line " + n + ": expected '# <id> <oson|orta|qiyin>'");
                all.add(set = new Toplam(Integer.parseInt(p[0]), level));
                continue;
            }
            if (c == '?') {
                if (set == null) throw new IOException("line " + n + ": task before '#'");
                done(t);
                set.tasks.add(t = new Topshiriq());
                t.text = v;
                t.line = n;
                continue;
            }
            if (t == null) throw new IOException("line " + n + ": '" + c + "' before '?'");
            if (c == 'f') t.figs.add(v);
            else if (c == 'u') t.unit = once(t.unit.isEmpty() ? null : t.unit, v, n);
            else if (c == 't') {
                if (!TURLAR.contains(v)) throw new IOException("line " + n + ": type must be misol, masala or geo");
                t.type = once(t.type, v, n);
            } else if (c == '=') t.answer = once(t.answer, v, n);
            else if (c == '~') t.calc = once(t.calc, v, n);
            else if (c == '!') t.hint = once(t.hint, v, n);
            else throw new IOException("line " + n + ": unknown '" + c + "'");
        }
        done(t);
        return all;
    }

    private static String once(String old, String v, int n) throws IOException {
        if (old != null) throw new IOException("line " + n + ": repeated");
        return v;
    }

    private static void done(Topshiriq t) throws IOException {
        if (t != null && (t.type == null || t.answer == null || t.calc == null || t.hint == null))
            throw new IOException("line " + t.line + ": task needs t, =, ~ and !");
    }

    /** pending if it is still unsolved, else a random unsolved set id; -1 when all are solved. */
    public static int pick(List<Toplam> all, Set<Integer> solved, int pending, Random rnd) {
        List<Integer> free = new ArrayList<>();
        for (Toplam s : all) {
            if (solved.contains(s.id)) continue;
            if (s.id == pending) return pending;
            free.add(s.id);
        }
        return free.isEmpty() ? -1 : free.get(rnd.nextInt(free.size()));
    }

    /** "x0,y0 x1,y1 ... | labels" -> {x0, y0, x1, y1, ...}. */
    public static double[] points(String f) {
        String[] p = f.split("\\|", -1)[0].trim().split("\\s+");
        double[] xy = new double[p.length * 2];
        for (int i = 0; i < p.length; i++) {
            String[] q = p[i].split(",");
            if (q.length != 2) throw new IllegalArgumentException("point " + p[i]);
            xy[2 * i] = Double.parseDouble(q[0]);
            xy[2 * i + 1] = Double.parseDouble(q[1]);
        }
        return xy;
    }

    /** One label per edge (edge i goes from point i to point i+1, the last one closes the shape); "" = none. */
    public static String[] labels(String f) {
        int n = points(f).length / 2;
        int bar = f.indexOf('|');
        if (bar < 0) {
            String[] none = new String[n];
            Arrays.fill(none, "");
            return none;
        }
        String[] l = f.substring(bar + 1).split(";", -1);
        if (l.length != n) throw new IllegalArgumentException(l.length + " labels for " + n + " points");
        for (int i = 0; i < n; i++) l[i] = l[i].trim();
        return l;
    }
}
