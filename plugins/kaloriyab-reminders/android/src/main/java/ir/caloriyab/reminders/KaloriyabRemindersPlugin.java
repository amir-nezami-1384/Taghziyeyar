package ir.caloriyab.reminders;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;

import androidx.core.app.NotificationManagerCompat;

import com.getcapacitor.JSArray;
import com.getcapacitor.JSObject;
import com.getcapacitor.PermissionState;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;
import com.getcapacitor.annotation.Permission;
import com.getcapacitor.annotation.PermissionCallback;

import org.json.JSONException;

import java.util.TimeZone;

/**
 * JS API (Capacitor.registerPlugin('KaloriyabReminders')):
 *   schedule({reminders:[{id,type:'once'|'daily'|'weekly',hour,minute,weekdays:[1..7],at,title,body,target,channel}]})
 *   cancel({ids:[...]}) / cancelAll() / getAll()
 *   setSkipToday({ids:[...], skip:boolean})
 *   getStatus() / requestNotificationPermission() / openExactAlarmSettings() / openNotificationSettings()
 *   scheduleTest({seconds})
 *   consumeLaunchTarget()   + listener 'reminderTapped' {target,id}
 * All triggering is done natively by AlarmManager; JS is only used to define reminders.
 */
@CapacitorPlugin(
        name = "KaloriyabReminders",
        permissions = {
                @Permission(alias = "notifications", strings = {Manifest.permission.POST_NOTIFICATIONS})
        })
public class KaloriyabRemindersPlugin extends Plugin {
    private static final int TEST_ID = 9001;

    private String pendingTarget = null;
    private int pendingId = 0;

    @Override
    public void load() {
        Context ctx = getContext();
        ReminderNotifier.ensureChannels(ctx);
        captureLaunchIntent(getActivity() != null ? getActivity().getIntent() : null, false);
        // Self-heal (e.g. restored from backup, or alarms cleared by a force-stop). Not what makes reminders fire.
        ReminderScheduler.rescheduleAll(ctx, false);
    }

    @Override
    protected void handleOnNewIntent(Intent intent) {
        super.handleOnNewIntent(intent);
        captureLaunchIntent(intent, true);
    }

    private void captureLaunchIntent(Intent intent, boolean emit) {
        if (intent == null || !intent.hasExtra(ReminderNotifier.EXTRA_TARGET)) return;
        String target = intent.getStringExtra(ReminderNotifier.EXTRA_TARGET);
        int id = intent.getIntExtra(ReminderNotifier.EXTRA_REMINDER_ID, 0);
        // consume so a re-delivered intent (rotation, recreate) does not navigate again
        intent.removeExtra(ReminderNotifier.EXTRA_TARGET);
        intent.removeExtra(ReminderNotifier.EXTRA_REMINDER_ID);
        if (emit) {
            JSObject o = new JSObject();
            o.put("target", target == null ? "" : target);
            o.put("id", id);
            notifyListeners("reminderTapped", o, true);
        } else {
            pendingTarget = target == null ? "" : target;
            pendingId = id;
        }
    }

    @PluginMethod
    public void consumeLaunchTarget(PluginCall call) {
        JSObject o = new JSObject();
        o.put("target", pendingTarget == null ? "" : pendingTarget);
        o.put("id", pendingId);
        pendingTarget = null;
        pendingId = 0;
        call.resolve(o);
    }

    // ---------------------------------------------------------------- scheduling

    @PluginMethod
    public void schedule(PluginCall call) {
        JSArray arr = call.getArray("reminders");
        if (arr == null) {
            call.reject("reminders is required");
            return;
        }
        Context ctx = getContext();
        long now = System.currentTimeMillis();
        try {
            for (int i = 0; i < arr.length(); i++) {
                JSObject o = JSObject.fromJSONObject(arr.getJSONObject(i));
                Reminder r = parse(o);
                if (r == null) {
                    call.reject("invalid reminder at index " + i);
                    return;
                }
                if (r.type == ReminderTime.ONCE && r.at <= now) {
                    call.reject("reminder " + r.id + " is in the past");
                    return;
                }
                Reminder old = ReminderStore.get(ctx, r.id);
                if (old != null) r.skipDate = old.skipDate; // keep "skip today" across re-definitions
                ReminderStore.put(ctx, r);
                ReminderScheduler.schedule(ctx, r, now);
            }
        } catch (JSONException e) {
            call.reject("invalid reminders: " + e.getMessage());
            return;
        }
        call.resolve();
    }

    private Reminder parse(JSObject o) {
        Reminder r = new Reminder();
        Integer id = o.getInteger("id");
        if (id == null) return null;
        r.id = id;
        String type = o.getString("type", "daily");
        if ("once".equals(type)) r.type = ReminderTime.ONCE;
        else if ("weekly".equals(type)) r.type = ReminderTime.WEEKLY;
        else if ("daily".equals(type)) r.type = ReminderTime.DAILY;
        else return null;

        if (r.type == ReminderTime.ONCE) {
            r.at = (long) o.optDouble("at", 0);
            if (r.at <= 0) return null;
        } else {
            r.hour = o.getInteger("hour", -1);
            r.minute = o.getInteger("minute", -1);
            if (r.hour < 0 || r.hour > 23 || r.minute < 0 || r.minute > 59) return null;
        }
        if (r.type == ReminderTime.WEEKLY) {
            org.json.JSONArray days = o.optJSONArray("weekdays");
            if (days == null) return null;
            for (int i = 0; i < days.length(); i++) {
                int d = days.optInt(i, 0);
                if (d >= 1 && d <= 7) r.daysMask |= 1 << (d - 1);
            }
            if (r.daysMask == 0) return null;
        }
        r.title = o.getString("title", "");
        r.body = o.getString("body", "");
        r.target = o.getString("target", "");
        r.channel = ReminderNotifier.CH_WATER.equals(o.getString("channel", "")) ? ReminderNotifier.CH_WATER : ReminderNotifier.CH_GENERAL;
        r.enabled = o.getBoolean("enabled", true);
        return r;
    }

    @PluginMethod
    public void cancel(PluginCall call) {
        JSArray ids = call.getArray("ids");
        if (ids == null) {
            call.reject("ids is required");
            return;
        }
        Context ctx = getContext();
        for (int i = 0; i < ids.length(); i++) {
            int id = ids.optInt(i, Integer.MIN_VALUE);
            if (id == Integer.MIN_VALUE) continue;
            ReminderScheduler.cancelAlarm(ctx, id);
            ReminderStore.remove(ctx, id);
            NotificationManagerCompat.from(ctx).cancel(id);
        }
        call.resolve();
    }

    @PluginMethod
    public void cancelAll(PluginCall call) {
        Context ctx = getContext();
        for (Reminder r : ReminderStore.all(ctx)) {
            ReminderScheduler.cancelAlarm(ctx, r.id);
            NotificationManagerCompat.from(ctx).cancel(r.id);
        }
        ReminderStore.clear(ctx);
        call.resolve();
    }

    @PluginMethod
    public void getAll(PluginCall call) {
        Context ctx = getContext();
        long now = System.currentTimeMillis();
        JSArray out = new JSArray();
        for (Reminder r : ReminderStore.all(ctx)) {
            JSObject o = new JSObject();
            o.put("id", r.id);
            o.put("type", r.type == ReminderTime.ONCE ? "once" : r.type == ReminderTime.WEEKLY ? "weekly" : "daily");
            o.put("enabled", r.enabled);
            o.put("title", r.title);
            o.put("body", r.body);
            o.put("target", r.target);
            o.put("skipDate", r.skipDate);
            o.put("nextTrigger", r.enabled ? r.nextTrigger(now) : -1);
            out.put(o);
        }
        JSObject res = new JSObject();
        res.put("reminders", out);
        call.resolve(res);
    }

    /** Skip (or un-skip) the occurrence that falls on today's local date, e.g. once the daily water goal is reached. */
    @PluginMethod
    public void setSkipToday(PluginCall call) {
        JSArray ids = call.getArray("ids");
        if (ids == null) {
            call.reject("ids is required");
            return;
        }
        boolean skip = call.getBoolean("skip", true);
        Context ctx = getContext();
        long now = System.currentTimeMillis();
        String today = ReminderTime.dateKey(now, TimeZone.getDefault());
        for (int i = 0; i < ids.length(); i++) {
            Reminder r = ReminderStore.get(ctx, ids.optInt(i, Integer.MIN_VALUE));
            if (r == null) continue;
            r.skipDate = skip ? today : "";
            ReminderStore.put(ctx, r);
            ReminderScheduler.schedule(ctx, r, now);
        }
        call.resolve();
    }

    /** Real end-to-end test: goes through AlarmManager -> receiver -> notification, so the app may be closed meanwhile. */
    @PluginMethod
    public void scheduleTest(PluginCall call) {
        int seconds = Math.max(5, Math.min(600, call.getInt("seconds", 10)));
        Reminder r = new Reminder();
        r.id = TEST_ID;
        r.type = ReminderTime.ONCE;
        r.at = System.currentTimeMillis() + seconds * 1000L;
        r.title = call.getString("title", "کالری‌یاب");
        r.body = call.getString("body", "اعلان آزمایشی: یادآوری‌ها درست کار می‌کنند ✓");
        r.target = call.getString("target", "water");
        r.channel = ReminderNotifier.CH_WATER;
        ReminderStore.put(getContext(), r);
        ReminderScheduler.schedule(getContext(), r);
        JSObject o = new JSObject();
        o.put("at", r.at);
        call.resolve(o);
    }

    // ---------------------------------------------------------------- permissions

    private boolean notificationsAllowed() {
        return NotificationManagerCompat.from(getContext()).areNotificationsEnabled();
    }

    private JSObject status() {
        Context ctx = getContext();
        JSObject o = new JSObject();
        o.put("notifications", notificationsAllowed() ? "granted" : "denied");
        o.put("channelBlocked", ReminderNotifier.channelBlocked(ctx, ReminderNotifier.CH_WATER));
        o.put("exactAlarm", ReminderScheduler.canScheduleExact(ctx) ? "granted" : "denied");
        o.put("sdk", Build.VERSION.SDK_INT);
        return o;
    }

    @PluginMethod
    public void getStatus(PluginCall call) {
        call.resolve(status());
    }

    @PluginMethod
    public void requestNotificationPermission(PluginCall call) {
        if (Build.VERSION.SDK_INT >= 33 && getPermissionState("notifications") != PermissionState.GRANTED) {
            requestPermissionForAlias("notifications", call, "onNotificationPermission");
        } else {
            call.resolve(status());
        }
    }

    @PermissionCallback
    private void onNotificationPermission(PluginCall call) {
        call.resolve(status());
    }

    @PluginMethod
    public void openExactAlarmSettings(PluginCall call) {
        Context ctx = getContext();
        Intent i;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            i = new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:" + ctx.getPackageName()));
        } else {
            i = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + ctx.getPackageName()));
        }
        startSettings(call, i);
    }

    @PluginMethod
    public void openNotificationSettings(PluginCall call) {
        Context ctx = getContext();
        Intent i;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            i = new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, ctx.getPackageName());
        } else {
            i = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + ctx.getPackageName()));
        }
        startSettings(call, i);
    }

    private void startSettings(PluginCall call, Intent i) {
        try {
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            getContext().startActivity(i);
            call.resolve();
        } catch (Exception e) {
            call.reject("cannot open settings: " + e.getMessage());
        }
    }
}
