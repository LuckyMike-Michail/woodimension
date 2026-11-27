# Woodimension 0.1.5

A new **Updates** section lets you check for new versions right from the app, and this
release fixes a navigation bug from 0.1.4 where going to Home could show the previous tab or
a blank screen.

> [!IMPORTANT]
> **Product registration is still switched off in the release build**, until secure online
> verification launches. To try registration with the sample codes, install the **demo** build
> (see [Which APK should I install?](#which-apk-should-i-install)).

## ✨ Highlights

- **Check for updates** (Profile › Updates): see the version you have and the latest one, with a playful squiggle that wiggles while it checks. Download a new version in one tap.
- **Fixed:** going from Profile (or any tab) to Home now always shows Home.

## Added

- **Updates section** in Profile, with **Check for updates** and **What's new** (moved here from About).
- **Updater screen:** your version, the latest version on GitHub, and a squiggly line between them that wiggles while checking. When a newer version is out, **Download** opens it in your browser (Android asks before installing), and **What's new** shows its notes.

## Changed

- **Internet, for updates only.** The app now has internet permission, used only to ask GitHub for the latest version when you open Updates or tap Check for updates. Nothing about you is sent, it never checks in the background, and everything else works offline. The Privacy page explains it.

## Fixed

- Going from Profile (or any tab) to **Home** could show the same tab again or a blank screen (from 0.1.4). Home now always appears, and the screen you leave slides fully out of the way.
- After **Design yours**, tapping that tab again brought back the product page (with no navigation bar) instead of the tab.
- The **Woodimension** colour theme name was cut off under its swatch.
- In **right-to-left languages**, tab changes now slide in the direction the tabs are laid out.

<details>
<summary><strong>Behind the scenes</strong></summary>

- **Privacy:** on Android 12 and newer, app data is excluded from device-to-device transfers as well as cloud backups.
- **Settings sliders** use the current Slider API; two animated positions no longer rebuild the layout every frame.
- **Tests:** new unit tests for version comparison, choosing the release or demo APK, and error messages.
- **Version:** `versionName` 0.1.5, `versionCode` 5.

</details>

## Which APK should I install?

| File | For | Registration |
|---|---|---|
| `Woodimension-0.1.5.apk` (release) | Everyday use | Not available yet |
| `Woodimension-0.1.5-demo.apk` (demo) | Trying every feature, including registration with sample codes | Works with the codes listed on the Register screen |

- **Updating:** install the release APK over 0.1.4 or earlier. Your collection, designs and settings are kept (it's signed with the same key).
- **From now on** you can check for updates in Profile › Updates instead of visiting this page.
- **The demo build** installs as a separate app next to the release one, and its updater offers demo versions.

## Known issues
- **Send diagnostics** isn't set up yet. The Send button is disabled, but **Copy report** works.
- Product images are still placeholder artwork, and ordering and payments aren't available yet.
- Tab switches on 120 Hz screens still have about one frame per switch that misses 120 fps (they hold 60 fps).
