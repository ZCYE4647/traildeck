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
        page("My routes", "Close");
        String current = Routes.current(c).id;
        boolean samples = false;
        boolean mine = false;
        for (Routes.Route route : Routes.all(c)) {
            if (route.builtIn && !samples) {
                add(content, Ui.eyebrow(c, "Sample routes"), 6);
                samples = true;
            } else if (!route.builtIn && !mine) {
                add(content, Ui.eyebrow(c, "Saved on this device"), 24);
                mine = true;
            }
            LinearLayout card = Ui.card(c);
            boolean selected = current.equals(route.id);
            card.setBackground(Ui.ripple(c, selected ? Ui.MINT : Ui.WHITE, 20));
            LinearLayout row = Ui.row(c);
            row.setGravity(Gravity.CENTER_VERTICAL);
            LinearLayout label = Ui.column(c);
            if (selected) add(label, Ui.eyebrow(c, "Current"), 0);
            add(label, Ui.heading(c, route.name, 20), selected ? 4 : 0);
            int count = route.cues.size();
            String distance = Ui.distance(c, route.cues.get(count - 1).meters);
            String checkpoint = "Card " + (route.index + 1) + " / " + count;
            add(label, Ui.text(c, distance + "   ·   " + checkpoint, 14, Ui.MUTED), 4);
            Ui.weight(row, label, 0);
            if (!route.builtIn) {
                String action = Routes.pending(c, route.id) == null
                        ? "Edit" : "Resume edit";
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
                ? "Create route" : "Resume route draft";
        Button create = Ui.primary(c, text);
        create.setOnClickListener(v -> edit(null));
        Ui.weight(footer, create, 0);
        if (Routes.pending(c, Routes.NEW) == null) {
            Button paste = Ui.secondary(c, "Import text");
            paste.setOnClickListener(v -> importText());
            Ui.weight(footer, paste, 8);
        }
    }

    private void importText() {
        LinearLayout pane = Ui.column(c);
        pane.setPadding(dp(c, 22), dp(c, 12), dp(c, 22), 0);
        add(pane, Ui.text(c, "Paste the complete text from Share route. Review the stops before saving a new copy.", 15, Ui.MUTED), 0);
        EditText field = Ui.input(c, "TrailDeck · Route name\n0 m · Start\n500 m · Finish");
        field.setMinLines(4);
        field.setMaxLines(7);
        field.setGravity(Gravity.START | Gravity.TOP);
        field.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE
                | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        add(pane, field, 12);
        prompt = new AlertDialog.Builder(c).setTitle("Import route")
                .setView(Ui.scroll(pane))
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Review", null).show();
        prompt.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            RouteDraft parsed = RouteText.read(field.getText().toString());
            if (parsed == null) {
                error(field, "Check the title, landmarks and distances. Start at 0 m.");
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
        page(editing == null ? "New route" : "Edit route",
                "Back");
        add(content, Ui.eyebrow(c, "Route name"), 4);
        name = input("e.g. Riverside walk", draft.name, RouteDraft.MAX_NAME);
        add(content, name, 6);
        add(content, Ui.text(c, "Enter meters from the start, in increasing order. Back keeps a draft.", 14, Ui.MUTED), 12);
        int last = draft.points.size() - 1;
        for (int i = 0; i <= last; i++) {
            if (i == last && draft.points.size() < RouteDraft.MAX_POINTS) {
                Button insert = Ui.secondary(c, "+ Add checkpoint");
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
            Button remove = Ui.link(c, "Delete route");
            remove.setTextColor(Ui.RED);
            remove.setOnClickListener(v -> confirm("Delete route?",
                    editing.name + "\n\n" + "This removes the route and its progress. Notes and saved times stay on this device.",
                    "Delete", () -> {
                        Routes.delete(c, editing);
                        finishChange();
                    }));
            add(content, remove, 14);
        }
        Button discard = Ui.link(c, "Discard");
        discard.setOnClickListener(v -> confirm("Discard draft?",
                "Unsaved changes will be lost.",
                "Discard", () -> {
                    Routes.remember(c, key, null);
                    library();
                }));
        footer.addView(discard);
        Button save = Ui.primary(c, "Save route");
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
        String label = i == 0 ? "Start" : i == last ? "Finish"
                : "Checkpoint " + i;
        Ui.weight(title, Ui.eyebrow(c, label), 0);
        if (i > 0 && i < last) {
            Button remove = Ui.link(c, "Remove");
            remove.setContentDescription("Remove " + label);
            remove.setOnClickListener(v -> {
                capture();
                Runnable drop = () -> {
                    draft.points.remove(i);
                    editor(i);
                };
                if (point.name.isEmpty() && point.instruction.isEmpty() && point.meters.isEmpty()) drop.run();
                else confirm("Remove checkpoint?", label + "  " + point.name,
                        "Remove", drop);
            });
            title.addView(remove);
        }
        add(card, title, 0);
        LinearLayout row = Ui.row(c);
        row.setGravity(Gravity.CENTER_VERTICAL);
        EditText place = input("Landmark", point.name, RouteDraft.MAX_NAME);
        place.setHint(label + " landmark");
        Ui.weight(row, place, 0);
        EditText meters = input("Meters", point.meters, 16);
        meters.setInputType(InputType.TYPE_CLASS_NUMBER);
        meters.setEnabled(i > 0);
        LinearLayout.LayoutParams size = new LinearLayout.LayoutParams(dp(c, 92), -2);
        size.leftMargin = dp(c, 8);
        row.addView(meters, size);
        add(card, row, 8);
        EditText cue = input("Directions (optional)", point.instruction, RouteDraft.MAX_CUE);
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
                error(name, "Include a start and a finish.");
            else if (issue.position == -1) error(name, "Enter a route name.");
            else if (issue.problem == RouteDraft.Problem.POINT_NAME)
                error(fields.get(issue.position)[0], "Enter a landmark.");
            else if (issue.problem == RouteDraft.Problem.CUE_LENGTH)
                error(fields.get(issue.position)[2], "Shorten the directions.");
            else if (issue.problem == RouteDraft.Problem.ORDER)
                error(fields.get(issue.position)[1], "Enter a distance greater than the previous one.");
            else error(fields.get(issue.position)[1], "Use whole meters up to 999999.");
            return;
        }
        for (Routes.Route route : Routes.all(c)) {
            if (!route.id.equals(key) && route.name.equalsIgnoreCase(draft.name.trim())) {
                error(name, "A route already has this name.");
                return;
            }
        }
        Runnable apply = () -> {
            Routes.save(c, key, draft);
            finishChange();
        };
        if (editing != null && editing.index > 0 && !draft.samePath(Routes.original(c, key))) {
            confirm("Reset progress?",
                    "The checkpoints changed. Saving will return this route to the start.",
                    "Save and reset", apply);
        } else apply.run();
    }

    private void confirm(String title, String body, String action, Runnable confirmed) {
        prompt = new AlertDialog.Builder(c).setTitle(title).setMessage(body)
                .setNegativeButton("Cancel", null)
                .setPositiveButton(action, (dialog, which) -> confirmed.run()).show();
    }

    private void finishChange() {
        draft = null;
        dismiss();
        changed.run();
    }
}
