# Woodimension 0.1.3

Make Woodimension yours: pick a colour theme (or create your own), choose between the classic
bar and the floating pill, and enjoy a new title bar with smoother, direction-aware screen
transitions. Plus faster scroll fade-ins and two layout fixes.

> [!IMPORTANT]
> **Product registration is still switched off in the release build**, until secure online
> verification launches. To try registration with the sample codes, install the **demo** build
> (see [Which APK should I install?](#which-apk-should-i-install)).

## ✨ Highlights

- **Colour themes.** Woodimension, your wallpaper's colours (Material You), six ready-made themes, or Custom with your own main and accent colours.
- **Choose your bar.** Classic (now the default) with a bubble that slides between tabs, or the floating Pill, with or without tab names.
- **New title bar and transitions.** The title stays put and crossfades while pages slide in from the side of the tab you tapped.
- **Faster fade-ins** as you scroll on Home and in Creative Studio.

## Added

- **Colour themes** (Appearance › Colour theme): Woodimension (default), Wallpaper (Material You, Android 12+), Forest, Ocean, Lavender, Rose, Honey, Slate, or Custom with your own main and accent colours. Text stays readable whatever you pick, in light and dark.
- **Bar style** (Appearance › Navigation bar): Classic or Pill. Switches straight away.
- **Title bar** shared by the five tabs. Titles and each tab's own buttons crossfade; Home greets you, then changes to the app name. Long titles shrink or shorten instead of running under the buttons.
- **Show tab labels.** Turn off for icons only; the names fade and the bar resizes smoothly. Screen readers still hear every tab's name.

## Changed

- **Classic bar is the default again.** The floating pill is an optional style.
- **Pill navigation bar:** the old capsule squashes away while the new one grows out of the tapped icon to reveal its name.
- **Screen transitions:** the new page slides in from the side of the tab you tapped, the old one drifts away and fades, with a slight bounce. Quick taps redirect smoothly. Reduce motion, or the system's Remove animations setting, uses a plain crossfade.
- **Faster scroll fade-ins:** half a second, with no pause before they start.
- **Highlight strength and accent-tinted cards** work with every colour theme except Woodimension's own, and with pure black.

## Fixed

- Switching bar style or turning the phone no longer rebuilds the screens: the page you're on, its scroll position and anything you've typed are kept.
- Creative Studio on smaller phones held sideways: the preview and controls sit side by side, so the controls are never squeezed out of view.

<details>
<summary><strong>Behind the scenes</strong></summary>

- **Signed releases:** release builds are signed with the Woodimension key, read from a private `keystore.properties` (or environment variables) that's never committed.
- **Named APKs:** builds also produce `Woodimension-0.1.3.apk` and `Woodimension-0.1.3-demo.apk` in `app/build/outputs/woodimension/`.
- **Tests:** a new unit test checks that every generated colour theme keeps text readable.
- **Version:** `versionName` 0.1.3, `versionCode` 3.

</details>

## Which APK should I install?

| File | For | Registration |
|---|---|---|
| `Woodimension-0.1.3.apk` (release) | Everyday use | Not available yet |
| `Woodimension-0.1.3-demo.apk` (demo) | Trying every feature, including registration with sample codes | Works with the codes listed on the Register screen |

- **Updating from 0.1.2 or 0.1.1:** install the release APK over it. Your collection, designs and settings are kept (it's signed with the same key).
- **Your bar style resets to Classic** once after updating, because Classic is now the default. Pick Pill again in Appearance › Navigation bar if you prefer it.
- **The demo build** installs as a separate app next to the release one.

## Known issues
- **Send diagnostics** isn't set up yet. The Send button is disabled, but **Copy report** works.
- Product images are still placeholder artwork, and ordering and payments aren't available yet.
