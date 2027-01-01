package org.traildeck.routebook;

import android.content.Context;
import android.content.res.Configuration;
import java.util.Locale;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;

import static org.traildeck.routebook.Ui.*;

public class RouteActivity extends FragmentActivity {
    private static final int BOOK_CONTAINER = 0x51a7;
    private static final String[] SECTIONS = {"route", "splits", "notes", "pack"};
    private static final int[] ICONS = {R.drawable.ic_route, R.drawable.ic_splits, R.drawable.ic_notes, R.drawable.ic_pack};
    private final TextView[] nav = new TextView[SECTIONS.length];
    private String section;
    private Button routes;

    @Override protected void attachBaseContext(Context base) {
        Configuration config = new Configuration(base.getResources().getConfiguration());
        config.setLocale(Locale.ENGLISH);
        super.attachBaseContext(base.createConfigurationContext(config));
    }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout shell = column(this);
        shell.setFitsSystemWindows(true);
        shell.setBackgroundColor(PAPER);
        shell.addView(header(), -1, -2);
        FrameLayout frame = new FrameLayout(this);
        frame.setId(BOOK_CONTAINER);
        shell.addView(frame, new LinearLayout.LayoutParams(-1, 0, 1));
        View rule = new View(this);
        rule.setBackgroundColor(LINE);
        shell.addView(rule, -1, 1);
        shell.addView(bottomBar(), -1, -2);
        setContentView(shell);
        String saved = state == null ? null : state.getString("section");
        if (saved != null && getSupportFragmentManager().findFragmentByTag(saved) != null) {
            section = saved;
            updateBar();
        } else open("route");
    }

    private LinearLayout header() {
        LinearLayout bar = row(this);
        int inset = dp(this, Math.max(12, (getResources().getConfiguration().screenWidthDp - 620) / 2));
        bar.setPadding(inset, dp(this, 3), inset, dp(this, 3));
        ImageView logo = new ImageView(this);
        logo.setImageResource(R.drawable.trail_mark);
        bar.addView(logo, dp(this, 32), dp(this, 32));
        boolean compact = getResources().getConfiguration().screenWidthDp < 350
                || getResources().getConfiguration().fontScale > 1.15f;
        TextView title = heading(this, "TrailDeck", compact ? 17 : 21);
        title.setMaxLines(1);
        if (android.os.Build.VERSION.SDK_INT >= 26)
            title.setAutoSizeTextTypeUniformWithConfiguration(12, 21, 1, android.util.TypedValue.COMPLEX_UNIT_SP);
        weight(bar, title, 8);
        routes = link(this, "My routes");
        if (!compact) routes.setCompoundDrawablesWithIntrinsicBounds(R.drawable.ic_layers, 0, 0, 0);
        routes.setCompoundDrawablePadding(dp(this, 6));
        routes.setOnClickListener(v -> {
            Fragment f = getSupportFragmentManager().findFragmentByTag("route");
            if (f instanceof CueSheet) ((CueSheet) f).showLibrary();
        });
        bar.addView(routes, -2, -2);
        return bar;
    }

    private LinearLayout bottomBar() {
        String[] labels = {"Route", "Splits",
                "Notes", "Pack"};
        LinearLayout bar = row(this);
        bar.setBackgroundColor(WHITE);
        int pad = dp(this, 6);
        bar.setPadding(pad, pad, pad, pad);
        for (int i = 0; i < SECTIONS.length; i++) {
            String id = SECTIONS[i];
            TextView tab = heading(this, labels[i], 12);
            tab.setGravity(Gravity.CENTER);
            tab.setCompoundDrawablePadding(dp(this, 3));
            tab.setPadding(0, pad, 0, pad);
            tab.setMinimumHeight(dp(this, 52));
            tab.setFocusable(true);
            tab.setOnClickListener(v -> open(id));
            weight(bar, tab, i == 0 ? 0 : 4);
            nav[i] = tab;
        }
        return bar;
    }

    private void updateBar() {
        routes.setVisibility("route".equals(section) ? View.VISIBLE : View.GONE);
        for (int i = 0; i < nav.length; i++) {
            boolean selected = SECTIONS[i].equals(section);
            int color = selected ? GREEN : MUTED;
            TextView tab = nav[i];
            tab.setSelected(selected);
            Drawable icon = getDrawable(ICONS[i]).mutate();
            icon.setTint(color);
            tab.setCompoundDrawablesWithIntrinsicBounds(null, icon, null, null);
            tab.setTextColor(color);
            tab.setBackground(ripple(this, selected ? MINT : WHITE, 16));
        }
    }

    private void open(String id) {
        if (id.equals(section)) return;
        FragmentManager fm = getSupportFragmentManager();
        if (fm.isStateSaved()) return;
        View focused = getCurrentFocus();
        if (focused != null) {
            ((InputMethodManager) getSystemService(INPUT_METHOD_SERVICE))
                    .hideSoftInputFromWindow(focused.getWindowToken(), 0);
            focused.clearFocus();
        }
        FragmentTransaction change = fm.beginTransaction();
        Fragment previous = section == null ? null : fm.findFragmentByTag(section);
        if (previous != null) change.detach(previous);
        Fragment next = fm.findFragmentByTag(id);
        if (next == null) {
            if ("splits".equals(id)) next = new SplitWatch();
            else if ("notes".equals(id)) next = new FieldNotes();
            else if ("pack".equals(id)) next = new PackingList();
            else next = new CueSheet();
            change.add(BOOK_CONTAINER, next, id);
        } else change.attach(next);
        change.commitNow();
        section = id;
        updateBar();
    }

    @Override public void onSaveInstanceState(Bundle state) {
        state.putString("section", section);
        super.onSaveInstanceState(state);
    }
}
