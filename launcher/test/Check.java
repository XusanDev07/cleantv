import java.io.File;
import java.io.IOException;
import java.io.StringReader;
import java.math.BigInteger;
import java.util.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.LocalDate;
import java.util.List;
import java.util.Arrays;
import uz.tv.home.Fon;
import uz.tv.home.Kasr;
import uz.tv.home.Namoz;
import uz.tv.home.Toplam;
import uz.tv.home.Uz;
import uz.tv.home.Vaqt;

public class Check {
    static void eq(Object expected, Object actual, String what) {
        if (!expected.equals(actual))
            throw new AssertionError(what + ": expected <" + expected + "> but was <" + actual + ">");
    }

    static String fmt(int[] t) {
        StringBuilder sb = new StringBuilder();
        for (int m : t) sb.append(sb.length() > 0 ? " " : "").append(Uz.hhmm(m));
        return sb.toString();
    }

    static void namozYear() throws Exception {
        List<String> lines = Files.readAllLines(Paths.get("test/islomuz-2027.txt"));
        eq(365, lines.size(), "fixture lines");
        int off = 0, max = 0;
        for (String line : lines) {
            String[] p = line.trim().split("\\s+");
            int[] t = Namoz.times(LocalDate.parse(p[0]));
            for (int i = 0; i < 6; i++) {
                String[] hh = p[i + 1].split(":");
                int d = Math.abs(t[i] - (Integer.parseInt(hh[0]) * 60 + Integer.parseInt(hh[1])));
                if (d > 1) throw new AssertionError(p[0] + " #" + i + " off by " + d);
                if (d != 0) off++;
                max = Math.max(max, d);
            }
        }
        if (off >= 2190 / 10) throw new AssertionError("non-exact " + off + "/2190");
        System.out.println("namoz: non-exact " + off + "/2190, max " + max);
        eq("06:11 07:36 12:15 15:13 16:58 18:19", fmt(Namoz.times(LocalDate.of(2026, 12, 8))), "2026-12-08");
    }

    static void uzText() {
        int[] T = {371, 456, 735, 913, 1018, 1099};
        eq("Seshanba, 8-dekabr · 28 Jumadis soniy", Uz.dateLine(LocalDate.of(2026, 12, 8)), "date 1");
        eq("Juma, 15-yanvar · 7 Shaʼbon", Uz.dateLine(LocalDate.of(2027, 1, 15)), "date 2");
        eq("Asr 15:13 - 1 soat 13 daqiqadan keyin", Uz.nextLine(840, T, T), "asr");
        eq("Peshin 12:15 - 22 daqiqadan keyin", Uz.nextLine(713, T, T), "peshin");
        eq("Shom 16:58 - 1 soatdan keyin", Uz.nextLine(958, T, T), "shom");
        eq("Quyosh 07:36 - 1 daqiqadan keyin", Uz.nextLine(455, T, T), "quyosh");
        eq("Bomdod 06:12 - 11 soat 42 daqiqadan keyin",
            Uz.nextLine(1110, T, new int[]{372, 457, 735, 913, 1018, 1099}), "nextAfterIsha");
        eq("Shom 16:58 - 1 soat 45 daqiqadan keyin", Uz.nextLine(913, T, T), "exact tie");
    }

    static void fon() throws Exception {
        eq(0, Fon.list(new File("/yo'q")).size(), "listMissingDir");
        eq(0, Fon.list(null).size(), "listNull");
        File d = Files.createTempDirectory("fon").toFile();
        try {
            for (String n : new String[]{"b.JPG", "a.jpeg", "c.txt", "d.webp", "e.gif"})
                Files.write(new File(d, n).toPath(), new byte[]{1});
            List<String> names = new java.util.ArrayList<>();
            for (File f : Fon.list(d)) names.add(f.getName());
            eq("[a.jpeg, b.JPG, d.webp]", names.toString(), "listFilters");

            File a = new File(d, "a.jpeg");
            Files.write(new File(d, "a.txt").toPath(),
                "Gargantua va Endurance\nInterstellar - Christopher Nolan, 2014\n".getBytes(StandardCharsets.UTF_8));
            eq("[Gargantua va Endurance, Interstellar - Christopher Nolan, 2014]",
                Arrays.toString(Fon.caption(a)), "captionOk");
            Files.write(new File(d, "a.txt").toPath(), "Chorvoq\n".getBytes(StandardCharsets.UTF_8));
            eq("[Chorvoq, ]", Arrays.toString(Fon.caption(a)), "captionOneLine");
            eq(true, Fon.caption(new File(d, "b.JPG")) == null, "captionMissing");
            Files.write(new File(d, "a.txt").toPath(), " \n\n".getBytes(StandardCharsets.UTF_8));
            eq(true, Fon.caption(a) == null, "captionEmpty");
            Files.write(new File(d, "a.txt").toPath(), new byte[]{(byte) 0xEF, (byte) 0xBB, (byte) 0xBF, '\n'});
            eq(true, Fon.caption(a) == null, "captionBomOnly");
            Files.write(new File(d, "a.txt").toPath(), new String(new char[4097]).replace((char) 0, 'x').getBytes(StandardCharsets.UTF_8));
            eq(true, Fon.caption(a) == null, "captionTooBig");
        } finally {
            for (File f : d.listFiles()) f.delete();
            d.delete();
        }
        eq(1, Fon.sampleSize(1280, 720, 1280, 720), "ss 1280");
        eq(2, Fon.sampleSize(3840, 2160, 1280, 720), "ss 3840");
        eq(2, Fon.sampleSize(5120, 2160, 1280, 720), "ss 5120");
        eq(2, Fon.sampleSize(4000, 3000, 1280, 720), "ss 4000");
        eq(1, Fon.sampleSize(640, 360, 1280, 720), "ss 640");
        eq(4, Fon.sampleSize(7680, 4320, 1280, 720), "ss 7680");
    }

    static long used(long[] t, int[] type, long now) { return Vaqt.used(t, type, t.length, 0, now); }

    static void vaqt() {
        long m = 60_000;
        int R = Vaqt.RESUMED, P = Vaqt.PAUSED, S = Vaqt.STOPPED, UP = Vaqt.STARTUP;
        eq(0L, used(new long[0], new int[0], 90 * m), "none");
        eq(30 * m, used(new long[]{10 * m, 40 * m, 41 * m}, new int[]{R, P, S}, 90 * m), "closed, stop after pause");
        eq(5 * m, used(new long[]{-20 * m, 5 * m}, new int[]{R, P}, 90 * m), "from midnight only");
        eq(0L, used(new long[]{-50 * m, -40 * m}, new int[]{R, P}, 90 * m), "yesterday");
        eq(30 * m, used(new long[]{60 * m}, new int[]{R}, 90 * m), "open until now");
        eq(20 * m, used(new long[]{0, 10 * m, 20 * m, 25 * m, 50 * m}, new int[]{R, P, R, P, R}, 55 * m), "sessions + open");
        eq(10 * m, used(new long[]{10 * m, 50 * m, 60 * m}, new int[]{R, R, P}, 90 * m), "lost pause: gap dropped");
        eq(0L, used(new long[]{10 * m, 30 * m}, new int[]{R, UP}, 90 * m), "power cut while open");
        eq(20 * m, used(new long[]{10 * m, 20 * m, 30 * m, 40 * m}, new int[]{R, P, UP, R}, 50 * m), "after reboot");
        // YouTube: ShellActivity hands over to MainActivity; Shell's STOPPED comes after Main's RESUMED.
        eq(5 * m, used(new long[]{0, 0, 0, m / 60, 5 * m}, new int[]{R, P, R, S, P}, 90 * m), "stop of the previous activity");
        eq(135 * m, Vaqt.bonusAfterEarn(0, 155 * m, 30 * m, 10 * m), "over limit before earning: counts from now");
        eq(10 * m, Vaqt.bonusAfterEarn(0, 30 * m, 30 * m, 10 * m), "exactly at limit");
        eq(30 * m, Vaqt.bonusAfterEarn(10 * m, 20 * m, 30 * m, 20 * m), "earned early, unused");
        eq(50 * m, Vaqt.bonusAfterEarn(40 * m, 60 * m, 30 * m, 10 * m), "second set");
    }

    static void kasr() {
        eq(true, Kasr.same("1/2", "2/4"), "equiv fraction");
        eq(true, Kasr.same("0,5", "1/2"), "decimal = fraction");
        eq(true, Kasr.same("1 3/4", "7/4"), "mixed = improper");
        eq(true, Kasr.same("1,75", "1 3/4"), "decimal = mixed");
        eq(true, Kasr.same("007", "7"), "leading zeros");
        eq(true, Kasr.same("9999999999", "9999999999"), "10 digits");
        eq(false, Kasr.same("0,33", "1/3"), "no rounding");
        for (String bad : new String[]{"", "3/", "/3", "3/0", "1,", ",5", "1 2", "1 2/", "1/2/3", "1,2,3", "a"})
            eq(true, Kasr.parse(bad) == null, "bad: '" + bad + "'");
        eq("3/", Kasr.type("3", '/'), "slash after digits");
        eq("", Kasr.type("", '/'), "slash needs digits");
        eq("3/", Kasr.type("3/", '/'), "one slash");
        eq("2 ", Kasr.type("2", ' '), "mixed after whole");
        eq("2 3/", Kasr.type("2 3", '/'), "mixed fraction");
        eq("2 3/4", Kasr.type("2 3/4", ' '), "one space");
        eq("2,5", Kasr.type("2,5", '/'), "no slash in decimal");
        eq("2/3", Kasr.type("2/3", ','), "no comma in fraction");
        eq("2 3", Kasr.type("2 3", ','), "no comma in mixed");
        eq("1,", Kasr.type("1", ','), "comma");
        eq("", Kasr.type("", ','), "comma needs digits");
        eq("5", Kasr.type("0", '5'), "lone zero replaced");
        eq("2 3", Kasr.type("2 3/", '<'), "backspace");
        eq("", Kasr.type("", '<'), "backspace empty");
        eq("123456789012345", Kasr.type("123456789012345", '6'), "max 15");
        eq("1 234 567 890", Kasr.group("1234567890"), "group");
        eq("12 345,678", Kasr.group("12345,678"), "group decimal");
        eq("999", Kasr.group("999"), "short");
        // Saved answers come back through Kasr.clean: Android's prefs XML pads a value ending in '\n' with spaces.
        eq("", Kasr.clean("    "), "clean: indentation only");
        eq("2 3/4", Kasr.clean("2 3/4"), "clean: mixed kept");
        eq("12", Kasr.clean("12a"), "clean: junk dropped");
        eq("2 ", Kasr.clean("2 "), "clean: typing a mixed number");
    }

    static void toplam() throws Exception {
        List<Toplam> s = Toplam.parse(Files.newBufferedReader(Paths.get("test/masala-namuna.txt")));
        eq(2, s.size(), "sets"); eq(61, s.get(1).id, "id"); eq(Toplam.QIYIN, s.get(1).level, "level");
        eq("sm²", s.get(0).tasks.get(4).unit, "unit");
        eq("[0.0, 0.0, 10.0, 0.0, 10.0, 4.0, 6.0, 4.0, 6.0, 7.0, 0.0, 7.0]", Arrays.toString(Toplam.points(s.get(0).tasks.get(4).figs.get(0))), "points");
        eq("[10 sm, 4 sm, , , 6 sm, 7 sm]", Arrays.toString(Toplam.labels(s.get(0).tasks.get(4).figs.get(0))), "labels");
        eq(10, Toplam.reward(Toplam.OSON, 0), "oson"); eq(6, Toplam.reward(Toplam.OSON, 2), "oson 2 hints");
        eq(32, Toplam.reward(Toplam.QIYIN, 1), "qiyin 1 hint"); eq(0, Toplam.reward(Toplam.ORTA, 10), "orta all hints");
        Set<Integer> none = new HashSet<>();
        eq(61, Toplam.pick(s, none, 61, new Random(1)), "pending kept");
        eq(1, Toplam.pick(s, new HashSet<>(Arrays.asList(61)), 61, new Random(1)), "solved pending ignored");
        eq(-1, Toplam.pick(s, new HashSet<>(Arrays.asList(1, 61)), -1, new Random(1)), "all solved");
        eq("[]", errors(s, false).toString(), "fixture valid");
        s.get(1).tasks.get(1).answer = "36001";
        eq(true, errors(s, false).toString().contains("61.2"), "calc mismatch caught");
        s.get(1).tasks.get(1).answer = "36000"; s.get(1).tasks.get(1).hint = "Javob 36 000 so'm.";
        eq(true, errors(s, false).toString().contains("61.2"), "hint leak caught");
        s.get(1).tasks.get(1).hint = "Oxiridan boshlab o'ylang.";
        s.get(0).tasks.get(1).answer = "0168"; s.get(0).tasks.get(1).calc = "168";
        eq(true, errors(s, false).toString().contains("1.2: answer '0168' cannot be typed"), "untypeable answer caught");
        eq("[7, 1]", Arrays.toString(eval("(1+2.5)*4/2")), "eval");
        for (String bad : new String[]{"? x\n", "# 5 juda\n", "# 5 oson\n? x\nt misol\n~ 1\n! h\n"})
            try { Toplam.parse(new StringReader(bad)); throw new AssertionError("parsed: " + bad); } catch (IOException e) { }
    }

    // ---- masala content: exact calc, validator, blind re-solve ----

    /** Value of a "~" line: numbers (decimal point), + - * / ( ); {numerator, denominator > 0} in lowest terms. */
    static BigInteger[] eval(String calc) {
        int[] at = {0};
        String e = calc.replace(" ", "");
        BigInteger[] v = sum(e, at);
        if (at[0] != e.length()) throw new IllegalArgumentException("junk at " + at[0] + " in " + calc);
        return v;
    }

    static BigInteger[] sum(String e, int[] at) {
        BigInteger[] v = product(e, at);
        while (at[0] < e.length() && (e.charAt(at[0]) == '+' || e.charAt(at[0]) == '-')) {
            boolean plus = e.charAt(at[0]++) == '+';
            BigInteger[] w = product(e, at);
            v = frac(v[0].multiply(w[1]).add((plus ? w[0] : w[0].negate()).multiply(v[1])), v[1].multiply(w[1]));
        }
        return v;
    }

    static BigInteger[] product(String e, int[] at) {
        BigInteger[] v = atom(e, at);
        while (at[0] < e.length() && (e.charAt(at[0]) == '*' || e.charAt(at[0]) == '/')) {
            boolean times = e.charAt(at[0]++) == '*';
            BigInteger[] w = atom(e, at);
            v = times ? frac(v[0].multiply(w[0]), v[1].multiply(w[1])) : frac(v[0].multiply(w[1]), v[1].multiply(w[0]));
        }
        return v;
    }

    static BigInteger[] atom(String e, int[] at) {
        if (at[0] < e.length() && e.charAt(at[0]) == '(') {
            at[0]++;
            BigInteger[] v = sum(e, at);
            if (at[0] >= e.length() || e.charAt(at[0]++) != ')') throw new IllegalArgumentException("missing ) in " + e);
            return v;
        }
        int i = at[0];
        while (at[0] < e.length() && (Character.isDigit(e.charAt(at[0])) || e.charAt(at[0]) == '.')) at[0]++;
        String num = e.substring(i, at[0]);
        if (!num.matches("\\d+(\\.\\d+)?")) throw new IllegalArgumentException("number expected at " + i + " in " + e);
        BigInteger[] v = Kasr.parse(num.replace('.', ','));
        return v;
    }

    static BigInteger[] frac(BigInteger p, BigInteger q) {
        if (q.signum() == 0) throw new ArithmeticException("division by zero");
        if (q.signum() < 0) { p = p.negate(); q = q.negate(); }
        BigInteger g = p.gcd(q);
        return g.signum() == 0 ? new BigInteger[]{p, q} : new BigInteger[]{p.divide(g), q.divide(g)};
    }

    /** Number tokens of a text, with "12 000" read as 12000 and "2,5" as a decimal. */
    static List<String> numbers(String text) {
        java.util.regex.Matcher g = java.util.regex.Pattern.compile("\\d{1,3}( \\d{3})+").matcher(text);
        StringBuffer b = new StringBuffer();
        while (g.find()) g.appendReplacement(b, g.group().replace(" ", ""));
        g.appendTail(b);
        List<String> out = new ArrayList<>();
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("\\d+(,\\d+|/\\d+)?").matcher(b);
        while (m.find()) out.add(m.group());
        return out;
    }

    static List<String> errors(List<Toplam> sets, boolean full) {
        List<String> err = new ArrayList<>();
        Set<Integer> ids = new HashSet<>();
        Set<String> texts = new HashSet<>();
        for (Toplam s : sets) {
            String id = String.valueOf(s.id);
            if (!ids.add(s.id)) err.add(id + ": duplicate id");
            if (s.tasks.size() != Toplam.SONI[s.level]) err.add(id + ": " + s.tasks.size() + " tasks, expected " + Toplam.SONI[s.level]);
            int[] k = new int[3];
            for (Toplam.Topshiriq t : s.tasks) k[Arrays.asList("misol", "masala", "geo").indexOf(t.type)]++;
            boolean mix = s.level == Toplam.OSON ? k[0] == 2 && k[1] == 2 && k[2] == 1
                : s.level == Toplam.ORTA ? k[0] == 4 && k[1] == 4 && k[2] == 2
                : k[0] >= 1 && k[1] >= 2 && k[2] >= 1;
            if (!mix) err.add(id + ": misol/masala/geo " + k[0] + "/" + k[1] + "/" + k[2]);
            if (full) {
                int want = s.id <= 20 ? Toplam.OSON : s.id <= 60 ? Toplam.ORTA : Toplam.QIYIN;
                if (s.id < 1 || s.id > 100 || s.level != want) err.add(id + ": id/level " + Toplam.DARAJA[s.level]);
            }
            for (int i = 0; i < s.tasks.size(); i++) {
                Toplam.Topshiriq t = s.tasks.get(i);
                String at = id + "." + (i + 1) + ": ";
                BigInteger[] a = Kasr.parse(t.answer);
                if (a == null) err.add(at + "answer '" + t.answer + "' is not in the answer grammar");
                else if (!Kasr.clean(t.answer).equals(t.answer)) err.add(at + "answer '" + t.answer + "' cannot be typed on the keypad"); // leading 0, > 15 chars
                try {
                    BigInteger[] c = eval(t.calc);
                    if (a != null && !Arrays.equals(a, c)) err.add(at + "calc " + t.calc + " = " + c[0] + "/" + c[1] + ", answer " + t.answer);
                } catch (RuntimeException e) {
                    err.add(at + "calc: " + e.getMessage());
                }
                if (t.text.length() > 320) err.add(at + "text " + t.text.length() + " > 320");
                if (t.hint.length() > 300) err.add(at + "hint " + t.hint.length() + " > 300");
                if (!texts.add(t.text)) err.add(at + "same text as another task");
                if (a != null && t.answer.replaceAll("\\D", "").length() >= 2) {
                    List<String> inText = numbers(t.text);
                    for (String n : numbers(t.hint)) {
                        boolean given = false;
                        for (String q : inText) given |= Kasr.same(q, n);
                        if (Kasr.same(n, t.answer) && !given) err.add(at + "hint says the answer (" + n + ")");
                    }
                }
                for (String f : t.figs) {
                    try {
                        double[] p = Toplam.points(f);
                        String[] l = Toplam.labels(f);
                        int n = p.length / 2;
                        if (n < 3) err.add(at + "figure needs 3+ points");
                        for (int j = 0; j < n; j++) {
                            double dx = Math.abs(p[2 * ((j + 1) % n)] - p[2 * j]), dy = Math.abs(p[2 * ((j + 1) % n) + 1] - p[2 * j + 1]);
                            java.util.regex.Matcher m = java.util.regex.Pattern.compile("^(\\d+(?:[.,]\\d+)?)").matcher(l[j]);
                            if ((dx == 0 || dy == 0) && m.find() && Double.parseDouble(m.group(1).replace(',', '.')) != dx + dy)
                                err.add(at + "label '" + l[j] + "' on an edge of length " + (dx + dy));
                        }
                    } catch (IllegalArgumentException e) {
                        err.add(at + "figure: " + e.getMessage());
                    }
                }
            }
        }
        if (full && (sets.size() != 100 || ids.size() != 100)) err.add("sets: " + sets.size() + ", expected 100 with ids 1..100");
        return err;
    }

    static List<Toplam> read(String file) throws IOException {
        return Toplam.parse(Files.newBufferedReader(Paths.get(file), StandardCharsets.UTF_8));
    }

    /** The file without answers, calcs and comments (and without hints unless asked): what a blind solver sees. */
    static void strip(String file, boolean hints) throws IOException {
        for (String l : Files.readAllLines(Paths.get(file), StandardCharsets.UTF_8))
            if (!l.startsWith("= ") && !l.startsWith("~ ") && !l.startsWith("//") && (hints || !l.startsWith("! ")))
                System.out.println(l);
    }

    /** Solver lines "<id>.<n> <answer>" (or "? why" / "! why") against the file's answers; prints every difference. */
    static void blind(String file, String[] answerFiles) throws IOException {
        Map<String, String> db = new LinkedHashMap<>();
        for (Toplam s : read(file))
            for (int i = 0; i < s.tasks.size(); i++) db.put(s.id + "." + (i + 1), s.tasks.get(i).answer);
        Set<String> seen = new HashSet<>();
        int bad = 0;
        for (String f : answerFiles)
            for (String l : Files.readAllLines(Paths.get(f), StandardCharsets.UTF_8)) {
                l = l.trim();
                if (l.isEmpty()) continue;
                int sp = l.indexOf(' ');
                String key = sp < 0 ? l : l.substring(0, sp), ans = sp < 0 ? "" : l.substring(sp + 1).trim();
                if (!db.containsKey(key)) { System.out.println("unknown: " + l); bad++; continue; }
                if (ans.startsWith("!")) { System.out.println("hint " + key + " " + ans); bad++; continue; }
                seen.add(key);
                if (ans.startsWith("?")) { System.out.println("unclear " + key + " " + ans + " (db " + db.get(key) + ")"); bad++; continue; }
                String norm = ans.replace('.', ',');
                if (norm.matches("\\d{1,3}( \\d{3})+(,\\d+)?")) norm = norm.replace(" ", "");
                if (!Kasr.same(norm, db.get(key))) { System.out.println("differs " + key + " solver " + ans + " db " + db.get(key)); bad++; }
            }
        for (String key : db.keySet()) if (!seen.contains(key)) { System.out.println("missing " + key); bad++; }
        System.out.println("blind: " + bad + " to look at, " + db.size() + " tasks");
    }

    public static void main(String[] args) throws Exception {
        if (args.length > 1 && args[0].equals("strip")) { strip(args[1], args.length > 2 && args[2].equals("hints")); return; }
        if (args.length > 1 && args[0].equals("blind")) { blind(args[1], Arrays.copyOfRange(args, 2, args.length)); return; }
        if (args.length > 1 && args[0].equals("check")) {
            List<String> e = errors(read(args[1]), false);
            for (String x : e) System.out.println(x);
            System.out.println(e.isEmpty() ? "check: OK" : "check: " + e.size() + " errors");
            if (!e.isEmpty()) System.exit(1);
            return;
        }
        namozYear();
        uzText();
        fon();
        vaqt();
        kasr();
        toplam();
        if (Files.exists(Paths.get("res/raw/masala.txt"))) {
            List<String> e = errors(read("res/raw/masala.txt"), true);
            if (!e.isEmpty()) throw new AssertionError("res/raw/masala.txt:\n" + String.join("\n", e));
        }
        System.out.println("Check: OK");
    }
}
