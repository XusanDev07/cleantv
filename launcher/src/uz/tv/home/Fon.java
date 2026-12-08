package uz.tv.home;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Background-image folder helpers. Pure Java: never throws on bad folders or files. */
public final class Fon {
    private Fon() {}

    public static List<File> list(File dir) {
        List<File> out = new ArrayList<>();
        File[] all = dir == null ? null : dir.listFiles();
        if (all == null) return out;
        for (File f : all) {
            String n = f.getName().toLowerCase(Locale.ROOT);
            if (f.isFile() && (n.endsWith(".jpg") || n.endsWith(".jpeg") || n.endsWith(".png") || n.endsWith(".webp")))
                out.add(f);
        }
        out.sort((a, b) -> a.getName().compareTo(b.getName()));
        return out;
    }

    /** {title, author} from the sibling .txt, or null if missing/empty/unreadable. */
    public static String[] caption(File img) {
        String n = img.getName();
        int dot = n.lastIndexOf('.');
        File txt = new File(img.getParentFile(), (dot > 0 ? n.substring(0, dot) : n) + ".txt");
        if (txt.length() > 4096) return null; // a caption is two short lines
        try {
            List<String> got = new ArrayList<>();
            for (String raw : Files.readAllLines(txt.toPath(), StandardCharsets.UTF_8)) {
                String line = raw.replace("\uFEFF", "").trim();
                if (!line.isEmpty()) got.add(line);
                if (got.size() == 2) break;
            }
            if (got.isEmpty()) return null;
            return new String[]{got.get(0), got.size() > 1 ? got.get(1) : ""};
        } catch (IOException e) {
            return null;
        }
    }

    /** Largest power of two s with w/s >= tw and h/s >= th; at least 1. */
    public static int sampleSize(int w, int h, int tw, int th) {
        if (w <= 0 || h <= 0 || tw <= 0 || th <= 0) return 1;
        int s = 1;
        while (w / (s * 2) >= tw && h / (s * 2) >= th) s *= 2;
        return s;
    }
}
