package org.traildeck.routebook;

import android.content.SharedPreferences;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.UUID;

/** A single ordered list across routes. Only user-defined labels override the localized defaults. */
final class PackStore {
    static final class Item {
        final String id;
        String name;
        boolean checked;

        Item(String id, String name, boolean checked) {
            this.id = id;
            this.name = name;
            this.checked = checked;
        }
    }

    private final SharedPreferences prefs;
    private final List<Item> entries = new ArrayList<>();
    final List<Item> items = Collections.unmodifiableList(entries);

    PackStore(SharedPreferences prefs, LinkedHashMap<String, String> defaults) {
        this.prefs = prefs;
        String order = prefs.getString("order", null);
        // A saved empty list is intentional. Supply starter items only on first use.
        if (order == null) {
            for (String id : defaults.keySet()) load(id, defaults.get(id));
        } else if (!order.isEmpty()) {
            for (String id : order.split(",")) load(id, defaults.get(id));
        }
    }

    private void load(String id, String defaultName) {
        String name = prefs.getString("name/" + id, defaultName);
        if (name != null) entries.add(new Item(id, name, prefs.getBoolean("checked/" + id, false)));
    }

    private SharedPreferences.Editor saveOrder() {
        StringBuilder ids = new StringBuilder();
        for (Item item : entries) {
            if (ids.length() > 0) ids.append(',');
            ids.append(item.id);
        }
        return prefs.edit().putString("order", ids.toString());
    }

    void add(String name) {
        Item item = new Item(UUID.randomUUID().toString(), name, false);
        entries.add(item);
        saveOrder().putString("name/" + item.id, name).apply();
    }

    void rename(Item item, String name) {
        if (name.equals(item.name)) return;
        item.name = name;
        prefs.edit().putString("name/" + item.id, name).apply();
    }

    void remove(Item item) {
        entries.remove(item);
        saveOrder().remove("name/" + item.id).remove("checked/" + item.id).apply();
    }

    void check(Item item, boolean checked) {
        item.checked = checked;
        prefs.edit().putBoolean("checked/" + item.id, checked).apply();
    }

    int packed() {
        int count = 0;
        for (Item item : entries) if (item.checked) count++;
        return count;
    }

    void resetChecks() {
        SharedPreferences.Editor edit = prefs.edit();
        for (Item item : entries) {
            item.checked = false;
            edit.remove("checked/" + item.id);
        }
        edit.apply();
    }

    String asText(String title) {
        StringBuilder text = new StringBuilder(title);
        for (Item item : entries) {
            text.append(item.checked ? "\n[x] " : "\n[ ] ").append(item.name);
        }
        return text.toString();
    }
}
