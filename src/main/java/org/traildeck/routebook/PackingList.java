package org.traildeck.routebook;

import android.app.AlertDialog;
import android.content.Context;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.text.InputFilter;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.fragment.app.Fragment;

import java.util.LinkedHashMap;

import static org.traildeck.routebook.Ui.add;
import static org.traildeck.routebook.Ui.t;

public class PackingList extends Fragment {
    private PackStore store;
    private ScrollView scroll;
    private LinearLayout list;
    private TextView summary;
    private ProgressBar progress;
    private Button reset;
    private Button share;
    private AlertDialog dialog;
    private String editorId;
    private EditText input;

    @Override public View onCreateView(LayoutInflater inflater, ViewGroup parent, Bundle state) {
        Context c = requireContext();
        LinkedHashMap<String, String> basics = new LinkedHashMap<>();
        basics.put("water", t(c, "Water bottle", "水壶"));
        basics.put("food", t(c, "Trail snacks", "路餐和零食"));
        basics.put("map", t(c, "Route map", "路线地图"));
        basics.put("shell", t(c, "Rain jacket", "防雨外套"));
        basics.put("phone", t(c, "Charged phone", "已充电的手机"));
        basics.put("kit", t(c, "First aid kit", "急救包"));
        store = new PackStore(c.getSharedPreferences("packing-list", Context.MODE_PRIVATE), basics);

        LinearLayout page = Ui.page(c);
        scroll = Ui.scroll(page);
        add(page, Ui.heading(c, t(c, "Packing list", "行装清单"), 30), 0);
        LinearLayout overview = Ui.card(c);
        summary = Ui.heading(c, "", 21);
        summary.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        add(overview, summary, 0);
        progress = new ProgressBar(c, null, android.R.attr.progressBarStyleHorizontal);
        progress.setProgressTintList(ColorStateList.valueOf(Ui.GREEN));
        progress.setProgressBackgroundTintList(ColorStateList.valueOf(Ui.MINT));
        progress.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        add(overview, progress, 6);
        add(overview, Ui.text(c, t(c, "One list for all your routes.", "所有路线共用这份清单。"),
                15, Ui.MUTED), 6);
        add(page, overview, 14);

        LinearLayout actions = Ui.row(c);
        Button create = Ui.primary(c, t(c, "Add item", "添加物品"));
        create.setOnClickListener(v -> edit(null, ""));
        share = Ui.secondary(c, t(c, "Share", "分享"));
        share.setOnClickListener(v -> {
            String title = t(c, "TrailDeck · Packing list", "TrailDeck · 行装清单");
            Ui.share(c, title, store.asText(title));
        });
        Ui.weight(actions, create, 0);
        Ui.weight(actions, share, 8);
        add(page, actions, 14);
        list = Ui.card(c);
        int x = Ui.dp(c, 12), y = Ui.dp(c, 4);
        list.setPadding(x, y, x, y);
        add(page, list, 14);
        reset = Ui.link(c, t(c, "Reset checks", "清空勾选"));
        reset.setOnClickListener(v -> confirmReset());
        add(page, reset, 8);
        renderItems();
        return scroll;
    }

    @Override public void onViewCreated(View view, Bundle saved) {
        if (saved == null || !saved.containsKey("editor")) return;
        String id = saved.getString("editor", "");
        String text = saved.getString("text", "");
        if (id.isEmpty()) {
            edit(null, text);
        } else {
            for (PackStore.Item item : store.items) {
                if (id.equals(item.id)) edit(item, text);
            }
        }
    }

    private void renderItems() {
        Context c = requireContext();
        list.removeAllViews();
        list.setVisibility(store.items.isEmpty() ? View.GONE : View.VISIBLE);
        for (PackStore.Item item : store.items) {
            if (list.getChildCount() > 0) {
                View divider = new View(c);
                divider.setBackgroundColor(Ui.LINE);
                list.addView(divider, -1, 1);
            }
            LinearLayout row = Ui.row(c);
            CheckBox check = new CheckBox(c);
            check.setText(item.name);
            check.setTextSize(17);
            check.setTextColor(Ui.INK);
            check.setButtonTintList(ColorStateList.valueOf(Ui.GREEN));
            check.setMinHeight(Ui.dp(c, 52));
            check.setPadding(Ui.dp(c, 6), Ui.dp(c, 8), 0, Ui.dp(c, 8));
            check.setChecked(item.checked);
            check.setOnCheckedChangeListener((button, value) -> {
                store.check(item, value);
                updateProgress();
            });
            Ui.weight(row, check, 0);
            Button change = Ui.link(c, t(c, "Edit", "编辑"));
            change.setContentDescription(t(c, "Edit ", "编辑") + item.name);
            change.setMinWidth(Ui.dp(c, 56));
            change.setOnClickListener(v -> edit(item, item.name));
            row.addView(change, -2, -2);
            add(list, row, 0);
        }
        updateProgress();
    }

    private void updateProgress() {
        Context c = requireContext();
        int packed = store.packed(), size = store.items.size();
        String count = packed + " / " + size;
        if (size == 0) summary.setText(t(c, "Add your first item", "添加第一件物品"));
        else if (size == packed) summary.setText(String.format(t(c, "All packed · %s", "全部已装好 · %s"), count));
        else summary.setText(t(c, count + " packed", "已装好 " + count + " 件"));
        progress.setMax(Math.max(1, size));
        progress.setProgress(packed);
        reset.setEnabled(packed > 0);
        share.setEnabled(size > 0);
    }

    private void edit(PackStore.Item item, String text) {
        Context c = requireContext();
        editorId = item == null ? "" : item.id;
        LinearLayout form = Ui.column(c);
        int x = Ui.dp(c, 22);
        form.setPadding(x, Ui.dp(c, 12), x, 0);
        input = Ui.input(c, t(c, "Item name", "物品名称"));
        input.setSingleLine(true);
        input.setFilters(new InputFilter[]{new InputFilter.LengthFilter(80)});
        input.setText(text);
        input.setSelection(input.length());
        input.setImeOptions(EditorInfo.IME_ACTION_DONE);
        add(form, input, 0);
        AlertDialog.Builder builder = new AlertDialog.Builder(c)
                .setTitle(item == null ? t(c, "Add item", "添加物品") : t(c, "Edit item", "编辑物品"))
                .setView(form)
                .setNegativeButton(t(c, "Cancel", "取消"), null)
                .setPositiveButton(item == null ? t(c, "Add", "添加") : t(c, "Save", "保存"), null);
        if (item != null) {
            builder.setNeutralButton(t(c, "Remove", "移除"), (d, which) -> confirmRemove(item));
        }
        AlertDialog editor = builder.show();
        dialog = editor;
        EditText field = input;
        editor.setOnDismissListener(d -> {
            if (input == field) input = null;
        });
        Button save = editor.getButton(AlertDialog.BUTTON_POSITIVE);
        save.setOnClickListener(v -> {
            String name = input.getText().toString().replace('\n', ' ').replace('\r', ' ').trim();
            if (name.isEmpty()) {
                input.setError(t(c, "Enter an item name", "请填写物品名称"));
                return;
            }
            if (item == null) store.add(name);
            else store.rename(item, name);
            editor.dismiss();
            renderItems();
            if (item == null) {
                ScrollView current = scroll;
                current.post(() -> current.fullScroll(View.FOCUS_DOWN));
            }
        });
        input.setOnEditorActionListener((v, action, event) ->
                action == EditorInfo.IME_ACTION_DONE && save.performClick());
    }

    private void confirmRemove(PackStore.Item item) {
        Context c = requireContext();
        dialog = new AlertDialog.Builder(c)
                .setTitle(t(c, "Remove item?", "移除物品？"))
                .setMessage(item.name)
                .setNegativeButton(t(c, "Cancel", "取消"), null)
                .setPositiveButton(t(c, "Remove", "移除"), (d, which) -> {
                    store.remove(item);
                    renderItems();
                }).show();
    }

    private void confirmReset() {
        Context c = requireContext();
        dialog = new AlertDialog.Builder(c)
                .setTitle(t(c, "Reset checks?", "清空勾选？"))
                .setMessage(t(c, "Keep every item and uncheck the whole list.", "保留全部物品，取消所有勾选。"))
                .setNegativeButton(t(c, "Cancel", "取消"), null)
                .setPositiveButton(t(c, "Reset", "清空勾选"), (d, which) -> {
                    store.resetChecks();
                    renderItems();
                    scroll.scrollTo(0, 0);
                }).show();
    }

    @Override public void onSaveInstanceState(Bundle state) {
        if (input != null && dialog != null && dialog.isShowing()) {
            state.putString("editor", editorId);
            state.putString("text", input.getText().toString());
        }
        super.onSaveInstanceState(state);
    }

    @Override public void onDestroyView() {
        if (dialog != null) dialog.dismiss();
        dialog = null;
        input = null;
        scroll = null;
        progress = null;
        summary = null;
        reset = null;
        share = null;
        list = null;
        super.onDestroyView();
    }
}
