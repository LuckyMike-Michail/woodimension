# Woodimension

*Your Ideas. Our Wood. Endless Possibilities.*

Woodimension is the free Android app for Woodimension's personalised wooden pieces. Design your own engraved
keychain, bookmark or coaster, send it to Woodimension as a request, follow it while it's made, and collect it with a
pickup code. Register the pieces you own, give them as gifts, see them in your room, and learn how to look after them.

**Woodimension collects no data from you.** No account, no ads, no analytics, no tracking. Your designs, collection
and settings stay on your phone. Only what you choose to send (a request, a registration code, a vote, a message)
reaches Woodimension, with a random guest identity and nothing else attached.

**Current version: 1.3.0** · Android 8.0 or newer · [Download](https://github.com/LuckyMike-Michail/woodimension/releases/latest) · [What's new](CHANGELOG.md) · [Licence](LICENSE)

---

## Screenshots

### Phone

<table>
  <tr>
    <td align="center"><img src="docs/screenshots/app-home.jpg" width="200" alt="Home"><br><sub>Home</sub></td>
    <td align="center"><img src="docs/screenshots/app-studio.jpg" width="200" alt="Creative Studio"><br><sub>Creative Studio</sub></td>
    <td align="center"><img src="docs/screenshots/app-orders.jpg" width="200" alt="My orders"><br><sub>My orders</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="docs/screenshots/app-collection.jpg" width="200" alt="My collection"><br><sub>My collection</sub></td>
    <td align="center"><img src="docs/screenshots/app-discover.jpg" width="200" alt="Discover"><br><sub>Discover</sub></td>
    <td align="center"><img src="docs/screenshots/app-profile.jpg" width="200" alt="Profile"><br><sub>Profile</sub></td>
  </tr>
</table>

### Watch

<table>
  <tr>
    <td align="center"><img src="docs/screenshots/watch-home.png" width="160" alt="Watch home, with the screen name at the top"><br><sub>Home</sub></td>
    <td align="center"><img src="docs/screenshots/watch-order.png" width="160" alt="An order on the watch"><br><sub>An order</sub></td>
    <td align="center"><img src="docs/screenshots/watch-collection.png" width="160" alt="Collection on the watch"><br><sub>My collection</sub></td>
    <td align="center"><img src="docs/screenshots/watch-animations.png" width="160" alt="Animations on the watch"><br><sub>Animations</sub></td>
  </tr>
</table>

### Website (on a phone)

<table>
  <tr>
    <td align="center"><img src="docs/screenshots/web-home.jpg" width="200" alt="Woodimension Web home"><br><sub>Home</sub></td>
    <td align="center"><img src="docs/screenshots/web-studio.jpg" width="200" alt="Woodimension Web Creative Studio"><br><sub>Creative Studio</sub></td>
    <td align="center"><img src="docs/screenshots/web-settings.jpg" width="200" alt="Woodimension Web settings"><br><sub>Settings</sub></td>
  </tr>
</table>

---

## Download

Get the APKs from the [latest release](https://github.com/LuckyMike-Michail/woodimension/releases/latest):

| File | For |
|---|---|
| `Woodimension-<version>.apk` | Everyday use: connected to Woodimension |
| `Woodimension-<version>-demo.apk` | Trying every feature with sample data; nothing is sent to Woodimension |
| `Woodimension-Watch-<version>.apk` | The Wear OS watch app (`-demo` pairs with the demo app) |

Open the APK on your phone to install it (Android may ask you to allow installs from your browser or files app).
Updates install over the previous version and keep your collection, designs and settings, and the app can check for
new versions itself in **Profile › Updates**. The demo installs as a separate app, so you can keep both.

### On a Wear OS watch

The watch app shows your orders with the pickup code, a "Your piece is ready!" alert, your collection and news, sent
straight from your phone (never through the internet). It needs Wear OS 3 or newer. Watches can't open APKs
themselves, so install it from a computer:

1. On the watch: Settings › Developer options › **Wireless debugging** on, then *Pair new device* (it shows a pairing
   code and an address).
2. On the computer: `adb pair <address> <code>`, then `adb connect <address shown under Wireless debugging>`.
3. `adb install Woodimension-Watch-<version>.apk`.

Open Woodimension on the watch; it shows a 6-digit code. On the phone, open **Profile › Wear OS watch** and type it.

## On iPhone, iPad, Huawei or a computer

The app is Android-only. **Woodimension Web** is its companion for everyone else: design in Creative Studio, send
requests and follow them, register and gift your pieces, and choose the same appearance options as the app. It works
on phones as well as computers, and you can add it to your home screen.

<table>
  <tr>
    <td><img src="docs/woodimension-web-qr.png" width="180" alt="QR code for Woodimension Web"></td>
    <td>
      Scan the code with your phone's camera, or open<br>
      <a href="https://luckymike-michail.github.io/woodimension/"><b>luckymike-michail.github.io/woodimension</b></a>
    </td>
  </tr>
</table>

## Features

- **Creative Studio.** Design a keychain, bookmark or coaster: wood, shape, text, font, size, engraving depth and pattern, with a live preview drawn exactly as it will be engraved. Size warnings, real-size view, comparing designs, and **See it in your room** (AR, on phones with Google Play Services for AR).
- **Requests and orders.** Send a design to Woodimension as a request, follow every step while it's made, read messages from the workshop, cancel until it's approved, and collect it with a QR pickup code.
- **My collection.** Register pieces with the code on their certificate (checked by Woodimension), see each piece's passport, arrange them on shelves, tap an NFC tag to open a passport, and give a piece to someone with a one-time gift code.
- **On your wrist and home screen.** The Wear OS watch app with a tile and complication, and a home-screen widget with your latest order.
- **Discover.** News and polls from Woodimension, the catalogue, a wood library, care guides with reminders, and Woodimension Labs.
- **Help & support.** Write to Woodimension in the app or by email; only what you type is sent.
- **Make it yours.** Colour themes (Woodimension, your wallpaper with Material You, six ready-made themes or your own colours), light, dark and pure black, fonts and bold text, text size, high contrast, cm or inches, and a choice of navigation bar styles and page transitions, all shown on the Animations screen.
- **Smooth on any phone.** Quality, Balanced or Performance mode, reduce motion and haptics settings, and layouts for tablets and foldables.
- **Badges.** Earned by designing, registering, learning and exploring. No streaks, no pressure.

## Build from source

> The source is published so you can see how the app works. Building or publishing your own
> versions is not allowed without permission (see the [Licence](LICENSE)). These notes are for
> Woodimension's own development.

| Tool | Version |
|---|---|
| Android Studio | A 2026 release supporting Android Gradle Plugin 9.5 |
| JDK | 17 or newer (Android Studio's bundled JDK is fine) |
| Android SDK Platform | API 37 |

```bash
./gradlew assembleDebug        # debug build: com.woodimension.app.debug
./gradlew assembleDemo         # release-optimised build with demo codes: com.woodimension.app.demo
./gradlew assembleRelease      # release build: com.woodimension.app
./gradlew testDebugUnitTest    # unit tests
./gradlew :wear:assembleRelease :studio:assembleRelease   # watch app and Woodimension Studio
```

`assembleRelease` and `assembleDemo` also copy shareable APKs to
`app/build/outputs/woodimension/` as `Woodimension-<version>.apk` and `Woodimension-<version>-demo.apk`.

### Release signing

Release builds are signed only when signing details are provided. Create `keystore.properties`
in the project root (it is git-ignored and must never be committed):

```properties
storeFile=C:/path/to/your.jks
storePassword=...
keyAlias=...
keyPassword=...
```

Or set the environment variables `WOODIMENSION_STORE_FILE`, `WOODIMENSION_STORE_PASSWORD`,
`WOODIMENSION_KEY_ALIAS` and `WOODIMENSION_KEY_PASSWORD`. Without them, release APKs are built unsigned.

## Architecture

Single-activity MVVM with Jetpack Compose, Navigation Compose, Room and DataStore. Dependencies are wired by hand in
`AppContainer`, with no DI framework.

| Module | What it is |
|---|---|
| `app` | The customer app (release, demo and debug builds) |
| `designkit` | Shared design geometry, engraving fonts and engraving files, used by the app, Studio, the watch and (ported to TypeScript) the website |
| `shared` | Models shared with the backend, Studio and the watch (order statuses, watch sync, pickup codes, NFC tags) |
| `studio` | Woodimension Studio, the private staff app (orders, products, engraving files, news, support) |
| `wear` | Woodimension for Wear OS |
| `backend` | Firebase rules and Cloud Functions |
| `woodimension-web` | Woodimension Web (React PWA) |
| `baselineprofile` | Start-up performance profile recorder |

Release builds talk to Woodimension's Firebase project with an anonymous guest identity. Demo builds use sample
services on the phone and never reach real data. Debug builds use the local Firebase emulators.

## Licence

Copyright © 2026 Woodimension. **All rights reserved.** This is not open-source software.
You may view the code here and install the official APKs from Releases for personal use. You
may not copy, modify, build, redistribute or publish the code or the app without written
permission. See [LICENSE](LICENSE) for the full terms.

Third-party components keep their own licences:

- Android Jetpack libraries, Material icons, Firebase SDKs, SceneView, ARCore SDK, ZXing and Glance: Apache License 2.0 (ARCore also under Google's terms).
- Bundled fonts (Google Sans Flex, Fraunces, DM Sans, IBM Plex Mono, Dancing Script): SIL Open Font License 1.1; licence files are next to the fonts.

All product names and sample certificates in this project are fictional sample data.
