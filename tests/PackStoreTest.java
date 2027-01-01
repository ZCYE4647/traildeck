package org.traildeck.routebook;

import android.content.SharedPreferences;
import java.util.HashMap;
import java.util.LinkedHashMap;

/**
 * Run at the project root (swap ':' for ';' in the java classpath on Windows):
 * <pre>
 * javac -encoding UTF-8 --release 8 -cp "$ANDROID_HOME/platforms/android-35/android.jar" -d build/pack-test \
 *     src/main/java/org/traildeck/routebook/LegacyLabels.java src/main/java/org/traildeck/routebook/NoteStore.java src/main/java/org/traildeck/routebook/PackStore.java \
 *     tests/NoteStoreTest.java tests/PackStoreTest.java
 * java -ea -cp "build/pack-test:$ANDROID_HOME/platforms/android-35/android.jar" org.traildeck.routebook.PackStoreTest
 * </pre>
 */
public final class PackStoreTest {
    public static void main(String[] args) {
        SharedPreferences prefs = NoteStoreTest.memory(new HashMap<>());
        LinkedHashMap<String, String> labels = new LinkedHashMap<>();
        labels.put("water", "Water");
        labels.put("map", "Map");
        PackStore store = new PackStore(prefs, labels);
        assert store.items.size() == 2 && store.packed() == 0;
        store.check(store.items.get(0), true);
        store.rename(store.items.get(1), "Detailed map");
        labels.put("water", "Water bottle");
        labels.put("map", "Route map");
        store = new PackStore(prefs, labels);
        assert store.packed() == 1 && store.items.get(0).name.equals("Water bottle");
        assert store.items.get(1).name.equals("Detailed map");
        store.add("Apples, pears 🍐");
        store.check(store.items.get(2), true);
        store.remove(store.items.get(1));
        store = new PackStore(prefs, labels);
        assert store.items.size() == 2 && store.packed() == 2;
        assert store.asText("Pack").equals("Pack\n[x] Water bottle\n[x] Apples, pears 🍐");
        store.resetChecks();
        store = new PackStore(prefs, labels);
        assert store.packed() == 0 && store.items.size() == 2;
        assert store.asText("Pack").equals("Pack\n[ ] Water bottle\n[ ] Apples, pears 🍐");
        store.remove(store.items.get(0));
        store.remove(store.items.get(0));
        assert new PackStore(prefs, labels).items.isEmpty();
        System.out.println("Packing list persistence, updated defaults, sharing and reset passed");
    }
}
