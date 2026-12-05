# Design geometry (from the Android app)

The website draws Creative Studio designs from the same geometry as the Android app and Woodimension Studio's laser
files, so what a customer sees here is exactly what gets engraved.

- `designData.json`: every shape × product (outline, holes, text box, each pattern's dots, shapes and lines), in
  millimetres on the real piece, plus each engraving font's line metrics. Made by the app's own code, not by hand.
- `designSamples.json`: text layouts the app measured, for `npm run check:design` only (never sent to visitors).
- `textLayout.ts`: the app's engraving text layout (simple line breaking, centred, two lines at most with "…").
- `fonts.ts`: the five engraving fonts, served from `public/fonts/engraving` (the very files in
  `designkit/src/main/assets/fonts/engraving`).

## Regenerating after a design change in the app

```
ANDROID_SERIAL=emulator-5554 ./gradlew :designkit:installDebugAndroidTest
adb -s emulator-5554 shell am instrument -w com.woodimension.designkit.test/androidx.test.runner.AndroidJUnitRunner
adb -s emulator-5554 exec-out run-as com.woodimension.designkit.test cat files/designData.json > woodimension-web/src/designkit/designData.raw.json
cd woodimension-web && node scripts/shrink-design-data.mjs && npm run check:design
```

Use an emulator (never a personal phone) for this.
