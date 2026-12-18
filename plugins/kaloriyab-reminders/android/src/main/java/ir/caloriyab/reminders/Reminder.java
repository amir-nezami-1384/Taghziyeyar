package ir.caloriyab.reminders;

import org.json.JSONException;
import org.json.JSONObject;

/** A persisted reminder definition. */
public final class Reminder {
    public int id;
    public int type = ReminderTime.DAILY;
    public int hour;
    public int minute;
    public int daysMask;          // WEEKLY: bit (isoDay-1)
    public long at;               // ONCE: epoch millis
    public String title = "";
    public String body = "";
    public String target = "";    // section of the app to open when tapped
    public String channel = ReminderNotifier.CH_GENERAL;
    public String skipDate = "";  // yyyy-MM-dd occurrence to skip (e.g. "today's goal already reached")
    public boolean enabled = true;

    public JSONObject toJson() {
        JSONObject o = new JSONObject();
        try {
            o.put("id", id);
            o.put("type", type);
            o.put("hour", hour);
            o.put("minute", minute);
            o.put("daysMask", daysMask);
            o.put("at", at);
            o.put("title", title);
            o.put("body", body);
            o.put("target", target);
            o.put("channel", channel);
            o.put("skipDate", skipDate);
            o.put("enabled", enabled);
        } catch (JSONException ignored) {
        }
        return o;
    }

    public static Reminder fromJson(JSONObject o) {
        Reminder r = new Reminder();
        r.id = o.optInt("id");
        r.type = o.optInt("type", ReminderTime.DAILY);
        r.hour = o.optInt("hour");
        r.minute = o.optInt("minute");
        r.daysMask = o.optInt("daysMask");
        r.at = o.optLong("at");
        r.title = o.optString("title", "");
        r.body = o.optString("body", "");
        r.target = o.optString("target", "");
        r.channel = o.optString("channel", ReminderNotifier.CH_GENERAL);
        r.skipDate = o.optString("skipDate", "");
        r.enabled = o.optBoolean("enabled", true);
        return r;
    }

    /** Next trigger strictly after {@code after}, or -1. */
    public long nextTrigger(long after) {
        return ReminderTime.next(type, hour, minute, daysMask, at, skipDate, after, java.util.TimeZone.getDefault());
    }
}
