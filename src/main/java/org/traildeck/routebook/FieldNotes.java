package org.traildeck.routebook;

import android.app.AlertDialog;
import android.content.Context;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputFilter;
import android.text.InputType;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.text.format.DateFormat;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.fragment.app.Fragment;

import java.util.Date;
import java.util.List;
import java.util.Locale;

import static org.traildeck.routebook.Ui.t;

public class FieldNotes extends Fragment {
    private static final int PAGE_SIZE = 20;
    private NoteStore store;
    private LinearLayout page;
    private ScrollView scroll;
    private String[] tags;
    private String query = "";
    private EditText editor;
    private NoteStore.Note editing;
    private OnBackPressedCallback back;
    private AlertDialog dialog;

    @Override public View onCreateView(LayoutInflater inflater, ViewGroup parent, Bundle saved) {
        Context c = requireContext();
        store = new NoteStore(c.getSharedPreferences("route-notes", Context.MODE_PRIVATE),
                Routes.meadow(c).name);
        tags = new String[]{t(c, "No tag", "无标签"), t(c, "Trail", "路况"),
                t(c, "Weather", "天气"), t(c, "Wildlife", "动植物"), t(c, "Gear", "装备")};
        page = Ui.page(c);
        page.setFocusableInTouchMode(true);
        scroll = Ui.scroll(page);
        if (saved != null) query = saved.getString("query", "");
        return scroll;
    }

    @Override public void onViewCreated(View view, Bundle saved) {
        back = new OnBackPressedCallback(false) {
            @Override public void handleOnBackPressed() { cancel(); }
        };
        requireActivity().getOnBackPressedDispatcher().addCallback(getViewLifecycleOwner(), back);
        NoteStore.Note draft = store.draft();
        if (draft != null) edit(draft);
        else showJournal();
    }

    private void clearPage() {
        InputMethodManager keyboard = (InputMethodManager)
                requireContext().getSystemService(Context.INPUT_METHOD_SERVICE);
        if (keyboard != null && page.getWindowToken() != null) {
            keyboard.hideSoftInputFromWindow(page.getWindowToken(), 0);
        }
        page.requestFocus();
        page.removeAllViews();
        scroll.scrollTo(0, 0);
    }

    private void showJournal() {
        Context c = requireContext();
        editing = null;
        editor = null;
        back.setEnabled(false);
        clearPage();
        Ui.add(page, Ui.heading(c, t(c, "Field notes", "徒步笔记"), 30), 0);
        Button add = Ui.primary(c, t(c, "Add note", "新建笔记"));
        add.setOnClickListener(v -> {
            Routes.Route route = Routes.current(c);
            edit(store.newNote(route.name, route.cues.get(route.index).name));
        });
        Ui.add(page, add, 14);
        List<NoteStore.Note> notes = store.all();
        if (notes.isEmpty()) {
            LinearLayout empty = Ui.card(c);
            Ui.add(empty, Ui.eyebrow(c, t(c, "Your journal", "我的日志")), 0);
            Ui.add(empty, Ui.heading(c, t(c, "What caught your eye?", "沿途有什么发现？"), 21), 8);
            Ui.add(empty, Ui.text(c, t(c, "Write about a muddy turn or a bird you spotted. "
                    + "Each note keeps the route and checkpoint where you wrote it.",
                    "记下泥泞的弯道或偶遇的飞鸟。笔记会自动记录创建时的路线和检查点。"),
                    16, Ui.MUTED), 8);
            Ui.add(page, empty, 16);
            return;
        }

        EditText search = Ui.input(c, t(c, "Search notes, places or tags", "搜索笔记、地点或标签"));
        search.setSingleLine(true);
        search.setFilters(new InputFilter[]{new InputFilter.LengthFilter(200)});
        search.setText(query);
        Ui.add(page, search, 12);
        LinearLayout results = Ui.column(c);
        Ui.add(page, results, 0);
        showResults(results, notes, PAGE_SIZE);
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void afterTextChanged(Editable s) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                query = s.toString();
                showResults(results, notes, PAGE_SIZE);
            }
        });
    }

    private void showResults(LinearLayout results, List<NoteStore.Note> notes, int limit) {
        Context c = requireContext();
        results.removeAllViews();
        String term = query.trim().toLowerCase(Locale.ROOT);
        int count = 0;
        for (NoteStore.Note note : notes) {
            if (!term.isEmpty() && !searchText(note).toLowerCase(Locale.ROOT).contains(term)) continue;
            if (++count > limit) {
                Button more = Ui.secondary(c, t(c, "Show more notes", "显示更多笔记"));
                more.setOnClickListener(v -> showResults(results, notes, limit + PAGE_SIZE));
                Ui.add(results, more, 12);
                break;
            }
            LinearLayout card = Ui.card(c);
            Ui.add(card, Ui.eyebrow(c, metadata(c, note)), 0);
            Ui.add(card, Ui.heading(c, note.place.isEmpty() ? note.route : note.place, 20), 5);
            if (!note.place.isEmpty()) Ui.add(card, Ui.text(c, note.route, 14, Ui.MUTED), 2);
            TextView body = Ui.text(c, note.body, 17, Ui.INK);
            body.setMaxLines(5);
            body.setEllipsize(TextUtils.TruncateAt.END);
            Ui.add(card, body, 10);
            LinearLayout actions = Ui.row(c);
            Button open = Ui.secondary(c, t(c, "View & edit", "查看与编辑"));
            open.setOnClickListener(v -> edit(note));
            Button share = Ui.link(c, t(c, "Share", "分享"));
            share.setOnClickListener(v -> Ui.share(c, note.route,
                    note.route + (note.place.isEmpty() ? "" : " · " + note.place)
                            + "\n" + metadata(c, note) + "\n\n" + note.body));
            Ui.weight(actions, open, 0);
            Ui.weight(actions, share, 8);
            Ui.add(card, actions, 12);
            Ui.add(results, card, 14);
        }
        if (count == 0) {
            Ui.add(results, Ui.text(c, t(c, "No notes match this search.", "没有匹配的笔记。"),
                    16, Ui.MUTED), 16);
        }
    }

    private String searchText(NoteStore.Note note) {
        return note.route + "\n" + note.place + "\n" + note.body + "\n" + tags[note.tag];
    }

    private String metadata(Context c, NoteStore.Note note) {
        String stamp;
        if (note.created == 0) {
            stamp = t(c, "From 1.2", "导入自 1.2");
        } else {
            Date date = new Date(note.created);
            stamp = DateFormat.getDateFormat(c).format(date) + "  "
                    + DateFormat.getTimeFormat(c).format(date);
        }
        return note.tag == 0 ? stamp : tags[note.tag] + " · " + stamp;
    }

    private void edit(NoteStore.Note note) {
        Context c = requireContext();
        clearPage();
        editing = note;
        back.setEnabled(true);
        boolean existing = store.get(note.id) != null;
        Ui.add(page, Ui.heading(c, existing ? t(c, "Edit note", "编辑笔记")
                : t(c, "New note", "新建笔记"), 30), 0);
        Ui.add(page, Ui.text(c, note.route + (note.place.isEmpty() ? "" : " · " + note.place),
                16, Ui.GREEN), 6);
        editor = Ui.input(c, t(c, "What did you notice?", "记录沿途的发现…"));
        editor.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE
                | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        editor.setSingleLine(false);
        editor.setGravity(Gravity.TOP | Gravity.START);
        editor.setMinLines(4);
        editor.setText(note.body);
        Ui.add(page, editor, 16);
        String tagFormat = t(c, "Tag · %s", "标签 · %s");
        Button tag = Ui.secondary(c, String.format(tagFormat, tags[note.tag]));
        tag.setOnClickListener(v -> dialog = new AlertDialog.Builder(c)
                .setTitle(t(c, "Choose a tag", "选择标签"))
                .setSingleChoiceItems(tags, editing.tag, (d, which) -> {
                    editing = editing.withText(editor.getText().toString(), which);
                    tag.setText(String.format(tagFormat, tags[which]));
                    d.dismiss();
                }).setNegativeButton(t(c, "Cancel", "取消"), null).show());
        Ui.add(page, tag, 12);
        LinearLayout actions = Ui.row(c);
        Button cancel = Ui.secondary(c, t(c, "Cancel", "取消"));
        cancel.setOnClickListener(v -> cancel());
        Button save = Ui.primary(c, t(c, "Save note", "保存笔记"));
        save.setOnClickListener(v -> {
            NoteStore.Note updated = currentDraft();
            if (updated.body.trim().isEmpty()) {
                editor.setError(t(c, "Write a note before saving.", "请输入笔记内容。"));
                editor.requestFocus();
                return;
            }
            store.save(updated);
            query = "";
            showJournal();
            Toast.makeText(c, t(c, "Note saved", "笔记已保存"), Toast.LENGTH_SHORT).show();
        });
        Ui.weight(actions, cancel, 0);
        Ui.weight(actions, save, 8);
        Ui.add(page, actions, 14);
        if (existing) {
            Button delete = Ui.link(c, t(c, "Delete note", "删除笔记"));
            delete.setTextColor(Ui.RED);
            delete.setOnClickListener(v -> dialog = new AlertDialog.Builder(c)
                    .setTitle(t(c, "Delete this note?", "删除这条笔记？"))
                    .setMessage(t(c, "This also removes unsaved edits.", "未保存的改动也会被删除。"))
                    .setNegativeButton(t(c, "Cancel", "取消"), null)
                    .setPositiveButton(t(c, "Delete", "删除"), (d, which) -> {
                        store.delete(note);
                        showJournal();
                    }).show());
            Ui.add(page, delete, 12);
        }
    }

    private NoteStore.Note currentDraft() {
        return editing.withText(editor.getText().toString(), editing.tag);
    }

    private void cancel() {
        Context c = requireContext();
        NoteStore.Note draft = currentDraft();
        NoteStore.Note original = store.get(draft.id);
        boolean changed = original == null ? !draft.body.isEmpty() || draft.tag != 0
                : !original.body.equals(draft.body) || original.tag != draft.tag;
        if (!changed) {
            discard();
            return;
        }
        dialog = new AlertDialog.Builder(c)
                .setTitle(t(c, "Discard changes?", "放弃修改？"))
                .setNegativeButton(t(c, "Keep writing", "继续编辑"), null)
                .setPositiveButton(t(c, "Discard", "放弃"), (d, which) -> discard()).show();
    }

    private void discard() {
        store.discardDraft();
        showJournal();
    }

    @Override public void onPause() {
        if (editor != null) store.saveDraft(currentDraft());
        super.onPause();
    }

    @Override public void onSaveInstanceState(Bundle saved) {
        saved.putString("query", query);
        super.onSaveInstanceState(saved);
    }

    @Override public void onDestroyView() {
        if (dialog != null) dialog.dismiss();
        dialog = null;
        editor = null;
        page = null;
        scroll = null;
        back = null;
        super.onDestroyView();
    }
}
