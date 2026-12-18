package ir.caloriyab.reminders;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * Native persistence for reminders. Lives in SharedPreferences so alarms can be rebuilt after a reboot
 * without starting the WebView or running any JavaScript.
 */
public final class ReminderStore {
    private static final String PREFS = "kaloriyab_reminders";
    private static final String KEY = "list";
    private static final Object LOCK = new Object();

    private ReminderStore() {}

    private static SharedPreferences prefs(Context c) {
        return c.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static List<Reminder> all(Context c) {
        synchronized (LOCK) {
            return read(c);
        }
    }

    public static Reminder get(Context c, int id) {
        synchronized (LOCK) {
            for (Reminder r : read(c)) if (r.id == id) return r;
            return null;
        }
    }

    public static void put(Context c, Reminder r) {
        synchronized (LOCK) {
            List<Reminder> l = read(c);
            boolean found = false;
            for (int i = 0; i < l.size(); i++) {
                if (l.get(i).id == r.id) {
                    l.set(i, r);
                    found = true;
                    break;
                }
            }
            if (!found) l.add(r);
            write(c, l);
        }
    }

    public static void remove(Context c, int id) {
        synchronized (LOCK) {
            List<Reminder> l = read(c);
            for (int i = l.size() - 1; i >= 0; i--) if (l.get(i).id == id) l.remove(i);
            write(c, l);
        }
    }

    public static void clear(Context c) {
        synchronized (LOCK) {
            write(c, new ArrayList<Reminder>());
        }
    }

    private static List<Reminder> read(Context c) {
        List<Reminder> out = new ArrayList<>();
        String s = prefs(c).getString(KEY, "[]");
        try {
            JSONArray a = new JSONArray(s);
            for (int i = 0; i < a.length(); i++) {
                JSONObject o = a.optJSONObject(i);
                if (o != null) out.add(Reminder.fromJson(o));
            }
        } catch (JSONException ignored) {
        }
        return out;
    }

    private static void write(Context c, List<Reminder> l) {
        JSONArray a = new JSONArray();
        for (Reminder r : l) a.put(r.toJson());
        prefs(c).edit().putString(KEY, a.toString()).commit(); // commit: must be durable before a possible process kill
    }
}
