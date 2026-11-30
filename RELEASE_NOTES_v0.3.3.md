# Woodimension 0.3.3

> **This is the biggest update so far, with lots of changes and additions.** How the whole app moves, a redesigned landscape bar, a new Update screen and an experimental theme switch.

## ✨ What's new

- **Pill animation presets:** pick **Calm**, **Bouncy** or **Jelly** for the navigation pill in Profile › Appearance › Navigation bar. Jelly (the new default) squishes tabs when you press them, stretches the capsule as it moves and pops the icon. A sample bar lets you tap and try each one.
- **Page transitions:** **Slide** (as before), **Fade**, or the new **Zoom**, which zooms in when you go to a tab on the right and zooms out when you go to one on the left (Appearance › Motion and feedback).
- **Animation strength:** a 12-step slider from **Softer** to **Rougher** for every spring in the app. The middle step is the app as it was; Softer never overshoots, Rougher bounces more.
- **Theme shockwave (experimental):** switch from dark to light and the content slowly zooms out and blurs, then a thick glowing wave rises from the bottom to the top over three seconds, rippling the content and clearing the blur as it passes. Light to dark does the same from the top down. Turn it on in Settings › Experimental features. (Blur needs Android 12, the ripple Android 13.)
- **What's new in the update:** the Check for updates screen now shows what changed in every release newer than yours, right in the app.
- **Camera cutout:** the navigation pill and screens stay clear of the camera, even on phones that draw under it without reporting it.

## 🔧 Changed

- **Landscape side bar rebuilt** from the bottom pill: the name sits under the selected icon, it moves with the same springs, and it's clear of the camera. The selected name is drawn a little larger so it reads bolder on any font.
- **Screens run the full width in landscape:** rows and the title bar slide behind the side bar and come out the other side, and floating buttons move clear of it.
- **Requests saved as a PDF** no longer say they were sent to Woodimension.

## 🗑 Removed

- The old horizontal side-bar look, the padding that cut rows off beside it, and the What's new button's link to GitHub.

The full list is in [CHANGELOG.md](CHANGELOG.md#033) and in the app under Profile › What's new.

## Which APK should I install?

| File | For | Registration and ordering |
|---|---|---|
| `Woodimension-0.3.3.apk` (release) | Everyday use | Not available yet (they need Woodimension's online service) |
| `Woodimension-0.3.3-demo.apk` (demo) | Trying every feature | Sample codes and sample orders, kept on the phone |

- **Updating:** install over 0.3.0 or earlier. Your collection, designs, badges and settings are kept.

## Known issues

- **Care guide text and reminder intervals are placeholders** (marked TODO in the guides). Don't rely on them as woodworking advice yet.
- **Email isn't switched on:** Review & request only offers *Save as PDF* until Woodimension's orders address is set.
- No online ordering, verified registration, live polls or notifications from Woodimension yet (see `docs/ADMIN_SETUP.md`).
- **Send diagnostics** can't send yet: the diagnostics email address hasn't been set up. **Copy report** works.
- Product pictures are placeholder artwork, and dimensions aren't published yet.
- The **theme shockwave** is experimental and may look different on some phones.

Found a problem? Use Profile › Send diagnostics › Copy report and share it with us.
