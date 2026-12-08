import java.nio.file.*;
import java.time.LocalDate;
import java.util.List;
import uz.tv.home.Namoz;
import uz.tv.home.Uz;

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

    public static void main(String[] args) throws Exception {
        namozYear();
        uzText();
        System.out.println("Check: OK");
    }
}
