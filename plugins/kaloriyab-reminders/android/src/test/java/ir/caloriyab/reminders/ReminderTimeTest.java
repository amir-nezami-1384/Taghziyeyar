package ir.caloriyab.reminders;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import java.util.Calendar;
import java.util.TimeZone;

public class ReminderTimeTest {
    private static final TimeZone TEHRAN = TimeZone.getTimeZone("Asia/Tehran");
    private static final TimeZone NY = TimeZone.getTimeZone("America/New_York");
    private static final int D = ReminderTime.DAILY, W = ReminderTime.WEEKLY, O = ReminderTime.ONCE;

    private static long ms(TimeZone tz, int y, int mo, int d, int h, int mi) {
        Calendar c = Calendar.getInstance(tz);
        c.clear();
        c.set(y, mo - 1, d, h, mi, 0);
        return c.getTimeInMillis();
    }

    private static int mask(int... isoDays) {
        int m = 0;
        for (int d : isoDays) m |= 1 << (d - 1);
        return m;
    }

    @Test public void dailyLaterToday() {
        long now = ms(TEHRAN, 2026, 12, 18, 9, 0);
        assertEquals(ms(TEHRAN, 2026, 12, 18, 10, 0), ReminderTime.next(D, 10, 0, 0, 0, "", now, TEHRAN));
    }

    @Test public void dailyAlreadyPassedGoesTomorrow() {
        long now = ms(TEHRAN, 2026, 12, 18, 10, 0); // exactly now => strictly after => tomorrow
        assertEquals(ms(TEHRAN, 2026, 12, 19, 10, 0), ReminderTime.next(D, 10, 0, 0, 0, "", now, TEHRAN));
    }

    @Test public void dailyAcrossMonthAndYear() {
        long now = ms(TEHRAN, 2026, 12, 31, 21, 0);
        assertEquals(ms(TEHRAN, 2027, 1, 1, 20, 0), ReminderTime.next(D, 20, 0, 0, 0, "", now, TEHRAN));
    }

    @Test public void dailySkipTodayMovesToTomorrow() {
        long now = ms(TEHRAN, 2026, 12, 18, 9, 0);
        assertEquals(ms(TEHRAN, 2026, 12, 19, 10, 0), ReminderTime.next(D, 10, 0, 0, 0, "2026-12-18", now, TEHRAN));
    }

    @Test public void dailyStaleSkipIsIgnored() {
        long now = ms(TEHRAN, 2026, 12, 18, 9, 0);
        assertEquals(ms(TEHRAN, 2026, 12, 18, 10, 0), ReminderTime.next(D, 10, 0, 0, 0, "2026-12-17", now, TEHRAN));
    }

    @Test public void weeklyPicksNextSelectedDay() {
        // 2026-12-18 is a Friday (ISO 5). Mon+Wed => Monday 2026-12-21
        long now = ms(TEHRAN, 2026, 12, 18, 12, 0);
        assertEquals(ms(TEHRAN, 2026, 12, 21, 8, 30), ReminderTime.next(W, 8, 30, mask(1, 3), 0, "", now, TEHRAN));
    }

    @Test public void weeklyTodayStillAhead() {
        long now = ms(TEHRAN, 2026, 12, 18, 7, 0); // Friday
        assertEquals(ms(TEHRAN, 2026, 12, 18, 8, 30), ReminderTime.next(W, 8, 30, mask(5), 0, "", now, TEHRAN));
    }

    @Test public void weeklySameDayPassedGoesNextWeek() {
        long now = ms(TEHRAN, 2026, 12, 18, 9, 0); // Friday, passed
        assertEquals(ms(TEHRAN, 2026, 12, 25, 8, 30), ReminderTime.next(W, 8, 30, mask(5), 0, "", now, TEHRAN));
    }

    @Test public void weeklySundayIsIso7() {
        long now = ms(TEHRAN, 2026, 12, 18, 9, 0); // Friday => Sunday 2026-12-20
        assertEquals(ms(TEHRAN, 2026, 12, 20, 9, 0), ReminderTime.next(W, 9, 0, mask(7), 0, "", now, TEHRAN));
    }

    @Test public void weeklyEmptyMaskIsNever() {
        assertEquals(-1, ReminderTime.next(W, 9, 0, 0, 0, "", 0, TEHRAN));
    }

    @Test public void onceFuturePastAndSkipped() {
        long at = ms(TEHRAN, 2027, 3, 1, 14, 0);
        assertEquals(at, ReminderTime.next(O, 0, 0, 0, at, "", at - 1, TEHRAN));
        assertEquals(-1, ReminderTime.next(O, 0, 0, 0, at, "", at, TEHRAN));
        assertEquals(-1, ReminderTime.next(O, 0, 0, 0, at, "2027-03-01", at - 1000, TEHRAN));
    }

    @Test public void dstSpringForwardKeepsWallClockTime() {
        // US DST starts 2027-03-14 02:00. A daily 09:00 reminder must stay at 09:00 local before and after.
        long now = ms(NY, 2027, 3, 13, 10, 0);
        assertEquals(ms(NY, 2027, 3, 14, 9, 0), ReminderTime.next(D, 9, 0, 0, 0, "", now, NY));
        long after = ms(NY, 2027, 3, 14, 9, 0);
        assertEquals(ms(NY, 2027, 3, 15, 9, 0), ReminderTime.next(D, 9, 0, 0, 0, "", after, NY));
    }

    @Test public void firedEarlyDoesNotDuplicate() {
        // receiver passes max(now, triggeredFor): even if delivered 2s early, next is tomorrow, not the same slot
        long slot = ms(TEHRAN, 2026, 12, 18, 10, 0);
        assertEquals(ms(TEHRAN, 2026, 12, 19, 10, 0), ReminderTime.next(D, 10, 0, 0, 0, "", Math.max(slot - 2000, slot), TEHRAN));
    }

    @Test public void dateKeyIsZeroPadded() {
        assertEquals("2026-01-05", ReminderTime.dateKey(ms(TEHRAN, 2026, 1, 5, 23, 59), TEHRAN));
    }
}
