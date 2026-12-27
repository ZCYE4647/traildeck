package org.traildeck.routebook;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import androidx.fragment.app.Fragment;
import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;

public class CueSheet extends Fragment {
    private BufferedReader cueReader;
    private int cardIndex;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        setRetainInstance(true);
        if (state != null) cardIndex = state.getInt("card", 0);
    }

    @Override public void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        state.putInt("card", cardIndex);
    }

    @Override public View onCreateView(LayoutInflater inflater, ViewGroup parent, Bundle state) {
        Activity host = getActivity();
        ScrollView scroll = new ScrollView(host);
        scroll.setBackgroundColor(0xfff6f2e7);
        LinearLayout page = new LinearLayout(host);
        page.setOrientation(LinearLayout.VERTICAL);
        int margin = (int) (24 * host.getResources().getDisplayMetrics().density);
        page.setPadding(margin, margin, margin, margin);
        scroll.addView(page);
        page.addView(label(host, "TRAILDECK    /    ROUTE BOOK", 15, 0xff416953));
        page.addView(label(host, "Meadow Loop", 38, 0xff203d30));
        page.addView(label(host, "1.4 km   ·   Six control cards", 17, 0xff416953));
        TextView counter = label(host, "", 16, 0xff96512a);
        counter.setPadding(0, margin, 0, 0);
        TextView place = label(host, "", 30, 0xff203d30);
        TextView instruction = label(host, "", 21, Color.DKGRAY);
        page.addView(counter);
        page.addView(place);
        page.addView(instruction);
        Button next = new Button(host);
        next.setText("Mark control and continue");
        next.setAllCaps(false);
        page.addView(next);
        try {
            cueReader = new BufferedReader(new FileReader(CourseFile.meadowLoop(host)));
            for (int n = 0; n < cardIndex; n++) cueReader.readLine();
            showCard(cueReader.readLine(), counter, place, instruction, next);
        } catch (IOException failure) {
            closeReader();
            instruction.setText("Could not open route book.");
            next.setEnabled(false);
        }
        next.setOnClickListener(v -> {
            try {
                String card = cueReader.readLine();
                if (card != null) {
                    cardIndex++;
                    showCard(card, counter, place, instruction, next);
                }
            } catch (IOException failure) {
                closeReader();
                instruction.setText("Could not read the next control.");
                next.setEnabled(false);
            }
        });
        return scroll;
    }

    private static void showCard(String card, TextView counter, TextView place, TextView instruction, Button next) {
        if (card == null) {
            next.setEnabled(false);
            return;
        }
        String[] parts = card.split("\\|", 4);
        counter.setText(parts[0] + "     /     " + parts[1]);
        place.setText(parts[2]);
        instruction.setText(parts[3]);
        if (parts[0].equals("FINISH")) {
            next.setText("Loop complete");
            next.setEnabled(false);
        }
    }

    private static TextView label(Activity host, String text, int size, int color) {
        TextView label = new TextView(host);
        label.setText(text);
        label.setTextSize(size);
        label.setTextColor(color);
        label.setTypeface(Typeface.SANS_SERIF);
        return label;
    }

    @Override public void onDestroyView() {
        closeReader();
        super.onDestroyView();
    }

    private void closeReader() {
        if (cueReader == null) return;
        try {
            cueReader.close();
        } catch (IOException ignored) {
            // The next view opens its own reader at the saved card index.
        } finally {
            cueReader = null;
        }
    }
}