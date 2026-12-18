package ir.caloriyab.reminders;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.os.Build;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;

/** Notification channels and posting. Safe to call from a BroadcastReceiver (no WebView needed). */
public final class ReminderNotifier {
    public static final String CH_WATER = "water_reminders";
    public static final String CH_GENERAL = "general_reminders";
    /** Channel id used by the previous Capacitor LocalNotifications implementation. */
    private static final String LEGACY_CH_WATER = "water";

    public static final String EXTRA_TARGET = "kaloriyab.target";
    public static final String EXTRA_REMINDER_ID = "kaloriyab.reminderId";

    private ReminderNotifier() {}

    public static void ensureChannels(Context ctx) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return;
        NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;

        NotificationChannel water = new NotificationChannel(CH_WATER, "یادآوری نوشیدن آب", NotificationManager.IMPORTANCE_HIGH);
        water.setDescription("یادآوری روزانه برای نوشیدن آب");
        water.enableVibration(true);
        water.setShowBadge(true);
        nm.createNotificationChannel(water);

        NotificationChannel general = new NotificationChannel(CH_GENERAL, "یادآوری‌ها", NotificationManager.IMPORTANCE_DEFAULT);
        general.setDescription("یادآوری‌های کالری‌یاب");
        nm.createNotificationChannel(general);

        try {
            nm.deleteNotificationChannel(LEGACY_CH_WATER);
        } catch (Exception ignored) {
        }
    }

    public static boolean channelBlocked(Context ctx, String channelId) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false;
        NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return false;
        NotificationChannel ch = nm.getNotificationChannel(channelId);
        return ch != null && ch.getImportance() == NotificationManager.IMPORTANCE_NONE;
    }

    /** PendingIntent that brings the app to the front and tells it which section to open. */
    public static PendingIntent contentIntent(Context ctx, Reminder r) {
        Intent launch = ctx.getPackageManager().getLaunchIntentForPackage(ctx.getPackageName());
        if (launch == null) launch = new Intent();
        launch.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        launch.putExtra(EXTRA_TARGET, r.target);
        launch.putExtra(EXTRA_REMINDER_ID, r.id);
        return PendingIntent.getActivity(ctx, r.id, launch, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    public static void show(Context ctx, Reminder r) {
        ensureChannels(ctx);
        String channel = CH_WATER.equals(r.channel) ? CH_WATER : CH_GENERAL;
        NotificationCompat.Builder b = new NotificationCompat.Builder(ctx, channel)
                .setSmallIcon(R.drawable.ic_stat_reminder)
                .setContentTitle(r.title)
                .setContentText(r.body)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(r.body))
                .setColor(Color.parseColor("#2F9BD8"))
                .setCategory(NotificationCompat.CATEGORY_REMINDER)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(contentIntent(ctx, r));
        try {
            // Same id per reminder: a new daily notification replaces yesterday's unread one instead of stacking.
            NotificationManagerCompat.from(ctx).notify(r.id, b.build());
        } catch (SecurityException ignored) {
            // POST_NOTIFICATIONS not granted
        }
    }
}
