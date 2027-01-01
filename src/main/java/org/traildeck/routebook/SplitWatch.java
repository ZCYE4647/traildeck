package org.traildeck.routebook;

import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Typeface;
import android.os.Build;
import android.os.Bundle;
import android.os.SystemClock;
import android.text.format.DateFormat;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import androidx.fragment.app.Fragment;
import org.json.JSONException;

import java.util.Date;

import static org.traildeck.routebook.Ui.add;

public class SplitWatch extends Fragment {
    private ClockStore store;
    private ScrollView scroll;
    private LinearLayout page;
    private TextView display;
    private AlertDialog dialog;

    @Override public View onCreateView(LayoutInflater inflater, ViewGroup parent, Bundle state) {
        Context c = requireContext();
        page = Ui.page(c);
        scroll = Ui.scroll(page);
        try {
            store = new ClockStore(c);
            render();
        } catch (JSONException failure) {
            add(page, Ui.heading(c, "Course clock", 30), 0);
            add(page, Ui.text(c, "Could not read saved sessions. Your data has been left intact.", 16, Ui.RED), 16);
        }
        return scroll;
    }

    private void render() {
        Context c = requireContext();
        if (display != null) display.removeCallbacks(tick);
        page.removeAllViews();
        SessionClock clock = store.active;
        Routes.Route route = Routes.current(c);
        add(page, Ui.heading(c, "Course clock", 30), 0);

        LinearLayout face = Ui.card(c);
        face.setBackground(Ui.bg(c, Ui.GREEN, 20));
        int pad = Ui.dp(c, 18);
        face.setPadding(pad, pad, pad, pad);
        String status = clock == null ? "Ready"
                : clock.running() ? "Running" : "Paused";
        TextView label = Ui.eyebrow(c, status);
        label.setTextColor(Ui.MINT);
        add(face, label, 0);
        display = Ui.text(c, "00:00", 48, Ui.WHITE);
        display.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        display.setMaxLines(1);
        if (Build.VERSION.SDK_INT >= 26) {
            display.setAutoSizeTextTypeUniformWithConfiguration(18, 48, 1, TypedValue.COMPLEX_UNIT_SP);
        } else {
            display.setTextSize(34);
        }
        add(face, display, 1);
        add(face, Ui.text(c, clock == null ? route.name : clock.title, 18, Ui.WHITE), 2);
        add(page, face, 14);

        if (clock == null) {
            Button start = Ui.primary(c, "Start course clock");
            start.setOnClickListener(v -> {
                store.active = new SessionClock(route.id, route.name,
                        System.currentTimeMillis(), SystemClock.elapsedRealtime());
                changed();
            });
            add(page, start, 12);
            add(page, Ui.text(c, "Record a split at each landmark. The clock runs independently of your route cards.", 15, Ui.MUTED), 12);
        } else {
            tick.run();
            controls(c, route, clock);
            if (!clock.splits.isEmpty()) showSplits(c, clock);
        }
        history(c);
    }

    private final Runnable tick = new Runnable() {
        @Override public void run() {
            if (display == null || store == null || store.active == null) return;
            SessionClock clock = store.active;
            long time = clock.elapsed(SystemClock.elapsedRealtime());
            display.setText(SessionClock.format(time));
            if (clock.running() && isResumed()) display.postDelayed(this, 1000 - time % 1000);
        }
    };

    private void controls(Context c, Routes.Route route, SessionClock clock) {
        if (store.interrupted) {
            add(page, Ui.text(c, "Clock interrupted. Paused at the last saved time.", 15, Ui.CLAY), 12);
        }
        String landmark = route.cues.get(route.index).name;
        String hint = clock.routeId.equals(route.id)
                ? "Split at " + landmark
                : "Route changed. New splits will be marked as manual.";
        add(page, Ui.text(c, hint, 15, Ui.MUTED), 12);
        if (clock.running()) {
            LinearLayout row = Ui.row(c);
            Button record = Ui.primary(c, "Record split");
            record.setOnClickListener(v -> {
                clock.split(SystemClock.elapsedRealtime(), route.id, landmark);
                changed();
            });
            Ui.weight(row, record, 0);
            Button pause = Ui.secondary(c, "Pause");
            pause.setOnClickListener(v -> {
                clock.pause(SystemClock.elapsedRealtime());
                changed();
            });
            Ui.weight(row, pause, 8);
            add(page, row, 10);
        } else {
            Button resume = Ui.primary(c, "Resume");
            resume.setOnClickListener(v -> {
                clock.resume(SystemClock.elapsedRealtime());
                store.interrupted = false;
                changed();
            });
            add(page, resume, 10);
        }
        LinearLayout actions = Ui.row(c);
        Button finish = Ui.secondary(c, "Finish & save");
        finish.setOnClickListener(v -> {
            store.finish();
            changed();
        });
        Ui.weight(actions, finish, 0);
        Button discard = Ui.link(c, "Discard");
        discard.setTextColor(Ui.RED);
        discard.setOnClickListener(v -> confirm(c, "Discard this session?",
                "The clock and current splits will be cleared. Saved sessions are kept.",
                "Discard", store::discard));
        Ui.weight(actions, discard, 8);
        add(page, actions, 8);
    }

    private void changed() {
        store.save();
        render();
        scroll.scrollTo(0, 0);
    }

    private void showSplits(Context c, SessionClock clock) {
        LinearLayout card = Ui.card(c);
        int size = clock.splits.size();
        add(card, Ui.eyebrow(c, "Splits" + " · " + size), 0);
        for (int i = size - 1; i >= Math.max(0, size - 3); i--) {
            LinearLayout row = Ui.row(c);
            row.setGravity(Gravity.CENTER_VERTICAL);
            SessionClock.Split split = clock.splits.get(i);
            Ui.weight(row, Ui.text(c, (i + 1) + "  " + name(c, split), 16, Ui.INK), 0);
            TextView values = Ui.text(c, SessionClock.precise(split.total)
                    + "\n+" + SessionClock.precise(clock.delta(i)), 15, Ui.GREEN);
            values.setTypeface(Typeface.MONOSPACE);
            values.setGravity(Gravity.END);
            row.addView(values);
            add(card, row, 12);
        }
        Button all = Ui.link(c, "View & share splits");
        all.setOnClickListener(v -> details(c, clock, false));
        add(card, all, 6);
        add(page, card, 14);
    }

    private void history(Context c) {
        add(page, Ui.heading(c, "History", 22), 22);
        if (store.history.isEmpty()) {
            add(page, Ui.text(c, "Saved sessions will appear here.",
                    15, Ui.MUTED), 8);
            return;
        }
        for (int i = 0; i < Math.min(3, store.history.size()); i++) {
            SessionClock clock = store.history.get(i);
            Button item = Ui.secondary(c, summary(c, clock));
            item.setSingleLine(false);
            item.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
            item.setOnClickListener(v -> details(c, clock, true));
            add(page, item, 10);
        }
        if (store.history.size() > 3) {
            Button all = Ui.link(c, "All sessions" + " · " + store.history.size());
            all.setOnClickListener(v -> {
                String[] names = new String[store.history.size()];
                for (int i = 0; i < names.length; i++) names[i] = summary(c, store.history.get(i));
                dialog = new AlertDialog.Builder(c).setTitle("History")
                        .setItems(names, (d, i) -> details(c, store.history.get(i), true))
                        .setNegativeButton("Cancel", null).show();
            });
            add(page, all, 6);
        }
    }

    private static String summary(Context c, SessionClock clock) {
        Date start = new Date(clock.startedAt);
        String when = DateFormat.getDateFormat(c).format(start)
                + "  " + DateFormat.getTimeFormat(c).format(start);
        return clock.title + " · " + SessionClock.precise(clock.elapsed(SystemClock.elapsedRealtime()))
                + "\n" + when;
    }

    private static String name(Context c, SessionClock.Split split) {
        return split.landmark.isEmpty() ? "Manual split" : split.landmark;
    }

    private void details(Context c, SessionClock clock, boolean saved) {
        StringBuilder body = new StringBuilder(summary(c, clock));
        if (!clock.splits.isEmpty()) {
            body.append("\n\nSplits · Total / Interval");
            for (int i = 0; i < clock.splits.size(); i++) {
                SessionClock.Split split = clock.splits.get(i);
                body.append("\n\n").append(i + 1).append("  ").append(name(c, split))
                        .append("\n").append(SessionClock.precise(split.total))
                        .append("  /  +").append(SessionClock.precise(clock.delta(i)));
            }
        }
        AlertDialog.Builder detail = new AlertDialog.Builder(c)
                .setTitle("Session details")
                .setMessage(body).setNegativeButton("OK", null)
                .setPositiveButton("Share", (d, which) ->
                        Ui.share(c, "TrailDeck · " + clock.title, "TrailDeck\n" + body));
        if (saved) {
            detail.setNeutralButton("Delete", (d, which) ->
                    confirm(c, "Delete this session?", summary(c, clock),
                            "Delete", () -> store.delete(clock)));
        }
        dialog = detail.show();
    }

    private void confirm(Context c, String title, String body, String action, Runnable run) {
        dialog = new AlertDialog.Builder(c).setTitle(title).setMessage(body)
                .setNegativeButton("Cancel", null)
                .setPositiveButton(action, (d, which) -> {
                    run.run();
                    changed();
                }).show();
    }

    @Override public void onResume() {
        super.onResume();
        if (display != null) {
            display.removeCallbacks(tick);
            tick.run();
        }
    }

    @Override public void onPause() {
        if (display != null) display.removeCallbacks(tick);
        if (store != null) store.save();
        super.onPause();
    }

    @Override public void onDestroyView() {
        if (display != null) display.removeCallbacks(tick);
        if (dialog != null) dialog.dismiss();
        dialog = null;
        display = null;
        page = null;
        scroll = null;
        store = null;
        super.onDestroyView();
    }
}
