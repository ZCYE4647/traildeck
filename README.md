# TrailDeck

[Download TrailDeck 1.3 for Android](https://github.com/ZCYE4647/traildeck/releases/download/v1.3/TrailDeck-1.3.apk) · [Release notes](https://github.com/ZCYE4647/traildeck/releases/tag/v1.3) · [简体中文](README.zh-CN.md)

TrailDeck is a pocket route book for Android 6.0 and newer. Set up a walk, follow checkpoint cards, record splits and keep notes on your phone. You can use all four tabs offline. The app requests no permissions.

<p>
  <img src="docs/route.png" width="24%" alt="Stone arch checkpoint on the Meadow Loop">
  <img src="docs/clock.png" width="24%" alt="Course clock with two checkpoint splits">
  <img src="docs/journal.png" width="24%" alt="Field notes including a note migrated from 1.2">
  <img src="docs/pack.png" width="24%" alt="Packing list with three items checked">
</p>

## Try a walk

Open **My routes** and pick **Practice loop** for a five-stop walkthrough. **Meadow Loop**, the original 1.4 km example, is also included. Both routes are samples. The landscape is an illustration, and you update your position manually. TrailDeck has no GPS tracking or live map.

| Tab | How to use it |
| --- | --- |
| Route | Tap **Next checkpoint**, use the back arrow or choose a stop in the itinerary. Each route remembers its current stop. |
| Splits | Start the course clock and record a split whenever you reach a landmark. Pause for breaks, then tap **Finish & save**. Open a saved session to see or share elapsed and interval times. |
| Notes | Add a note at the current checkpoint. Use a tag for trail conditions, weather, wildlife or gear. Search by text, place, route or tag. |
| Pack | Customize the shared checklist before a trip. **Reset checks** clears the checkmarks and keeps the items. |

Changing cards never starts or stops the clock. Switching to another route while timing labels new entries as manual splits. The globe in the header switches between the device language, English and Simplified Chinese.

## Make and exchange routes

Select **My routes → Create route**. Give the walk a name and add 2–32 landmarks, including the start and finish. Enter the cumulative distance from the start in whole meters. Begin at zero and increase the distance at each stop. Directions are optional. Backing out of the editor keeps a draft.

Choose **Share route → Copy** or share through another app. To receive a route, use **My routes → Import text**, paste the entire itinerary, then review it and save a copy. Finish or discard an existing new-route draft first. You can try the importer with this example.

```text
TrailDeck · Garden circuit

0 m · Entrance
> Follow the garden path.

250 m · Pond
> Take the path back to the entrance.

500 m · Entrance
```

## Updates and local data

Install 1.3 over 1.2 to keep the old field note. It appears in **Notes** on first use. Routes, progress, times, notes and packing items live in app storage. Clearing app data or uninstalling removes them. Copy or share anything you want to keep before uninstalling. Sharing opens the Android chooser so you decide where to send the text.

The published APK uses the same test signing certificate as version 1.2. The [release page](https://github.com/ZCYE4647/traildeck/releases/tag/v1.3) lists its SHA-256 digest.

## Build and test

Open the project in Android Studio or install JDK 17 and the Android SDK with Platform 35 and Build Tools 34.0.0. Set `ANDROID_HOME` or configure `sdk.dir` in `local.properties`. The Gradle wrapper and dependencies download on first use.

```sh
./gradlew hostTest lintRelease assembleDebug
./gradlew assembleRelease
```

On Windows, use `.\gradlew.bat` in place of `./gradlew`. The five host test suites run without an emulator. They cover route validation, sharing and importing text, timer recovery, journal migration and list persistence. Find APKs under `build/outputs/apk/`. The release task runs R8 and produces an unsigned APK. Supply your own signing key for distribution. A locally signed build cannot update an installed release signed with a different key.
