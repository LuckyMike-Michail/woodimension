# Woodimension 0.1.4

Smoother and lighter. A new **Performance** setting lets you choose between every effect and
a snappier feel, screen changes now hold a steady 60 fps, going back to Home slides in like
every other tab, the app shrinks from 13.9 MB to 1.9 MB, and settings get playful new shapes.

> [!IMPORTANT]
> **Product registration is still switched off in the release build**, until secure online
> verification launches. To try registration with the sample codes, install the **demo** build
> (see [Which APK should I install?](#which-apk-should-i-install)).

## ✨ Highlights

- **Performance setting** (Profile › Settings › Performance): **High quality** with every effect, or **Performance** for a snappier, lighter feel.
- **Smoother screen changes.** On a 120 Hz phone the slowest frames when switching tabs dropped from about 32 ms to 14–17 ms, well within 60 fps.
- **Going back to Home** now slides in like every other tab instead of jumping into view.
- **A much smaller app:** 1.9 MB instead of 13.9 MB.

## Added

- **Performance setting.** High quality (default): pages slide and cross-fade, titles soften as they change, springy bars, living shapes and scroll fade-ins. Performance: pages slide straight across without fading, quick plain title fades, quick bars without overshoot, still shapes, and content that appears straight away. The screen shows exactly what you get in each mode, and it switches straight away.

## Changed

- **Smoother screen changes:** wood-grain artwork is drawn once and reused, Creative Studio opens in two lighter steps, badge shapes are built once, and the app ships a recorded startup profile so Android compiles each screen's code ahead of time.
- **Faster, smaller app:** optimised with R8 (13.9 MB → 1.9 MB).
- **Playful icon shapes:** the icons in Profile, Appearance, Navigation bar settings and What's new sit on Material 3 Expressive shapes (cookies, clovers, flower, sunny, gem, puffy and more). Each setting always keeps its shape.
- **Profile initial** is now a slanted pill.
- **Release wording:** the release build says "Reset app data" and no longer calls itself a prototype; About and Privacy match.
- **Resting animations:** the turning logo and shapes pause after 10 seconds without a touch, so the app can go fully idle and save battery.

## Fixed

- Tapping **Home** in the navigation bar slides Home in like every other tab (it used to appear underneath the screen you were leaving, then jump into view). With the Back gesture, the screen you leave slides fully out of the way.
- Tapping an option that's already selected in Creative Studio no longer marks the design **unsaved**.
- **Collection filter chips** scroll right to the screen edges instead of being cut off.
- **Removing a product** while going back can't close two screens, and the removal always completes.
- **Dragging text in Studio** is smoother: neither the title bar nor the wood grain redraws on every frame.

<details>
<summary><strong>Behind the scenes</strong></summary>

- **Baseline profile:** a new `baselineprofile` module records which code to compile ahead of time by driving the demo app on a connected phone (`./gradlew :app:generateBaselineProfile`). It only ever runs against the demo app.
- **R8:** minification and resource shrinking for release and demo builds; the mapping file for crash reports is in `app/build/outputs/mapping/`.
- **Version:** `versionName` 0.1.4, `versionCode` 4.

</details>

## Which APK should I install?

| File | For | Registration |
|---|---|---|
| `Woodimension-0.1.4.apk` (release) | Everyday use | Not available yet |
| `Woodimension-0.1.4-demo.apk` (demo) | Trying every feature, including registration with sample codes | Works with the codes listed on the Register screen |

- **Updating:** install the release APK over 0.1.3 or earlier. Your collection, designs and settings are kept (it's signed with the same key).
- **The demo build** installs as a separate app next to the release one.
- **Smoothness right after installing:** the app ships a startup profile, which Android applies shortly after installation. If the first few screen changes feel slightly slower, they'll be smooth after that.

## Known issues
- **Send diagnostics** isn't set up yet. The Send button is disabled, but **Copy report** works.
- Product images are still placeholder artwork, and ordering and payments aren't available yet.
- Tab switches on 120 Hz screens still have about one frame per switch that misses 120 fps (they hold 60 fps).
