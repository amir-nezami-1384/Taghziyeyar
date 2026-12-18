package ir.caloriyab.reminders;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Re-creates all alarms after reboot and other events that make AlarmManager forget or mis-time them. */
public class ReminderRestoreReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null || intent.getAction() == null) return;
        String a = intent.getAction();
        boolean boot = Intent.ACTION_BOOT_COMPLETED.equals(a);
        if (boot
                || Intent.ACTION_MY_PACKAGE_REPLACED.equals(a)
                || Intent.ACTION_TIME_CHANGED.equals(a)
                || Intent.ACTION_TIMEZONE_CHANGED.equals(a)
                || "android.app.action.SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED".equals(a)) {
            ReminderNotifier.ensureChannels(context);
            ReminderScheduler.rescheduleAll(context, boot);
        }
    }
}
