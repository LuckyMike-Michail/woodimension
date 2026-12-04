# Woodimension

*Your Ideas. Our Wood. Endless Possibilities.*

Woodimension is a free Android companion app for a personalised wooden products business.
Register the pieces you own, design your own engraved keychains, bookmarks and coasters,
learn about woods and how to care for them, and collect badges along the way.

It works offline, needs no account, and keeps everything on your device. The only time it
goes online is when you ask it to check for updates.

**Current version: 0.13.0** · Android 8.0 or newer · [Download](https://github.com/LuckyMike-Michail/woodimension/releases/latest) · [What's new](CHANGELOG.md) · [Licence](LICENSE)

---

## What is Woodimension for?

Woodimension makes personalised wooden products: engraved keychains, bookmarks, coasters,
phone stands, name stands, ornaments and layered wall art. Every piece comes with a printed
certificate and a unique code.

The app is the companion to those pieces:

- **Keep your collection in one place.** Register each piece with its certificate code to see its details, wood and care tips, and arrange your pieces on virtual shelves.
- **On your watch.** Woodimension for Wear OS (a separate watch app) shows your orders with the pickup code, your collection and news, sent straight from your phone after you pair them with a code.
- **Design before you order.** Creative Studio lets you try out wood, shape, text and engraving for your own piece, see it in a live preview, and share the design specification.
- **Look after your wood.** The wood library and step-by-step care guides explain each wood and how to keep it looking its best.
- **Explore what's new.** Browse the catalogue, upcoming woods and Woodimension Labs projects.

No account, no ads, no tracking: everything stays on your phone. New versions can be found
right in the app, in Profile › Updates.

## Screenshots

<table>
  <tr>
    <td align="center"><img src="docs/screenshots/home.jpg" width="220" alt="Home screen"><br><sub>Home</sub></td>
    <td align="center"><img src="docs/screenshots/collection.jpg" width="220" alt="My collection"><br><sub>My collection</sub></td>
    <td align="center"><img src="docs/screenshots/studio.jpg" width="220" alt="Creative Studio"><br><sub>Creative Studio</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="docs/screenshots/discover.jpg" width="220" alt="Discover"><br><sub>Discover</sub></td>
    <td align="center"><img src="docs/screenshots/profile.jpg" width="220" alt="Profile"><br><sub>Profile</sub></td>
    <td align="center"><img src="docs/screenshots/appearance.jpg" width="220" alt="Appearance and colour themes"><br><sub>Colour themes</sub></td>
  </tr>
</table>

<sub>Dark theme with pure black, floating pill navigation and Material You colours. Screenshots from the demo build.</sub>

---

## Download

Get the APKs from the [latest release](https://github.com/LuckyMike-Michail/woodimension/releases/latest):

| File | For | Product registration |
|---|---|---|
| `Woodimension-<version>.apk` | Everyday use | Switched off until secure online verification launches |
| `Woodimension-<version>-demo.apk` | Trying every feature | Works with the sample codes shown on the Register screen |

The demo build installs as a separate app, so you can keep both. Updates install over the
previous version and keep your collection, designs and settings.

### On a Wear OS watch

`Woodimension-Watch-<version>.apk` is a small read-only companion for Wear OS 3 or newer (`-demo` pairs with the demo
app). Watches can't open APKs themselves, so install it from a computer:

1. On the watch: Settings › Developer options › **Wireless debugging** on, then *Pair new device* (it shows a pairing
   code and an address).
2. On the computer: `adb pair <address> <code>`, then `adb connect <address shown under Wireless debugging>`.
3. `adb install Woodimension-Watch-<version>.apk`.

Open Woodimension on the watch; it shows a 6-digit code. On the phone, open **Profile › Wear OS watch** and type it.

## Try it in a browser (experimental)

> **Experimental.** Woodimension Web is an early preview for people who can't install the
> Android app: iPhone, iPad, Huawei (HarmonyOS) and computers. It doesn't have every feature
> of the app, things may change or break, and designs are kept only in that browser. The
> Woodimension app itself stays Android-only.

<table>
  <tr>
    <td><img src="docs/woodimension-web-qr.png" width="180" alt="QR code for Woodimension Web"></td>
    <td>
      Scan the code with your phone's camera, or open<br>
      <a href="https://luckymike-michail.github.io/woodimension/"><b>luckymike-michail.github.io/woodimension</b></a><br><br>
      <sub>Web preview 0.2.16 · You can add it to your home screen, and it works offline.</sub>
    </td>
  </tr>
</table>

## Features

- **My collection.** Register Woodimension products with the code on their certificate, sort them onto shelves and mark favourites.
- **Creative Studio.** Design a personalised keychain, bookmark or coaster: wood, shape, text, font, size, engraving depth and pattern, with a live preview you can drag the text around in. Unsaved work is kept automatically. Save, rename and duplicate designs, each with a local reference; see a full design summary; and export a preview image or a specification. Saving is never an order.
- **Welcome tour.** A short, skippable introduction on first launch, replayable from Profile.
- **Catalogue.** Every product with its starting price, materials, availability and Studio support. Real photos and dimensions are added as they're confirmed; until then the app says so.
- **Discover.** A wood library, care guides with step-by-step checklists, a product catalogue and Woodimension Labs.
- **Badges.** Earned by registering, designing, learning and exploring. No streaks, no pressure.
- **Make it yours.** Colour themes (Woodimension, your wallpaper with Material You, six ready-made themes, or your own colours), light/dark/pure black, classic or floating pill navigation bar, text size, high contrast, reduce motion and haptics.
- **Smooth on any phone.** Choose High quality for every effect, or Performance for a snappier, lighter feel.
- **Expressive motion.** Material 3 Expressive springs, shape morphing, direction-aware screen transitions and a sliding navigation bubble, all of which fall back to simple fades with Reduce motion.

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

### Optional: Google Sans Flex

Google Sans Flex (SIL Open Font License 1.1) is not included. To use it, download it from
<https://fonts.google.com/specimen/Google+Sans+Flex>, rename the variable font to
`GoogleSansFlex.ttf` and put it in `app/src/main/assets/fonts/`. Without it, the app uses the
system sans-serif font.

## Architecture

Single-activity MVVM with Jetpack Compose, Navigation Compose, Room and DataStore.
Dependencies are wired by hand in `AppContainer`, with no DI framework.

```
app/src/main/java/com/woodimension/app/
├── MainActivity.kt              Edge-to-edge, theme from preferences, system bar styling
├── AppContainer.kt              Manual dependency container (swap implementations here)
├── data/
│   ├── model/                   Catalogue, collection, designs, achievements, preferences
│   ├── content/                 Bundled content: catalogue, wood library, care guides
│   ├── local/                   Room entities, DAOs, database and migrations
│   ├── preferences/             DataStore settings and the Studio draft
│   ├── diagnostics/             Privacy-safe diagnostics report
│   └── repository/              Catalog, Collection, Registration, Design and Achievement repositories
├── designsystem/
│   ├── theme/                   Colours and colour themes, typography, shapes, Motion.kt (all motion values)
│   ├── shapes/                  Organic polygons and morphing shapes (androidx.graphics.shapes)
│   └── component/               Buttons, cards, badges, wood art, scroll reveal
└── ui/
    ├── navigation/              Routes, tab destinations, NavHost and transitions
    ├── home/ collection/ register/ catalog/ studio/ discover/ profile/
    ├── ClassicNavBar.kt         Classic bottom bar with the sliding bubble
    ├── FloatingNavBar.kt        Floating pill (bottom and landscape side)
    ├── TabTitleBar.kt           Shared tab title bar with crossfading titles
    └── WoodimensionApp.kt       Adaptive navigation layout and achievement toasts
```

### Registration (ready for server verification)

```
RegistrationRepository ──► ProductCodeVerifier (interface)
        │                     ├── DemoProductCodeVerifier   (sample codes, debug and demo builds only)
        │                     └── RemoteProductCodeVerifier (future: HTTPS, atomic redemption)
        └──► Room (unique index on registration_code prevents local duplicates)
```

The sample codes live in `app/src/demoData` and are compiled into debug and demo builds only,
never into release builds.

## Prototype vs production

| Area | Now | Needed for production |
|---|---|---|
| Product registration | Sample codes in debug/demo builds; off in release | Server-side verification with one-time redemption and rate limiting |
| Product images | Drawn placeholder artwork | Official photography |
| Catalogue content | Bundled sample catalogue | Remote catalogue cached in Room |
| Design export | Share sheet with a summary and JSON spec | Order submission (not planned yet) |
| Data | On-device only, backup disabled | Optional account sync with clear consent |

## Roadmap

- [ ] Secure online product registration
- [ ] Optional account sync
- [ ] Custom order tracking
- [ ] Interactive 3D product previews
- [ ] Official product photography, logo and splash screen
- [ ] Move UI strings to resources and add translations
- [x] Enable R8 minification for release builds
- [ ] Diagnostics email address (set `DiagnosticsConfig.EMAIL_ADDRESS`)
- [ ] Design submissions to Woodimension (needs an ordering backend; see `DesignSubmissionService`)
- [ ] Compose UI tests

## Licence

Copyright © 2026 Woodimension. **All rights reserved.** This is not open-source software.
You may view the code here and install the official APKs from Releases for personal use. You
may not copy, modify, build, redistribute or publish the code or the app without written
permission. See [LICENSE](LICENSE) for the full terms.

Third-party components keep their own licences:

- Android Jetpack libraries and Material icons (`material-icons-extended`): Apache License 2.0.
- Google Sans Flex, if added: SIL Open Font License 1.1.

All product names and sample certificates in this project are fictional sample data.
