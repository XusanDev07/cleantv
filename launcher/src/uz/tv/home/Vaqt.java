package uz.tv.home;

/** Screen time from UsageEvents (pure, so test/Check.java can run it). */
public final class Vaqt {
    private Vaqt() {}

    /** UsageEvents.Event types. */
    public static final int RESUMED = 1, PAUSED = 2, STOPPED = 23, SHUTDOWN = 26, STARTUP = 27;

    /** Ms on screen in [from, now]. t/type: one app's events plus device SHUTDOWN/STARTUP, in time order. */
    public static long used(long[] t, int[] type, int n, long from, long now) {
        long sum = 0, start = -1;
        for (int i = 0; i < n; i++) {
            if (type[i] == RESUMED) start = Math.max(t[i], from); // resume without a pause: that pause was lost, drop the gap
            else if (type[i] == SHUTDOWN || type[i] == STARTUP) start = -1; // power cut while open: unknown, not counted
            else if (type[i] == PAUSED && start >= 0) { // STOPPED is ignored: it can come after the next activity's RESUMED
                sum += Math.max(0, t[i] - start);
                start = -1;
            }
        }
        return start >= 0 ? sum + now - start : sum;
    }

    /** Bonus after earning add ms: time already used past the allowance is forgiven, so the new minutes count from now. */
    public static long bonusAfterEarn(long bonus, long used, long limit, long add) {
        return Math.max(bonus, used - limit) + add;
    }
}
