package org.traildeck.routebook;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.SystemClock;
import android.provider.Settings;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/** A finish moves the live clock to local history in a single preference edit. */
final class ClockStore {
    private final SharedPreferences prefs;
    private final int boot;
    final List<SessionClock> history = new ArrayList<>();
    SessionClock active;
    boolean interrupted;

    ClockStore(Context context) throws JSONException {
        prefs = context.getSharedPreferences("course-clock", Context.MODE_PRIVATE);
        boot = bootCount(context);
        JSONArray saved = new JSONArray(prefs.getString("history", "[]"));
        for (int i = 0; i < saved.length(); i++) {
            history.add(decode(saved.getJSONObject(i)));
        }
        String entry = prefs.getString("active", null);
        if (entry != null) active = decode(new JSONObject(entry));
    }

    private static int bootCount(Context context) {
        if (Build.VERSION.SDK_INT >= 24) {
            try {
                return Settings.Global.getInt(context.getContentResolver(), Settings.Global.BOOT_COUNT, -1);
            } catch (SecurityException ignored) {
                // Some devices restrict access. Use the estimated boot date instead.
            }
        }
        return -1;
    }

    private SessionClock decode(JSONObject json) throws JSONException {
        long now = SystemClock.elapsedRealtime();
        String routeId = json.getString("id");
        boolean sample = "meadow".equals(routeId) || "practice".equals(routeId);
        String title = json.getString("title");
        SessionClock clock = new SessionClock(routeId, sample ? LegacyLabels.title(title) : title,
                json.getLong("date"), now);
        if (clock.restore(json.getLong("time"), json.optBoolean("running"),
                json.optLong("at"), now, json.optInt("boot", -1), boot,
                json.optLong("origin"), System.currentTimeMillis() - now)) {
            interrupted = true;
        }
        JSONArray splits = json.getJSONArray("splits");
        for (int i = 0; i < splits.length(); i++) {
            JSONObject split = splits.getJSONObject(i);
            String place = split.getString("name");
            clock.splits.add(new SessionClock.Split(sample ? LegacyLabels.place(place) : place, split.getLong("time")));
        }
        return clock;
    }

    private JSONObject encode(SessionClock clock) throws JSONException {
        long now = SystemClock.elapsedRealtime();
        JSONObject json = new JSONObject()
                .put("id", clock.routeId).put("title", clock.title).put("date", clock.startedAt)
                .put("time", clock.elapsed(now));
        if (clock.running()) {
            json.put("running", true).put("at", now).put("boot", boot)
                    .put("origin", System.currentTimeMillis() - now);
        }
        JSONArray splits = new JSONArray();
        for (SessionClock.Split split : clock.splits) {
            splits.put(new JSONObject().put("name", split.landmark).put("time", split.total));
        }
        return json.put("splits", splits);
    }

    void save() {
        if (active == null) return;
        try {
            prefs.edit().putString("active", encode(active).toString()).apply();
        } catch (JSONException impossible) {
            throw new IllegalStateException(impossible);
        }
    }

    void discard() {
        active = null;
        interrupted = false;
        prefs.edit().remove("active").apply();
    }

    void finish() {
        active.pause(SystemClock.elapsedRealtime());
        history.add(0, active);
        active = null;
        interrupted = false;
        updateHistory(prefs.edit().remove("active"));
    }

    void delete(SessionClock entry) {
        history.remove(entry);
        updateHistory(prefs.edit());
    }

    private void updateHistory(SharedPreferences.Editor editor) {
        try {
            JSONArray data = new JSONArray();
            for (SessionClock clock : history) data.put(encode(clock));
            editor.putString("history", data.toString()).apply();
        } catch (JSONException impossible) {
            throw new IllegalStateException(impossible);
        }
    }
}
