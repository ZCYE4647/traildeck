package org.traildeck.routebook;

import android.app.AlertDialog;
import android.app.Dialog;
import android.content.Context;
import android.text.InputFilter;
import android.text.InputType;
import android.view.Gravity;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Toast;

import androidx.lifecycle.Lifecycle;
import androidx.lifecycle.LifecycleEventObserver;
import androidx.lifecycle.LifecycleOwner;

import java.util.ArrayList;
import java.util.List;

import static org.traildeck.routebook.Ui.add;
import static org.traildeck.routebook.Ui.dp;
import static org.traildeck.routebook.Ui.t;

/** A full-height route picker and editor; the host remains on the current card. */
final class RouteLibrary extends Dialog implements LifecycleEventObserver {
    private final Context c;
    private final Runnable changed;
    private final LinearLayout header;
    private final LinearLayout content;
    private final LinearLayout footer;
    private final ScrollView scroll;
    private final List<EditText[]> fields = new ArrayList<>();
    private AlertDialog prompt;
    private Routes.Route editing;
    private RouteDraft draft;
    private EditText name;
    private String key;

    static RouteLibrary show(Context context, Runnable onChanged, String resume) {
        RouteLibrary library = new RouteLibrary(context, onChanged);
        if (Routes.NEW.equals(resume)) library.edit(null);
        else if (!resume.isEmpty()) {
            for (Routes.Route r : Routes.all(context)) {
                if (!r.builtIn && r.id.equals(resume)) library.edit(r);
            }
        }
        library.show();
        return library;
    }

    String saveEditor() {
        if (draft == null) return "";
        keepDraft();
        return key;
    }

    private RouteLibrary(Context context, Runnable onChanged) {
        super(context, android.R.style.Theme_Material_Light_NoActionBar);
        c = context;
        changed = onChanged;
        getWindow().setStatusBarColor(Ui.PAPER);
        getWindow().getDecorView().setSystemUiVisibility(android.view.View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
        getWindow().setNavigationBarColor(Ui.INK);
        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
                | WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);
        int edge = Math.max(dp(c, 16), (c.getResources().getDisplayMetrics().widthPixels - dp(c, 600)) / 2);
        LinearLayout shell = Ui.column(c);
        shell.setFitsSystemWindows(true);
        shell.setBackgroundColor(Ui.PAPER);
        header = Ui.row(c);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(edge, dp(c, 6), edge, dp(c, 6));
        add(shell, header, 0);
        scroll = new ScrollView(c);
        content = Ui.column(c);
        content.setPadding(edge, dp(c, 4), edge, dp(c, 24));
        scroll.addView(content);
        shell.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        footer = Ui.row(c);
        footer.setPadding(edge, dp(c, 10), edge, dp(c, 12));
        footer.setBackgroundColor(Ui.WHITE);
        add(shell, footer, 0);
        setContentView(shell);
        library();
    }

    @Override protected void onStart() {
        super.onStart();
        if (c instanceof LifecycleOwner) ((LifecycleOwner) c).getLifecycle().addObserver(this);
    }

    @Override protected void onStop() {
        if (c instanceof LifecycleOwner) ((LifecycleOwner) c).getLifecycle().removeObserver(this);
        if (prompt != null) prompt.dismiss();
        super.onStop();
    }

    @Override public void onStateChanged(LifecycleOwner owner, Lifecycle.Event event) {
        if (event == Lifecycle.Event.ON_PAUSE && draft != null) keepDraft();
        if (event == Lifecycle.Event.ON_DESTROY) dismiss();
    }

    @Override public void onBackPressed() {
        if (draft == null) super.onBackPressed();
        else {
            keepDraft();
            library();
        }
    }

    private void page(String title, String action) {
        header.removeAllViews();
        content.removeAllViews();
        footer.removeAllViews();
        fields.clear();
        Ui.weight(header, Ui.heading(c, title, 23), 0);
        Button close = Ui.link(c, action);
        close.setOnClickListener(v -> onBackPressed());
        header.addView(close);
        scroll.scrollTo(0, 0);
    }

    private void library() {
        if (draft != null) {
            InputMethodManager keyboard = (InputMethodManager) c.getSystemService(Context.INPUT_METHOD_SERVICE);
            keyboard.hideSoftInputFromWindow(content.getWindowToken(), 0);
        }
        draft = null;
        name = null;
        page(t(c, "My routes", "我的路线"), t(c, "Close", "关闭"));
        String current = Routes.current(c).id;
        boolean samples = false;
        boolean mine = false;
        for (Routes.Route route : Routes.all(c)) {
            if (route.builtIn && !samples) {
                add(content, Ui.eyebrow(c, t(c, "Sample routes", "示例路线")), 6);
                samples = true;
            } else if (!route.builtIn && !mine) {
                add(content, Ui.eyebrow(c, t(c, "Saved on this device", "保存在本机")), 24);
                mine = true;
            }
            LinearLayout card = Ui.card(c);
            boolean selected = current.equals(route.id);
            card.setBackground(Ui.ripple(c, selected ? Ui.MINT : Ui.WHITE, 20));
            LinearLayout row = Ui.row(c);
            row.setGravity(Gravity.CENTER_VERTICAL);
            LinearLayout label = Ui.column(c);
            if (selected) add(label, Ui.eyebrow(c, t(c, "Current", "当前路线")), 0);
            add(label, Ui.heading(c, route.name, 20), selected ? 4 : 0);
            int count = route.cues.size();
            String distance = Ui.distance(c, route.cues.get(count - 1).meters);
            String checkpoint = t(c, "Card ", "站点 ") + (route.index + 1) + " / " + count;
            add(label, Ui.text(c, distance + "   ·   " + checkpoint, 14, Ui.MUTED), 4);
            Ui.weight(row, label, 0);
            if (!route.builtIn) {
                String action = Routes.pending(c, route.id) == null
                        ? t(c, "Edit", "编辑") : t(c, "Resume edit", "继续编辑");
                Button edit = Ui.link(c, action);
                edit.setContentDescription(action + " " + route.name);
                edit.setOnClickListener(v -> edit(route));
                row.addView(edit);
            }
            add(card, row, 0);
            card.setFocusable(true);
            card.setOnClickListener(v -> {
                Routes.select(c, route);
                finishChange();
            });
            add(content, card, 10);
        }
        String text = Routes.pending(c, Routes.NEW) == null
                ? t(c, "Create route", "创建路线") : t(c, "Resume route draft", "继续创建路线");
        Button create = Ui.primary(c, text);
        create.setOnClickListener(v -> edit(null));
        Ui.weight(footer, create, 0);
        if (Routes.pending(c, Routes.NEW) == null) {
            Button paste = Ui.secondary(c, t(c, "Import text", "导入文本"));
            paste.setOnClickListener(v -> importText());
            Ui.weight(footer, paste, 8);
        }
    }

    private void importText() {
        LinearLayout pane = Ui.column(c);
        pane.setPadding(dp(c, 22), dp(c, 12), dp(c, 22), 0);
        add(pane, Ui.text(c, t(c, "Paste the complete text from Share route. Review the stops before saving a new copy.",
                "粘贴“分享路线”生成的完整文本，核对各站后再保存为新路线。"), 15, Ui.MUTED), 0);
        EditText field = Ui.input(c, t(c, "TrailDeck · Route name\n0 m · Start\n500 m · Finish",
                "TrailDeck · 路线名称\n0 m · 起点\n500 m · 终点"));
        field.setMinLines(4);
        field.setMaxLines(7);
        field.setGravity(Gravity.START | Gravity.TOP);
        field.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE
                | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        add(pane, field, 12);
        prompt = new AlertDialog.Builder(c).setTitle(t(c, "Import route", "导入路线"))
                .setView(Ui.scroll(pane))
                .setNegativeButton(t(c, "Cancel", "取消"), null)
                .setPositiveButton(t(c, "Review", "核对路线"), null).show();
        prompt.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            RouteDraft parsed = RouteText.read(field.getText().toString());
            if (parsed == null) {
                error(field, t(c, "Check the title, landmarks and distances. Start at 0 m.",
                        "请检查标题、地标和累计距离，起点应为 0 米。"));
                return;
            }
            prompt.dismiss();
            draft = parsed;
            editing = null;
            key = Routes.NEW;
            editor(-1);
        });
    }

    private void edit(Routes.Route route) {
        editing = route;
        key = route == null ? Routes.NEW : route.id;
        draft = Routes.pending(c, key);
        if (draft == null) draft = route == null ? RouteDraft.blank() : Routes.original(c, key);
        if (draft != null) editor(-1);
    }

    private void editor(int focus) {
        page(editing == null ? t(c, "New route", "新建路线") : t(c, "Edit route", "编辑路线"),
                t(c, "Back", "返回"));
        add(content, Ui.eyebrow(c, t(c, "Route name", "路线名称")), 4);
        name = input(t(c, "e.g. Riverside walk", "例如：河畔步道"), draft.name, RouteDraft.MAX_NAME);
        add(content, name, 6);
        add(content, Ui.text(c, t(c, "Enter meters from the start, in increasing order. Back keeps a draft.",
                "按顺序填写距起点的累计米数。返回时会保留草稿。"), 14, Ui.MUTED), 12);
        int last = draft.points.size() - 1;
        for (int i = 0; i <= last; i++) {
            if (i == last && draft.points.size() < RouteDraft.MAX_POINTS) {
                Button insert = Ui.secondary(c, t(c, "+ Add checkpoint", "＋ 添加检查点"));
                insert.setOnClickListener(v -> {
                    capture();
                    draft.points.add(last, new RouteDraft.Point("", "", ""));
                    editor(last);
                });
                add(content, insert, 14);
            }
            point(i, last);
        }
        if (editing != null) {
            Button remove = Ui.link(c, t(c, "Delete route", "删除路线"));
            remove.setTextColor(Ui.RED);
            remove.setOnClickListener(v -> confirm(t(c, "Delete route?", "删除路线？"),
                    editing.name + "\n\n" + t(c, "This removes the route and its progress. Notes and saved times stay on this device.",
                            "将删除该路线及其进度。笔记和已保存的计时会保留在本机。"),
                    t(c, "Delete", "删除"), () -> {
                        Routes.delete(c, editing);
                        finishChange();
                    }));
            add(content, remove, 14);
        }
        Button discard = Ui.link(c, t(c, "Discard", "放弃修改"));
        discard.setOnClickListener(v -> confirm(t(c, "Discard draft?", "放弃草稿？"),
                t(c, "Unsaved changes will be lost.", "未保存的修改将丢失。"),
                t(c, "Discard", "放弃"), () -> {
                    Routes.remember(c, key, null);
                    library();
                }));
        footer.addView(discard);
        Button save = Ui.primary(c, t(c, "Save route", "保存路线"));
        save.setOnClickListener(v -> save());
        Ui.weight(footer, save, 8);
        if (focus >= 0) {
            EditText target = fields.get(focus)[0];
            target.post(() -> {
                if (target.isAttachedToWindow()) target.requestFocus();
            });
        }
    }

    private void point(int i, int last) {
        RouteDraft.Point point = draft.points.get(i);
        LinearLayout card = Ui.card(c);
        LinearLayout title = Ui.row(c);
        title.setGravity(Gravity.CENTER_VERTICAL);
        String label = i == 0 ? t(c, "Start", "起点") : i == last ? t(c, "Finish", "终点")
                : t(c, "Checkpoint ", "检查点 ") + i;
        Ui.weight(title, Ui.eyebrow(c, label), 0);
        if (i > 0 && i < last) {
            Button remove = Ui.link(c, t(c, "Remove", "移除"));
            remove.setContentDescription(t(c, "Remove ", "移除") + label);
            remove.setOnClickListener(v -> {
                capture();
                Runnable drop = () -> {
                    draft.points.remove(i);
                    editor(i);
                };
                if (point.name.isEmpty() && point.instruction.isEmpty() && point.meters.isEmpty()) drop.run();
                else confirm(t(c, "Remove checkpoint?", "移除检查点？"), label + "  " + point.name,
                        t(c, "Remove", "移除"), drop);
            });
            title.addView(remove);
        }
        add(card, title, 0);
        LinearLayout row = Ui.row(c);
        row.setGravity(Gravity.CENTER_VERTICAL);
        EditText place = input(t(c, "Landmark", "地标名称"), point.name, RouteDraft.MAX_NAME);
        place.setHint(label + t(c, " landmark", "地标"));
        Ui.weight(row, place, 0);
        EditText meters = input(t(c, "Meters", "米数"), point.meters, 16);
        meters.setInputType(InputType.TYPE_CLASS_NUMBER);
        meters.setEnabled(i > 0);
        LinearLayout.LayoutParams size = new LinearLayout.LayoutParams(dp(c, 92), -2);
        size.leftMargin = dp(c, 8);
        row.addView(meters, size);
        add(card, row, 8);
        EditText cue = input(t(c, "Directions (optional)", "路线提示（可选）"), point.instruction, RouteDraft.MAX_CUE);
        cue.setSingleLine(false);
        cue.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE
                | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        cue.setMaxLines(5);
        add(card, cue, 8);
        fields.add(new EditText[] {place, meters, cue});
        add(content, card, 14);
    }

    private EditText input(String hint, String value, int max) {
        EditText edit = Ui.input(c, hint);
        edit.setSingleLine(true);
        edit.setImeOptions(EditorInfo.IME_ACTION_NEXT | EditorInfo.IME_FLAG_NO_EXTRACT_UI);
        edit.setFilters(new InputFilter[] {new InputFilter.LengthFilter(max)});
        edit.setText(value);
        return edit;
    }

    private void capture() {
        draft.name = name.getText().toString().replace('\n', ' ').replace('\r', ' ');
        for (int i = 0; i < fields.size(); i++) {
            EditText[] edits = fields.get(i);
            RouteDraft.Point point = draft.points.get(i);
            point.name = edits[0].getText().toString().replace('\n', ' ').replace('\r', ' ');
            point.meters = edits[1].getText().toString();
            point.instruction = edits[2].getText().toString();
        }
    }

    private void keepDraft() {
        capture();
        RouteDraft original = editing == null ? RouteDraft.blank() : Routes.original(c, key);
        Routes.remember(c, key, draft.matches(original) ? null : draft);
    }

    private void error(EditText field, String message) {
        field.requestFocus();
        field.setError(message);
        Toast.makeText(c, message, Toast.LENGTH_SHORT).show();
    }

    private void save() {
        capture();
        RouteDraft.Issue issue = draft.validate();
        if (issue != null) {
            if (issue.problem == RouteDraft.Problem.POINT_COUNT)
                error(name, t(c, "Include a start and a finish.", "请添加起点和终点。"));
            else if (issue.position == -1) error(name, t(c, "Enter a route name.", "请填写路线名称。"));
            else if (issue.problem == RouteDraft.Problem.POINT_NAME)
                error(fields.get(issue.position)[0], t(c, "Enter a landmark.", "请填写地标名称。"));
            else if (issue.problem == RouteDraft.Problem.CUE_LENGTH)
                error(fields.get(issue.position)[2], t(c, "Shorten the directions.", "请缩短路线提示。"));
            else if (issue.problem == RouteDraft.Problem.ORDER)
                error(fields.get(issue.position)[1], t(c, "Enter a distance greater than the previous one.", "累计米数须大于上一站。"));
            else error(fields.get(issue.position)[1], t(c, "Use whole meters up to 999999.", "请填写不超过 999999 的整数米数。"));
            return;
        }
        for (Routes.Route route : Routes.all(c)) {
            if (!route.id.equals(key) && route.name.equalsIgnoreCase(draft.name.trim())) {
                error(name, t(c, "A route already has this name.", "已有同名路线。"));
                return;
            }
        }
        Runnable apply = () -> {
            Routes.save(c, key, draft);
            finishChange();
        };
        if (editing != null && editing.index > 0 && !draft.samePath(Routes.original(c, key))) {
            confirm(t(c, "Reset progress?", "重置进度？"),
                    t(c, "The checkpoints changed. Saving will return this route to the start.",
                            "检查点已更改。保存后，这条路线将回到起点。"),
                    t(c, "Save and reset", "保存并重置"), apply);
        } else apply.run();
    }

    private void confirm(String title, String body, String action, Runnable confirmed) {
        prompt = new AlertDialog.Builder(c).setTitle(title).setMessage(body)
                .setNegativeButton(t(c, "Cancel", "取消"), null)
                .setPositiveButton(action, (dialog, which) -> confirmed.run()).show();
    }

    private void finishChange() {
        draft = null;
        dismiss();
        changed.run();
    }
}
