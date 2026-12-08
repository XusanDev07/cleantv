import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.LocalDate;
import java.util.List;
import java.util.Arrays;
import uz.tv.home.Fon;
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

    public static void main(String[] args) throws Exception {
        namozYear();
        uzText();
        fon();
        System.out.println("Check: OK");
    }
}
