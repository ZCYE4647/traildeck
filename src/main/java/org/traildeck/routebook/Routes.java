package org.traildeck.routebook;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

final class Routes {
    private static final String MEADOW = "meadow";
    private static final String PRACTICE = "practice";
    private static final String ACTIVE = "active";
    private static final String DATA = "route:";
    private static final String PROGRESS = "progress:";
    private static final String DRAFT = "draft:";
    static final String NEW = "new";

    static final class Cue {
        final String name;
        final String instruction;
        final int meters;

        Cue(String name, int meters, String instruction) {
            this.name = name;
            this.meters = meters;
            this.instruction = instruction;
        }
    }

    static final class Route {
        final String id;
        final String name;
        final List<Cue> cues;
        final boolean builtIn;
        final int index;

        Route(Context context, String id, String name, List<Cue> cues, boolean builtIn) {
            this.id = id;
            this.name = name;
            this.cues = Collections.unmodifiableList(cues);
            this.builtIn = builtIn;
            int saved = prefs(context).getInt(PROGRESS + id, 0);
            this.index = Math.max(0, Math.min(saved, cues.size() - 1));
        }
    }

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("route-library", Context.MODE_PRIVATE);
    }

    static Route meadow(Context c) {
        return new Route(c, MEADOW, "Meadow Loop", Arrays.asList(
                new Cue("Trailhead", 0,
                        "Face the map kiosk. Take the gravel path on its left."),
                new Cue("Split oak", 240,
                        "At the fork, keep the split oak on your right."),
                new Cue("Stone arch", 510,
                        "Go under the arch and follow the blue waymarks uphill."),
                new Cue("North ridge", 780,
                        "At the bench, leave the ridge along the steps."),
                new Cue("Footbridge", 1100,
                        "Cross the creek. Turn left at the yellow post."),
                new Cue("Meadow gate", 1400,
                        "Return your punch card at the shelter.")
        ), true);
    }

    private static Route practice(Context c) {
        return new Route(c, PRACTICE, "Practice loop", Arrays.asList(
                new Cue("Start line", 0,
                        "A sample route for trying the app. Start the clock in Splits, then advance a card."),
                new Cue("First bend", 100,
                        "Record a split. The clock keeps running while you browse the route."),
                new Cue("Halfway marker", 200,
                        "Write a note here. It will be linked to this checkpoint."),
                new Cue("Last bend", 300,
                        "Try pausing the clock, then resume for the final stretch."),
                new Cue("Finish line", 400,
                        "Finish your session in Splits to save the times.")
        ), true);
    }

    static Route current(Context c) {
        String id = prefs(c).getString(ACTIVE, MEADOW);
        if (PRACTICE.equals(id)) return practice(c);
        if (!MEADOW.equals(id)) {
            Route route = custom(c, id);
            if (route != null) return route;
        }
        return meadow(c);
    }

    static List<Route> all(Context c) {
        List<Route> routes = new ArrayList<>();
        for (String key : prefs(c).getAll().keySet()) {
            if (!key.startsWith(DATA)) continue;
            Route route = custom(c, key.substring(DATA.length()));
            if (route != null) routes.add(route);
        }
        Collections.sort(routes, (a, b) -> a.name.compareToIgnoreCase(b.name));
        routes.add(0, practice(c));
        routes.add(0, meadow(c));
        return routes;
    }

    private static Route custom(Context c, String id) {
        RouteDraft draft = original(c, id);
        if (draft == null) return null;
        List<Cue> cues = new ArrayList<>();
        for (int i = 0; i < draft.points.size(); i++) {
            RouteDraft.Point point = draft.points.get(i);
            String instruction = point.instruction.trim();
            cues.add(new Cue(point.name.trim(), point.distance(), instruction));
        }
        return new Route(c, id, draft.name.trim(), cues, false);
    }

    static void progress(Context c, int index) {
        Route route = current(c);
        int bounded = Math.min(route.cues.size() - 1, Math.max(0, index));
        prefs(c).edit().putInt(PROGRESS + route.id, bounded).apply();
    }

    static void select(Context c, Route route) {
        prefs(c).edit().putString(ACTIVE, route.id).apply();
    }

    static void delete(Context c, Route route) {
        if (route.builtIn) return;
        SharedPreferences.Editor edit = prefs(c).edit();
        edit.remove(DATA + route.id).remove(PROGRESS + route.id).remove(DRAFT + route.id);
        if (route.id.equals(prefs(c).getString(ACTIVE, MEADOW))) edit.putString(ACTIVE, MEADOW);
        edit.apply();
    }

    static RouteDraft original(Context c, String id) {
        RouteDraft draft = decode(prefs(c).getString(DATA + id, null));
        return draft != null && draft.validate() == null ? draft : null;
    }

    static RouteDraft pending(Context c, String id) {
        return decode(prefs(c).getString(DRAFT + id, null));
    }

    static void remember(Context c, String id, RouteDraft draft) {
        SharedPreferences.Editor edit = prefs(c).edit();
        if (draft == null) edit.remove(DRAFT + id);
        else edit.putString(DRAFT + id, encode(draft));
        edit.apply();
    }

    static void save(Context c, String key, RouteDraft draft) {
        if (draft.validate() != null) throw new IllegalArgumentException("Invalid route");
        // A changed path must not label an older clock with its new landmarks.
        boolean replacesPath = !NEW.equals(key) && !draft.samePath(original(c, key));
        String id = NEW.equals(key) || replacesPath ? UUID.randomUUID().toString() : key;
        SharedPreferences.Editor edit = prefs(c).edit();
        if (replacesPath) edit.remove(DATA + key).remove(PROGRESS + key);
        edit.putString(DATA + id, encode(draft)).putString(ACTIVE, id).remove(DRAFT + key).apply();
    }

    private static String encode(RouteDraft draft) {
        try {
            JSONArray points = new JSONArray();
            for (RouteDraft.Point point : draft.points) {
                points.put(new JSONArray().put(point.name).put(point.meters).put(point.instruction));
            }
            return new JSONObject().put("name", draft.name).put("points", points).toString();
        } catch (JSONException invalid) {
            throw new IllegalStateException(invalid);
        }
    }

    private static RouteDraft decode(String data) {
        if (data == null) return null;
        try {
            JSONObject object = new JSONObject(data);
            JSONArray points = object.getJSONArray("points");
            if (points.length() < 2 || points.length() > RouteDraft.MAX_POINTS) return null;
            RouteDraft draft = new RouteDraft();
            draft.name = object.getString("name");
            for (int i = 0; i < points.length(); i++) {
                JSONArray p = points.getJSONArray(i);
                draft.points.add(new RouteDraft.Point(p.getString(0), p.getString(1), p.getString(2)));
            }
            return draft;
        } catch (JSONException invalid) {
            return null;
        }
    }
}
