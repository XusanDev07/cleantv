package uz.tv.home;

import java.math.BigInteger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Answers as exact fractions: 123, 12,75, 7/4, 1 3/4 (pure, so test/Check.java can run it). */
public final class Kasr {
    private Kasr() {}

    static final int MAX = 15;
    private static final Pattern FULL = Pattern.compile("(\\d+)|(\\d+),(\\d+)|(\\d+)/(\\d+)|(\\d+) (\\d+)/(\\d+)");
    /** What may stand in the field while typing: a prefix of FULL. */
    private static final Pattern PREFIX = Pattern.compile("\\d*|\\d+,\\d*|\\d+/\\d*|\\d+ \\d*|\\d+ \\d+/\\d*");

    /** {numerator, denominator} in lowest terms, denominator > 0; null if s is not an answer. */
    public static BigInteger[] parse(String s) {
        Matcher m = FULL.matcher(s);
        if (!m.matches()) return null;
        BigInteger p, q;
        if (m.group(1) != null) {
            p = new BigInteger(m.group(1));
            q = BigInteger.ONE;
        } else if (m.group(2) != null) {
            q = BigInteger.TEN.pow(m.group(3).length());
            p = new BigInteger(m.group(2)).multiply(q).add(new BigInteger(m.group(3)));
        } else if (m.group(4) != null) {
            p = new BigInteger(m.group(4));
            q = new BigInteger(m.group(5));
        } else {
            q = new BigInteger(m.group(8));
            p = new BigInteger(m.group(6)).multiply(q).add(new BigInteger(m.group(7)));
        }
        if (q.signum() == 0) return null;
        BigInteger g = p.gcd(q);
        return new BigInteger[]{p.divide(g), q.divide(g)};
    }

    /** Both are answers with the same value. */
    public static boolean same(String a, String b) {
        BigInteger[] x = parse(a), y = parse(b);
        return x != null && y != null && x[0].equals(y[0]) && x[1].equals(y[1]);
    }

    /** cur after key ('0'..'9', ',', '/', ' ' = mixed number, '<' = backspace); cur itself if the key is not allowed. */
    public static String type(String cur, char key) {
        if (key == '<') return cur.isEmpty() ? cur : cur.substring(0, cur.length() - 1);
        if (cur.equals("0") && key >= '0' && key <= '9') return String.valueOf(key);
        String next = cur + key;
        return next.length() <= MAX && PREFIX.matcher(next).matches() ? next : cur;
    }

    /** s typed again key by key: whatever the keys could not have produced is dropped (saved answers come back through this). */
    public static String clean(String s) {
        String v = "";
        for (char c : s.toCharArray()) v = type(v, c);
        return v;
    }

    /** "1234567,5" -> "1 234 567,5": digits before the comma in threes; anything else unchanged. */
    public static String group(String s) {
        if (!s.matches("\\d+(,\\d*)?")) return s;
        int c = s.indexOf(',');
        String w = c < 0 ? s : s.substring(0, c);
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < w.length(); i++) {
            if (i > 0 && (w.length() - i) % 3 == 0) b.append(' ');
            b.append(w.charAt(i));
        }
        return c < 0 ? b.toString() : b + s.substring(c);
    }
}
