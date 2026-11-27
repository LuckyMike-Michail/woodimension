# Woodimension 0.1.2

A big update to how Woodimension looks, moves and feels: a new floating navigation pill, a
redesigned Appearance screen with pure black (OLED) and accent options, Creative Studio that
never loses your work, smoother screen changes, and a long list of fixes.

> [!IMPORTANT]
> **Product registration is switched off in this release build.** Demonstration codes are no
> longer included in public builds, and registration will open when secure online verification
> launches. To try registration with the sample codes, install the **demo** build instead (see
> [Which APK should I install?](#which-apk-should-i-install)).

## ✨ Highlights

- **Floating navigation pill.** A rounded bar that floats above the screen, with a bubble that flows between tabs like a liquid. Icons-only option, and in landscape it can stand upright next to your camera.
- **New Appearance screen.** Pure black (OLED), highlight strength, button borders and more, in a redesigned settings layout with colourful icons.
- **Creative Studio keeps your work.** Unsaved designs are saved automatically, and Studio asks before anything is replaced, discarded or deleted.
- **Smoother and faster.** Livelier screen transitions, quicker screens (especially Studio), and content that fades in as you scroll.

## Added

- **Floating navigation pill.** A rounded bar that floats above the screen with your content visible around it. The bubble behind the selected tab flows to the next one and settles with a little bounce.
- **Navigation bar settings** (Appearance › Navigation bar): floating pill on or off, show or hide labels, and the bar's position in landscape.
- **Icons-only bar.** Hide the names under the icons for a slimmer bar with a bolder selection bubble.
- **Side bar in landscape.** Stands upright next to the camera: on the left when you turn your phone left, on the right when you turn it right.
- **Appearance screen** (Profile › Settings › Appearance): theme, colours, layout, buttons, motion and text size together.
- **Pure black (OLED).** True black backgrounds in dark theme to save battery on OLED screens.
- **Highlight strength.** With Material You or pure black, cards and the bar take on your accent colour, in five strengths.
- **Button borders.** Outline cards, settings and the navigation bar, with five thicknesses on a dotted slider.
- **Studio autosave.** Unsaved designs are kept and restored when you come back, even after closing the app.
- **Save, Discard or Keep editing.** Opening a different design or product while you have unsaved work asks what to do with it.
- **Confirm before deleting.** Deleting a design, or discarding unsaved changes, asks first.
- **Send diagnostics** (Profile › Settings). Email the developer a report about your phone and app settings. You see everything first, nothing personal is included, and you send it from your own email app.
- **What's new** (Profile › About). These notes, inside the app.
- **A livelier empty shelf.** An empty collection shows a turning shape that twists through circles, cookies and clovers, a new one every couple of seconds.
- **Content fades in as you scroll** on Home and in Creative Studio.

## Changed

- **Logo:** an 8-leaf clover with a "W", turning once every 26 seconds.
- **Icon shapes:** the shapes behind icons turn and twist through circles, cookies and clovers, in a new random order each time you see them.
- **Screen transitions:** slide with a light fade and a gentle bounce; tabs slide toward the one you tap.
- **Settings redesigned:** clear tiles, colourful icons, bigger titles and each setting's current value underneath.
- **Settings moved:** theme, motion and accessibility moved from the Profile page to the Appearance screen.
- **Floating headers:** the Home and Profile headers are now rounded cards below the status bar.
- **Accent-tinted cards** with Material You or pure black on.
- **Phones and tablets:** phones keep the bottom bar in landscape; the side rail is only used on tablets and unfolded foldables.
- **Explore spruce button:** forest green with cream text, readable in every theme.
- **Registration example:** the example code on the Register screen now only shows the format.

## Fixed

- Tapping a setting highlights the whole tile, not a square in the middle.
- Turning **Haptic feedback** off stops every vibration straight away, including badge pop-ups and "Design saved".
- No flash of the default theme or text size when the app opens.
- Removing a product no longer briefly shows "no longer in your collection".
- Fixing a character in the middle of a registration code no longer jumps the cursor to the end.
- A design started from a product no longer says "unsaved" before you've changed anything.
- A design deleted from Profile can no longer come back when you save in Studio.
- Changes made during a save are kept, and designs always get a name.
- **Curator** badge progress goes down correctly when you remove products.
- The Home greeting changes from morning to afternoon and evening while the app is open.
- Studio's text fields stay above the keyboard.
- Quick taps on the favourite heart always end up where you expect.
- Long tab names like "Collection" always fit in the bar.
- Less lag when switching screens, and Creative Studio no longer pauses as it opens.
- Dragging your text in the Studio preview is much smoother.

## Removed

- The morphing logo (replaced by the turning clover).
- The back-and-forth circle-to-cookie wobble behind icons (replaced by the turning shapes).
- Settings on the Profile page (moved to the Appearance screen).
- Arrows at the end of settings rows.
- The squeezed tablet-style side rail on phones in landscape.
- Demonstration registration codes from public (release) builds.

<details>
<summary><strong>Behind the scenes</strong></summary>

- **Safer updates:** database schema export and migrations, so collections, designs and badges carry over through future updates.
- **Faster screens:** a baseline profile prepares the app's code ahead of time, fonts preload in the background, and wood-grain artwork is cached instead of redrawn.
- **Demo build:** a new `demo` build type with the sample registration codes, release-optimised, installing alongside the app as `com.woodimension.app.demo`.
- **Tests:** new unit tests check that diagnostics reports never include personal details.
- **Version:** `versionName` 0.1.2, `versionCode` 2.

</details>

## Which APK should I install?

| File | For | Registration |
|---|---|---|
| `Woodimension-0.1.2.apk` (release) | Everyday use | Not available yet |
| `Woodimension-0.1.2-demo.apk` (demo) | Trying every feature, including registration with sample codes | Works with the codes listed on the Register screen |

- **Updating from 0.1.1:** install the release APK over it. Your collection, designs and settings are kept. It must be signed with the same key as 0.1.1, or Android will ask you to uninstall first.
- **The demo build** installs as a separate app next to the release one, so you can keep both.
- **Smoothness:** the app gets smoother after Android pre-compiles it in the background, usually overnight while charging.

## Known issues
- **Send diagnostics** isn't set up yet in this build. The Send button is disabled, but **Copy report** works.
- Product images are still placeholder artwork, and ordering and payments aren't available yet.
