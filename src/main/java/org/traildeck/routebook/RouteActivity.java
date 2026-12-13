package org.traildeck.routebook;

import android.os.Bundle;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;

public class RouteActivity extends FragmentActivity {
    private static final int BOOK_CONTAINER = 0x51a7;
    private String section;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout shell = new LinearLayout(this);
        shell.setOrientation(LinearLayout.VERTICAL);
        LinearLayout tabs = new LinearLayout(this);
        shell.addView(tabs);
        addTab(tabs, "Route", "route");
        addTab(tabs, "Splits", "splits");
        addTab(tabs, "Notes", "notes");
        FrameLayout frame = new FrameLayout(this);
        frame.setId(BOOK_CONTAINER);
        shell.addView(frame, new LinearLayout.LayoutParams(-1, 0, 1f));
        setContentView(shell);
        if (state == null) open("route");
        else section = state.getString("section", "route");
    }

    private void addTab(LinearLayout tabs, String title, String id) {
        Button tab = new Button(this);
        tab.setText(title);
        tab.setAllCaps(false);
        tabs.addView(tab, new LinearLayout.LayoutParams(0, -2, 1f));
        tab.setOnClickListener(v -> open(id));
    }

    private void open(String id) {
        if (id.equals(section)) return;
        FragmentManager fm = getSupportFragmentManager();
        FragmentTransaction change = fm.beginTransaction();
        Fragment previous = section == null ? null : fm.findFragmentByTag(section);
        if (previous != null) change.detach(previous);
        Fragment next = fm.findFragmentByTag(id);
        if (next == null) {
            if ("splits".equals(id)) next = new SplitWatch();
            else if ("notes".equals(id)) next = new FieldNotes();
            else next = new CueSheet();
            change.add(BOOK_CONTAINER, next, id);
        } else {
            change.attach(next);
        }
        change.commitNow();
        section = id;
    }

    @Override public void onSaveInstanceState(Bundle state) {
        state.putString("section", section);
        super.onSaveInstanceState(state);
    }
}