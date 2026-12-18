package ir.caloriyab.reminders;

import java.util.Calendar;
import java.util.TimeZone;

/**
 * Pure date maths (no Android classes) so it can be unit-tested on the JVM.
 * Computes the next moment a reminder should fire.
 */
public final class ReminderTime {
    public static final int ONCE = 0;
    public static final int DAILY = 1;
    public static final int WEEKLY = 2;

    private ReminderTime() {}

    /** Local date as yyyy-MM-dd (zero padded) in the given zone. */
    public static String dateKey(long ms, TimeZone tz) {
        Calendar c = Calendar.getInstance(tz);
        c.setTimeInMillis(ms);
        return String.format(java.util.Locale.US, "%04d-%02d-%02d",
                c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH));
    }

    /**
     * @param type      ONCE, DAILY or WEEKLY
     * @param hour      0-23 (DAILY/WEEKLY)
     * @param minute    0-59 (DAILY/WEEKLY)
     * @param daysMask  WEEKLY: bit (isoDay-1) set for each day, ISO 1=Monday ... 7=Sunday
     * @param atMs      ONCE: epoch millis
     * @param skipDate  yyyy-MM-dd whose occurrence must be skipped, or null/empty
     * @param afterMs   only moments strictly after this are returned
     * @return epoch millis of the next trigger, or -1 when there is none
     */
    public static long next(int type, int hour, int minute, int daysMask, long atMs,
                            String skipDate, long afterMs, TimeZone tz) {
        boolean hasSkip = skipDate != null && skipDate.length() > 0;
        if (type == ONCE) {
            if (atMs <= afterMs) return -1;
            if (hasSkip && skipDate.equals(dateKey(atMs, tz))) return -1;
            return atMs;
        }
        if (type == WEEKLY && (daysMask & 0x7F) == 0) return -1;

        Calendar base = Calendar.getInstance(tz);
        base.setTimeInMillis(afterMs);
        base.set(Calendar.HOUR_OF_DAY, hour);
        base.set(Calendar.MINUTE, minute);
        base.set(Calendar.SECOND, 0);
        base.set(Calendar.MILLISECOND, 0);

        // 7 days covers every weekly pattern; margin for the skipped day and the "already passed today" case.
        for (int i = 0; i < 15; i++) {
            Calendar d = (Calendar) base.clone();
            d.add(Calendar.DAY_OF_MONTH, i);
            long t = d.getTimeInMillis();
            if (t <= afterMs) continue;
            if (type == WEEKLY) {
                int iso = (d.get(Calendar.DAY_OF_WEEK) + 5) % 7 + 1; // Sun(1)->7, Mon(2)->1
                if ((daysMask & (1 << (iso - 1))) == 0) continue;
            }
            if (hasSkip && skipDate.equals(dateKey(t, tz))) continue;
            return t;
        }
        return -1;
    }
}
