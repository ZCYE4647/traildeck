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

import static org.traildeck.routebook.Ui.t;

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
        return new Route(c, MEADOW, t(c, "Meadow Loop", "草甸环线"), Arrays.asList(
                new Cue(t(c, "Trailhead", "步道起点"), 0,
                        t(c, "Face the map kiosk. Take the gravel path on its left.", "面向地图指示牌，走左边的碎石小径。")),
                new Cue(t(c, "Split oak", "双干橡树"), 240,
                        t(c, "At the fork, keep the split oak on your right.", "在岔路口沿橡树左侧前行，让双干橡树位于你的右手边。")),
                new Cue(t(c, "Stone arch", "石拱门"), 510,
                        t(c, "Go under the arch and follow the blue waymarks uphill.", "穿过石拱门，沿蓝色标记上坡。")),
                new Cue(t(c, "North ridge", "北山脊"), 780,
                        t(c, "At the bench, leave the ridge along the steps.", "在长椅处沿台阶离开山脊。")),
                new Cue(t(c, "Footbridge", "人行桥"), 1100,
                        t(c, "Cross the creek. Turn left at the yellow post.", "过溪后，在黄色路桩处左转。")),
                new Cue(t(c, "Meadow gate", "草甸入口"), 1400,
                        t(c, "Return your punch card at the shelter.", "在休息亭交回打卡卡片。"))
        ), true);
    }

    private static Route practice(Context c) {
        return new Route(c, PRACTICE, t(c, "Practice loop", "练习环线"), Arrays.asList(
                new Cue(t(c, "Start line", "起点线"), 0,
                        t(c, "A sample route for trying the app. Start the clock in Splits, then advance a card.",
                                "这是一条供体验应用的示例路线。在分段计时页启动计时器，然后切换到下一站。")),
                new Cue(t(c, "First bend", "第一个弯道"), 100,
                        t(c, "Record a split. The clock keeps running while you browse the route.",
                                "记录一个分段。查看路线时，计时器会继续运行。")),
                new Cue(t(c, "Halfway marker", "半程标记"), 200,
                        t(c, "Write a note here. It will be linked to this checkpoint.",
                                "写一条笔记，笔记会关联到这个检查点。")),
                new Cue(t(c, "Last bend", "最后一个弯道"), 300,
                        t(c, "Try pausing the clock, then resume for the final stretch.",
                                "试着暂停计时，再继续计时并走完最后一程。")),
                new Cue(t(c, "Finish line", "终点线"), 400,
                        t(c, "Finish your session in Splits to save the times.",
                                "到分段计时页结束本次计时并保存成绩。"))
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
