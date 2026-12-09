import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.LocalDate;
import java.util.List;
import java.util.Arrays;
import uz.tv.home.Fon;
import uz.tv.home.Kasr;
import uz.tv.home.Namoz;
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
    }

    public static void main(String[] args) throws Exception {
        namozYear();
        uzText();
        fon();
        vaqt();
        kasr();
        System.out.println("Check: OK");
    }
}
