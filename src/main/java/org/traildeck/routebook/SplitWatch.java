package org.traildeck.routebook;

import android.os.Bundle;
import android.os.SystemClock;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.fragment.app.Fragment;
import java.util.Locale;

public class SplitWatch extends Fragment {
    private long start;
    private int laps;
    private String results = "";

    @Override public void onCreate(Bundle saved) {
        super.onCreate(saved);
        setRetainInstance(true);
        if (saved != null) {
            start = saved.getLong("start");
            laps = saved.getInt("laps");
            results = saved.getString("results", "");
        }
    }

    @Override public void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        state.putLong("start", start);
        state.putInt("laps", laps);
        state.putString("results", results);
    }

    @Override public View onCreateView(LayoutInflater inflater, ViewGroup parent, Bundle state) {
        LinearLayout page = new LinearLayout(getActivity());
        page.setOrientation(LinearLayout.VERTICAL);
        int margin = (int) (20 * getResources().getDisplayMetrics().density);
        page.setPadding(margin, margin, margin, margin);
        TextView title = new TextView(getActivity());
        title.setText("Checkpoint splits");
        title.setTextSize(30);
        page.addView(title);
        TextView times = new TextView(getActivity());
        times.setTextSize(20);
        times.setText(results);
        Button split = new Button(getActivity());
        split.setText(start == 0 ? "Start course clock" : "Record split");
        split.setOnClickListener(v -> {
            long now = SystemClock.elapsedRealtime();
            if (start == 0) {
                start = now;
                split.setText("Record split");
                results = "Course clock started";
            } else {
                long seconds = (now - start) / 1000;
                results += String.format(Locale.ROOT, "\nControl %d   %d:%02d", ++laps, seconds / 60, seconds % 60);
            }
            times.setText(results);
        });
        page.addView(split);
        page.addView(times);
        return page;
    }
}