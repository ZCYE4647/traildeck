package org.traildeck.routebook;

import android.content.SharedPreferences;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Journal entries keep a snapshot of the route and landmark where the editor was opened. */
final class NoteStore {
    private static final String BODY = "body/";
    private static final String DRAFT = "draft";
    private final SharedPreferences prefs;

    static final class Note {
        final String id;
        final String route;
        final String place;
        final String body;
        final int tag;
        final long created;

        Note(String id, String route, String place, String body, int tag, long created) {
            this.id = id;
            this.route = route;
            this.place = place;
            this.body = body;
            this.tag = tag;
            this.created = created;
        }

        Note withText(String text, int category) {
            return new Note(id, route, place, text, category, created);
        }
    }

    NoteStore(SharedPreferences prefs, String meadowName) {
        this.prefs = prefs;
        // Import v1.2 in one edit. Removing the original key prevents re-import after deletion.
        String legacy = prefs.getString("note", null);
        if (legacy != null) {
            SharedPreferences.Editor edit = prefs.edit().remove("note");
            if (!legacy.isEmpty()) {
                Note imported = new Note("legacy", meadowName, "", legacy, 0, 0);
                write(edit, imported.id, imported);
            }
            edit.apply();
        }
    }

    Note newNote(String route, String place) {
        return new Note(UUID.randomUUID().toString(), route, place, "", 0, System.currentTimeMillis());
    }

    List<Note> all() {
        List<Note> result = new ArrayList<>();
        for (String key : prefs.getAll().keySet()) {
            if (!key.startsWith(BODY)) continue;
            String id = key.substring(BODY.length());
            if (!DRAFT.equals(id)) result.add(get(id));
        }
        java.util.Collections.sort(result, (a, b) -> Long.compare(b.created, a.created));
        return result;
    }

    Note get(String id) {
        String text = prefs.getString(BODY + id, null);
        if (text == null) return null;
        String route = prefs.getString("route/" + id, "");
        String place = prefs.getString("place/" + id, "");
        String title = LegacyLabels.title(route);
        String landmark = LegacyLabels.place(place);
        // Old notes have no route ID. Match the title and any saved landmark together.
        if (!title.equals(route) && (place.isEmpty() || !landmark.equals(place))) {
            route = title;
            place = landmark;
        }
        return new Note(prefs.getString("id/" + id, id), route, place,
                text, prefs.getInt("tag/" + id, 0), prefs.getLong("created/" + id, 0));
    }

    Note draft() {
        return get(DRAFT);
    }

    void saveDraft(Note note) {
        SharedPreferences.Editor edit = prefs.edit().putString("id/" + DRAFT, note.id);
        write(edit, DRAFT, note);
        edit.apply();
    }

    void save(Note note) {
        SharedPreferences.Editor edit = prefs.edit();
        write(edit, note.id, note);
        remove(edit, DRAFT);
        edit.apply();
    }

    void delete(Note note) {
        SharedPreferences.Editor edit = prefs.edit();
        remove(edit, note.id);
        remove(edit, DRAFT);
        edit.apply();
    }

    void discardDraft() {
        SharedPreferences.Editor edit = prefs.edit();
        remove(edit, DRAFT);
        edit.apply();
    }

    private static void write(SharedPreferences.Editor edit, String id, Note note) {
        edit.putString(BODY + id, note.body)
                .putString("route/" + id, note.route)
                .putString("place/" + id, note.place)
                .putInt("tag/" + id, note.tag)
                .putLong("created/" + id, note.created);
    }

    private static void remove(SharedPreferences.Editor edit, String id) {
        edit.remove("id/" + id).remove(BODY + id)
                .remove("route/" + id).remove("place/" + id)
                .remove("tag/" + id).remove("created/" + id);
    }
}
