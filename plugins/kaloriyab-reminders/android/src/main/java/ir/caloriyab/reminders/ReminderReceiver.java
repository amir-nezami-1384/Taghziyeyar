package ir.caloriyab.reminders;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import java.util.TimeZone;

/** Invoked by AlarmManager (even when the app is closed): shows the notification and arms the next occurrence. */
public class ReminderReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null || !ReminderScheduler.ACTION_FIRE.equals(intent.getAction())) return;
        int id = intent.getIntExtra(ReminderScheduler.EXTRA_ID, Integer.MIN_VALUE);
        if (id == Integer.MIN_VALUE) return;
        long triggeredFor = intent.getLongExtra(ReminderScheduler.EXTRA_TRIGGER, 0L);

        Reminder r = ReminderStore.get(context, id);
        if (r == null) return;

        long now = System.currentTimeMillis();
        boolean skipped = r.skipDate != null && r.skipDate.length() > 0
                && r.skipDate.equals(ReminderTime.dateKey(now, TimeZone.getDefault()));
        if (r.enabled && !skipped) {
            ReminderNotifier.show(context, r);
        }

        if (r.type == ReminderTime.ONCE) {
            ReminderStore.remove(context, id);
        } else {
            // never compute "next" from a moment earlier than the one that just fired (early delivery => duplicate)
            ReminderScheduler.schedule(context, r, Math.max(now, triggeredFor));
        }
    }
}
