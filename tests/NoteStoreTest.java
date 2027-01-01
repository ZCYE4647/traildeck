package org.traildeck.routebook;

import android.content.SharedPreferences;
import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.Map;

/**
 * Host-side persistence tests. The Android SDK supplies the preferences interfaces.
 * Run at the project root (swap ':' for ';' in the java classpath on Windows):
 * <pre>
 * javac -encoding UTF-8 --release 8 -cp "$ANDROID_HOME/platforms/android-35/android.jar" -d build/notes-test \
 *     src/main/java/org/traildeck/routebook/LegacyLabels.java src/main/java/org/traildeck/routebook/NoteStore.java tests/NoteStoreTest.java
 * java -ea -cp "build/notes-test:$ANDROID_HOME/platforms/android-35/android.jar" org.traildeck.routebook.NoteStoreTest
 * </pre>
 */
public final class NoteStoreTest {
    static SharedPreferences memory(Map<String, Object> data) {
        ClassLoader loader = NoteStoreTest.class.getClassLoader();
        Class<?> editor = SharedPreferences.Editor.class;
        return (SharedPreferences) Proxy.newProxyInstance(loader, new Class<?>[]{SharedPreferences.class},
                (self, method, args) -> {
                    if (method.getName().equals("edit")) {
                        Map<String, Object> changes = new HashMap<>();
                        return Proxy.newProxyInstance(loader, new Class<?>[]{editor}, (edit, op, input) -> {
                            String action = op.getName();
                            if (action.startsWith("put")) {
                                changes.put((String) input[0], input[1]);
                            } else if (action.equals("remove")) {
                                changes.put((String) input[0], null);
                            } else if (action.equals("apply")) {
                                changes.forEach((key, value) -> {
                                    if (value == null) data.remove(key);
                                    else data.put(key, value);
                                });
                                return null;
                            } else throw new AssertionError(action);
                            return edit;
                        });
                    }
                    if (method.getName().equals("getAll")) return new HashMap<>(data);
                    if (method.getName().startsWith("get")) return data.getOrDefault(args[0], args[1]);
                    throw new AssertionError(method.getName());
                });
    }

    public static void main(String[] args) {
        Map<String, Object> data = new HashMap<>();
        String old = "  Old route note\nFox tracks by the café 🦊  ";
        data.put("note", old);
        SharedPreferences prefs = memory(data);
        NoteStore store = new NoteStore(prefs, "Meadow");
        assert !data.containsKey("note");
        assert store.all().size() == 1;
        NoteStore.Note legacy = store.all().get(0);
        assert old.equals(legacy.body) && legacy.place.isEmpty() && legacy.route.equals("Meadow");
        NoteStore.Note first = store.newNote("Loop", "Gate").withText("Gate crossed", 1);
        store.saveDraft(first);
        store = new NoteStore(prefs, "Updated route name");
        assert store.all().size() == 1 && store.draft().body.equals("Gate crossed");
        assert store.draft().tag == 1 && store.draft().id.equals(first.id);
        store.save(store.draft());
        assert store.draft() == null && store.all().get(0).id.equals(first.id);
        store.saveDraft(first.withText("Changed", 2));
        assert store.get(first.id).body.equals("Gate crossed");
        store.discardDraft();
        assert store.get(first.id).tag == 1;
        store.save(first.withText("Edited 🌸", 3));
        assert store.all().size() == 2 && store.get(first.id).created == first.created;
        assert store.get(first.id).place.equals("Gate") && store.get(first.id).tag == 3;
        store.saveDraft(legacy.withText("Edited", 2));
        store.delete(legacy);
        store = new NoteStore(prefs, "Meadow");
        assert store.draft() == null && store.all().size() == 1;
        assert store.all().get(0).body.equals("Edited 🌸");
        store.delete(first);
        assert data.isEmpty();
        System.out.println("Journal migration, drafts, edits, snapshots & deletion passed");
    }
}
