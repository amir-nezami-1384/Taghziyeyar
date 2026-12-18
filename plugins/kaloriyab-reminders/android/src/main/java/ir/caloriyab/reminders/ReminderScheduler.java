package ir.caloriyab.reminders;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;

import java.util.List;
import java.util.TimeZone;

/** All AlarmManager work. One alarm per reminder, re-armed after every fire. */
public final class ReminderScheduler {
    static final String ACTION_FIRE = "ir.caloriyab.reminders.FIRE";
    static final String EXTRA_ID = "id";
    static final String EXTRA_TRIGGER = "triggerAt";
    /** A one-time reminder that was missed (device off) is still delivered if it is at most this late. */
    static final long MISSED_ONCE_GRACE_MS = 12L * 60 * 60 * 1000;

    private ReminderScheduler() {}

    public static boolean canScheduleExact(Context ctx) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true;
        AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
        return am != null && am.canScheduleExactAlarms();
    }

    private static PendingIntent alarmIntent(Context ctx, int id, long triggerAt, int flags) {
        Intent i = new Intent(ctx, ReminderReceiver.class);
        i.setAction(ACTION_FIRE);
        i.setData(Uri.parse("kaloriyab://reminder/" + id));
        i.putExtra(EXTRA_ID, id);
        i.putExtra(EXTRA_TRIGGER, triggerAt);
        return PendingIntent.getBroadcast(ctx, id, i, flags | PendingIntent.FLAG_IMMUTABLE);
    }

    public static void cancelAlarm(Context ctx, int id) {
        AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
        PendingIntent pi = alarmIntent(ctx, id, 0, PendingIntent.FLAG_NO_CREATE);
        if (am != null && pi != null) {
            am.cancel(pi);
            pi.cancel();
        }
    }

    /** (Re)arms the next occurrence of {@code r}, or cancels its alarm when there is none. */
    public static void schedule(Context ctx, Reminder r) {
        schedule(ctx, r, System.currentTimeMillis());
    }

    public static void schedule(Context ctx, Reminder r, long after) {
        if (!r.enabled) {
            cancelAlarm(ctx, r.id);
            return;
        }
        long t = r.nextTrigger(after);
        if (t < 0) {
            cancelAlarm(ctx, r.id);
            return;
        }
        arm(ctx, r.id, t);
    }

    private static void arm(Context ctx, int id, long triggerAt) {
        AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        PendingIntent pi = alarmIntent(ctx, id, triggerAt, PendingIntent.FLAG_UPDATE_CURRENT);
        boolean exact = canScheduleExact(ctx);
        try {
            if (exact) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi);
            } else {
                // Exact-alarm access not granted: still deliver (may be a few minutes late in Doze).
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi);
            }
        } catch (SecurityException e) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi);
        }
    }

    /**
     * Rebuilds every alarm from the native store. Used after boot, app update, clock / time-zone change,
     * exact-alarm permission change, and as a self-healing step when the app starts.
     *
     * @param deliverMissed post one-time reminders that came due while the device was off
     */
    public static void rescheduleAll(Context ctx, boolean deliverMissed) {
        long now = System.currentTimeMillis();
        List<Reminder> list = ReminderStore.all(ctx);
        for (Reminder r : list) {
            if (!r.enabled) {
                cancelAlarm(ctx, r.id);
                continue;
            }
            if (r.type == ReminderTime.ONCE && r.at <= now) {
                if (deliverMissed && now - r.at <= MISSED_ONCE_GRACE_MS
                        && !r.skipDate.equals(ReminderTime.dateKey(r.at, TimeZone.getDefault()))) {
                    ReminderNotifier.show(ctx, r);
                }
                ReminderStore.remove(ctx, r.id);
                cancelAlarm(ctx, r.id);
                continue;
            }
            schedule(ctx, r, now);
        }
    }
}
