package uz.tv.home;

import java.time.LocalDate;
import java.time.chrono.HijrahDate;
import java.time.temporal.ChronoField;

/** Uzbek (Latin) texts: date line with Hijri date, next-prayer line. */
public final class Uz {
    private Uz() {}

    public static final String[] NAMES = {"Bomdod", "Quyosh", "Peshin", "Asr", "Shom", "Xufton"};
    private static final String[] MONTHS = {"yanvar", "fevral", "mart", "aprel", "may", "iyun",
        "iyul", "avgust", "sentyabr", "oktyabr", "noyabr", "dekabr"};
    private static final String[] DAYS = {"Dushanba", "Seshanba", "Chorshanba", "Payshanba",
        "Juma", "Shanba", "Yakshanba"};
    private static final String[] HIJRI = {"Muharram", "Safar", "Rabiul avval", "Rabius soniy",
        "Jumadul avval", "Jumadis soniy", "Rajab", "Shaʼbon", "Ramazon", "Shavvol",
        "Zulqaʼda", "Zulhijja"};

    public static String hhmm(int min) {
        return String.format("%02d:%02d", min / 60, min % 60);
    }

    public static String dateLine(LocalDate d) {
        HijrahDate h = HijrahDate.from(d);
        return DAYS[d.getDayOfWeek().getValue() - 1] + ", " + d.getDayOfMonth() + "-"
            + MONTHS[d.getMonthValue() - 1] + " · " + h.get(ChronoField.DAY_OF_MONTH) + " "
            + HIJRI[h.get(ChronoField.MONTH_OF_YEAR) - 1];
    }

    public static String nextLine(int nowMin, int[] today, int[] tomorrow) {
        int i = 0;
        while (i < today.length && today[i] <= nowMin) i++;
        int t = i < today.length ? today[i] : tomorrow[0] + 1440;
        if (i == today.length) i = 0;
        int left = t - nowMin, h = left / 60, m = left % 60;
        String rest = h == 0 ? m + " daqiqadan keyin"
            : m == 0 ? h + " soatdan keyin" : h + " soat " + m + " daqiqadan keyin";
        return NAMES[i] + " " + hhmm(t % 1440) + " - " + rest;
    }
}
