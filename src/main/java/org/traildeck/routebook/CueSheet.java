package org.traildeck.routebook;

import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.fragment.app.Fragment;

import static org.traildeck.routebook.Ui.*;

public class CueSheet extends Fragment {
    private LinearLayout page;
    private ScrollView scroll;
    private Routes.Route route;
    private RouteLibrary library;
    private AlertDialog prompt;

    @Override public View onCreateView(LayoutInflater inflater, ViewGroup parent, Bundle saved) {
        page = page(requireContext());
        scroll = scroll(page);
        render();
        if (saved != null && saved.containsKey("library")) {
            String draft = saved.getString("library", "");
            scroll.post(() -> {
                if (isResumed() && page != null) library = RouteLibrary.show(requireContext(), this::render, draft);
            });
        }
        return scroll;
    }

    @Override public void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        if (library != null && library.isShowing()) state.putString("library", library.saveEditor());
    }

    @Override public void onDestroyView() {
        if (library != null) library.dismiss();
        if (prompt != null) prompt.dismiss();
        library = null;
        prompt = null;
        scroll = null;
        page = null;
        super.onDestroyView();
    }

    void showLibrary() {
        library = RouteLibrary.show(requireContext(), this::render, "");
    }

    private void go(int i) {
        Routes.progress(requireContext(), i);
        render();
        scroll.announceForAccessibility(route.cues.get(route.index).name);
    }

    private void render() {
        if (page == null) return;
        Context c = requireContext();
        route = Routes.current(c);
        int count = route.cues.size();
        int total = route.cues.get(count - 1).meters;
        int i = route.index;
        boolean done = i == count - 1;
        Routes.Cue here = route.cues.get(i);
        page.removeAllViews();
        scroll.scrollTo(0, 0);
        add(page, cover(c, count, total), 0);
        LinearLayout cue = card(c);
        LinearLayout header = row(c);
        String label = done ? t(c, "Route complete", "已完成路线")
                : t(c, "Checkpoint ", "检查点 ") + (i + 1) + " / " + count;
        weight(header, eyebrow(c, label), 0);
        header.addView(text(c, distance(c, here.meters) + " / " + distance(c, total), 13, MUTED));
        add(cue, header, 0);
        View track = new View(c);
        track.setBackground(bg(c, MINT, 8));
        FrameLayout rail = new FrameLayout(c);
        rail.addView(track, -1, dp(c, 6));
        View progress = new View(c);
        progress.setBackground(bg(c, GREEN, 8));
        rail.addView(progress, 0, dp(c, 6));
        rail.addOnLayoutChangeListener((v,l,top,r,b,ol,ot,or,ob) -> {
            int width = Math.max(dp(c, 6), Math.round(v.getWidth() * (here.meters / (float)total)));
            if (progress.getLayoutParams().width != width) {
                ViewGroup.LayoutParams lp = progress.getLayoutParams();
                lp.width = width;
                progress.setLayoutParams(lp);
            }
        });
        add(cue, rail, 11);
        add(cue, heading(c, here.name, 26), 13);
        if (!here.instruction.isEmpty()) add(cue, text(c, here.instruction, 17, INK), 6);
        else if (done) add(cue, text(c, t(c, "You've reached the finish.", "已到达终点。"), 17, INK), 6);
        if (!done) {
            Routes.Cue following = route.cues.get(i + 1);
            TextView next = text(c, t(c,"Next  ·  ","下一站  ·  ") + following.name + "  ·  " +
                    distance(c, following.meters - here.meters), 14, CLAY);
            add(cue, next, 13);
        }
        LinearLayout buttons = row(c);
        if (i > 0) {
            Button back = secondary(c, "");
            back.setCompoundDrawablesWithIntrinsicBounds(R.drawable.ic_back, 0, 0, 0);
            back.setPadding(dp(c,12), dp(c,12), dp(c,12), dp(c,12));
            back.setContentDescription(t(c, "Previous checkpoint", "上一站"));
            back.setOnClickListener(v -> go(i - 1));
            buttons.addView(back, dp(c,48), dp(c,48));
        }
        Button advance = primary(c, done ? t(c, "Start again", "重新开始") :
                i == count - 2 ? t(c, "Arrive at finish", "到达终点") : t(c, "Next checkpoint", "前往下一站"));
        advance.setOnClickListener(v -> {
            if (!done) go(i+1);
            else reset();
        });
        weight(buttons, advance, i > 0 ? 8 : 0);
        add(cue, buttons, 16);
        add(page, cue, 12);

        LinearLayout heading = row(c);
        weight(heading, heading(c, t(c, "Itinerary", "行程一览"), 21), 0);
        Button share = link(c, t(c, "Share route", "分享路线"));
        share.setOnClickListener(v -> shareItinerary(c));
        heading.addView(share);
        add(page, heading, 8);
        LinearLayout stops = card(c);
        stops.setPadding(dp(c, 6),dp(c, 5),dp(c, 6),dp(c, 5));
        for (int n = 0; n < count; n++) add(stops, stop(c, n), 0);
        add(page, stops, 0);
        String remaining = distance(c, total - here.meters) + t(c, " remaining", " 待完成");
        TextView footer = text(c, t(c,"Manual progress  ·  ","手动记录  ·  ") + remaining, 14, MUTED);
        footer.setGravity(Gravity.CENTER);
        add(page, footer, 14);
        if (i > 0) {
            Button restart = link(c, t(c, "Reset progress", "重置进度"));
            restart.setOnClickListener(v -> reset());
            add(page, restart, 3);
        }
    }

    private FrameLayout cover(Context c, int count, int total) {
        FrameLayout poster = new FrameLayout(c);
        poster.setBackground(bg(c, MINT, 22));
        poster.setClipToOutline(true);
        poster.addView(new Vista(c, "practice".equals(route.id)), -1, -1);
        LinearLayout labels = column(c);
        labels.setPadding(dp(c, 16), dp(c, 13), dp(c, 16), dp(c, 82));
        TextView title = heading(c, route.name, route.name.length() > 16 ? 23 : 27);
        title.setMaxLines(2);
        title.setEllipsize(android.text.TextUtils.TruncateAt.END);
        title.setPadding(0, 0, dp(c, 66), 0);
        add(labels, title, 0);
        String facts = distance(c, total) + "  ·  " + count + t(c, " checkpoints", " 个检查点");
        add(labels, text(c, facts, 14, INK), 4);
        poster.addView(labels, -1, -2);
        return poster;
    }

    private View stop(Context c, int n) {
        Routes.Cue pt = route.cues.get(n);
        boolean active = n == route.index;
        boolean past = n < route.index;
        LinearLayout row = row(c);
        row.setPadding(dp(c,9), dp(c,8), dp(c,9), dp(c,8));
        row.setMinimumHeight(dp(c, 50));
        row.setBackground(ripple(c, active ? MINT : WHITE, 14));
        TextView badge = heading(c, past ? "✓" : Integer.toString(n + 1), 13);
        badge.setGravity(Gravity.CENTER);
        badge.setTextColor(active ? WHITE : GREEN);
        badge.setBackground(bg(c, active ? GREEN : past ? MINT : PAPER, 20));
        row.addView(badge, dp(c, 28), dp(c, 28));
        weight(row, active ? heading(c, pt.name, 16) : text(c, pt.name, 16, INK), 10);
        TextView meters = text(c, distance(c, pt.meters), 14, MUTED);
        meters.setPadding(dp(c, 6), 0, 0, 0);
        row.addView(meters);
        row.setSelected(active);
        row.setFocusable(true);
        row.setContentDescription((active ? t(c, "Current checkpoint", "当前站") :
                past ? t(c, "Completed", "已完成") : t(c, "Go to", "跳至")) + " · " + pt.name + " · " + meters.getText());
        row.setOnClickListener(v -> go(n));
        return row;
    }

    private void reset() {
        Context c = requireContext();
        prompt = new AlertDialog.Builder(c).setTitle(t(c, "Return to the start?", "回到起点？"))
                .setMessage(t(c, "Only this route’s progress will reset. Your clock and notes will stay as they are.",
                        "仅重置这条路线的进度，计时和笔记将保留。"))
                .setPositiveButton(t(c, "Start again", "重新开始"), (d,w) -> go(0))
                .setNegativeButton(t(c, "Cancel", "取消"), null).show();
    }

    private void shareItinerary(Context c) {
        RouteDraft draft = new RouteDraft();
        draft.name = route.name;
        for (Routes.Cue cue : route.cues) {
            draft.points.add(new RouteDraft.Point(cue.name, Integer.toString(cue.meters), cue.instruction));
        }
        String body = RouteText.write(draft);
        prompt = new AlertDialog.Builder(c).setTitle(t(c, "Share route", "分享路线"))
                .setMessage(body)
                .setNegativeButton(t(c, "Cancel", "取消"), null)
                .setPositiveButton(t(c, "Share", "分享"), (d, w) -> share(c, route.name, body))
                .setNeutralButton(t(c, "Copy", "复制"), (d, w) -> {
                    ClipboardManager clipboard = (ClipboardManager) c.getSystemService(Context.CLIPBOARD_SERVICE);
                    clipboard.setPrimaryClip(ClipData.newPlainText(route.name, body));
                    if (android.os.Build.VERSION.SDK_INT < 33) {
                        Toast.makeText(c, t(c, "Route copied", "已复制路线"), Toast.LENGTH_SHORT).show();
                    }
                }).show();
    }
}
