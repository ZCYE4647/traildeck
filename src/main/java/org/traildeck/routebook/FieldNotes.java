package org.traildeck.routebook;

import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.fragment.app.Fragment;

public class FieldNotes extends Fragment {
    private String draft;
    private EditText editor;

    @Override public void onAttach(Context context) {
        super.onAttach(context);
        setRetainInstance(true);
    }

    @Override public void onCreate(Bundle saved) {
        super.onCreate(saved);
        if (saved != null) draft = saved.getString("draft");
    }

    @Override public View onCreateView(LayoutInflater inflater, ViewGroup parent, Bundle state) {
        Context context = getActivity();
        LinearLayout page = new LinearLayout(context);
        page.setOrientation(LinearLayout.VERTICAL);
        int margin = (int) (20 * getResources().getDisplayMetrics().density);
        page.setPadding(margin, margin, margin, margin);
        TextView title = new TextView(context);
        title.setText("Course observations");
        title.setTextSize(30);
        page.addView(title);
        editor = new EditText(context);
        editor.setMinLines(3);
        editor.setHint("Record a missing marker or a change of terrain");
        String last = context.getSharedPreferences("route-notes", 0).getString("note", "");
        editor.setText(draft == null ? last : draft);
        page.addView(editor);
        TextView status = new TextView(context);
        Button save = new Button(context);
        save.setText("Save field note");
        save.setOnClickListener(v -> {
            draft = editor.getText().toString();
            context.getSharedPreferences("route-notes", 0).edit().putString("note", draft).apply();
            status.setText("Saved in this route book");
        });
        page.addView(save);
        page.addView(status);
        return page;
    }

    @Override public void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        state.putString("draft", editor == null ? draft : editor.getText().toString());
    }

    @Override public void onDestroyView() {
        draft = editor.getText().toString();
        editor = null;
        super.onDestroyView();
    }
}