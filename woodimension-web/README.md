# Woodimension Web v0.1.4 (experimental)

The browser companion to the Woodimension Android app, for people who can't install it: iPhone, iPad, Huawei (HarmonyOS) and computers. The Woodimension app itself stays Android-only. On Android, the web version shows a card linking to the Android app.

It is a Vite + React + TypeScript web app that can be added to the home screen and works offline. Your designs and collection are stored in the browser. Manufacturing requests are sent to Woodimension's online service (Firebase, shared with the Android app and Woodimension Studio), so a request made here shows up in Studio and its tracking updates here. See "Online service" below.

## Run locally

```bash
npm install
npm run dev
```

Production build and local preview:

```bash
npm run build
npm run preview
```

Checks (also run by the deploy workflow):

```bash
npm test   # type checks + catalogue comparison with the Android source
```

The app uses hash navigation (`#/studio/edit/<id>`), so refreshes and direct links work on static hosting. Build output is in `dist/`.

## Publishing to GitHub Pages

The workflow is `.github/workflows/deploy-web.yml` at the repository root (GitHub only reads workflows there). It is manual only. To publish:

1. In the repository settings, set **Pages → Source** to **GitHub Actions**.
2. Open **Actions → Deploy Woodimension Web to GitHub Pages → Run workflow**.

It installs, runs `npm test`, builds and uploads `woodimension-web/dist`.

## Keeping it in line with Android

- `src/data/catalogue.json` mirrors `SampleCatalog.kt` and `Catalog.kt`. `npm run check:catalogue` fails if names, descriptions, prices or code prefixes differ, so update both sides together.
- Studio options (shapes per product, fonts, patterns, sizes, depths) mirror `data/model/Design.kt`. Like Android, the Studio designs keychains, bookmarks and coasters; other products show "Not in Creative Studio yet".
- Passport codes are checked against the Android format (`WD-BK-7X92`, with a known product prefix).

## What's included

- Home, catalogue (all 12 products), Creative Studio, collection, demo orders, Labs and settings.
- A Studio preview that draws every shape, pattern, font, text size and engraving depth.
- Saved designs can be reopened, edited, saved as a copy, deleted, exported, and imported again. "Back up everything" saves all designs and passport records to one file.
- Designs and passports are kept in IndexedDB (localStorage as a fallback). The app asks the browser to keep its data; Settings shows whether it agreed.
- Light, dark, OLED and System themes (System follows the device). Reduced motion follows the device setting as well as the in-app switch.
- PNG icons for iPhone and Android home screens (from the Android launcher design), a maskable icon, and offline caching including the DM Sans and Fraunces fonts.

## Not built yet

No accounts, passport verification, product photos, community voting or cross-device sync of designs. (Requests and the catalogue are online; see below.) The preview is an illustration, not a manufacturing specification.

## Privacy and security

No advertising, analytics, tracking scripts or automatic diagnostics. "Prepare diagnostics" only copies text for the user to share themselves. A future API must enforce customer-specific access and keep admin endpoints off this public app.

## Testing on devices

Automated checks run in Chrome. Real-device checks on iPhone/iPad Safari, Huawei Browser, Samsung Internet and Android Chrome still need to be done and recorded before claiming compatibility.

## Changes in 0.4.0

- Keychain sizes (Small, Medium, Large) and real prices from `designkit/src/main/resources/pricing.json`.
- Keychain backs: the logo badge, or a personalised back (logo side, divider, text or one of 12 pictures), drawn from the app's own back layouts (exported into `designData.json`).
- Requests carry `pieceSize` and `back` like the Android app.

## Changes in 0.3.0

- Design previews are drawn from the Android app's own geometry (`src/designkit`, generated from `:designkit` with `scripts/shrink-design-data.mjs`) and the fixed engraving fonts in `public/fonts/engraving`, so they match Studio's laser files. `npm run check:design` compares 180 samples with the app (0 differences expected).
- Every Appearance option from the app (`src/appearance.ts`): colour themes built from main/accent seeds, Pure black, high contrast, highlight strength, button borders and thickness, app font (Google Sans Flex self-hosted in `public/fonts`, loaded only when picked), bold text, text size, cm/inches, tab names, navigation bar styles, page transitions, animation strength and haptics. Settings › Animations demonstrates them.
- Give a piece as a gift from its passport (`offerGift`, `giftStatus`, `cancelGift`), for pieces Woodimension verified.
- Help & support › Email us, and the three mailboxes in the privacy note (`src/data/mailboxes.ts`).
- `check:catalogue` also reads `designkit/.../DesignCatalog.kt`.

## Changes in 0.2.21

- Collects no data from visitors: no analytics, tracking or automatic reports. Only what you start yourself (a request, a vote, a message) reaches Woodimension, and nothing else is attached.
- Help & support (Settings): optional messages to Woodimension, with replies, deleting a conversation, and 90-day clean-up of closed ones. Opening the page sends nothing and creates no guest identity.
- Notices on Home (maintenance, a message) and Labs projects, both published from Woodimension Studio.
- The Content Security Policy now also allows Woodimension's functions address, for sending support messages.
- New icon and logo: the wooden W on charcoal for the favicon, home-screen and installed-app icons (with a full-bleed maskable version), the header brand now reads "Woodimension, Craft with imagination", and link previews use the wide logo (og-image.png).

## Changes in 0.2.17

- Connected to Woodimension's online service: manufacturing requests reach Woodimension and can be followed and cancelled until approved; published products replace the samples; news and real, anonymous polls. A random guest identity (no personal details) is kept in the browser to make orders yours. Set `VITE_ONLINE=0` at build time to get the old sample-only site.

## Changes in 0.2.16

- Fixed: an open page or installed web app could keep showing an old version (such as 0.1.4) until reloaded twice. It now reloads itself when a new version is ready and checks for one whenever it returns to the front. In Creative Studio, Review & request and the welcome tour it shows a Reload button instead of reloading, so no work is lost.

## Changes in 0.2.15

- Woodimension Labs, like the Android app's: projects grouped by stage with details and development progress; the demo build's three sample polls (one vote each, kept in the browser, no results); feature previews behind Settings › Experimental; workshop news, which can restore the spruce news on Home.

## Changes in 0.2.1

- Collection, like the Android app's: My pieces (was Product passports) as a grid, a list or a virtual display shelf in birch or spruce (tap a piece, then a spot; kept in the browser); official collections with progress; favourites.
- Woodimension Passport pages with a local passport ID, details, care, repair and end of life. The private registration code is hidden until Show and never in the shared passport image.
- All twelve badges with detail pages and progress; badges that need the Android app or Woodimension's service say so.

## Changes in 0.2.0

- Order tracking, like the Android app's: each order has a page with its status, a nine-stage segmented progress bar (newly reached stages fill in on first view), Woodimension's message, details and a dated timeline with changes requested, delays and declines.
- My Orders groups orders as the app does (Awaiting approval, Active orders, Ready for collection, Completed, Cancelled or declined). Sample orders are the app's six demo samples and can be hidden; your browser requests sit at Design submitted and can be withdrawn from their page.

## Changes in 0.1.9

- Creative Studio: Undo, Redo and Reset, like the Android app's. Up to 50 steps; a run of typing in one field is one step; Ctrl+Z / Ctrl+Shift+Z / Ctrl+Y outside text fields. Reset returns to the last saved version (or a fresh design), asks first if there are unsaved changes, and can itself be undone.

## Changes in 0.1.8

- Review & request, like the Android app's: from a saved design (Creative Studio or the collection), review its reference, material, dimensions, estimated price and customisations, add instructions (up to 300 characters), confirm it's a request and not an order, and request manufacturing.
- Requests appear under Awaiting approval in My Orders and can be withdrawn. With no Woodimension service, they're samples kept in the browser (IndexedDB) and never sent.

## Changes in 0.1.7

- Product pages, like the Android app's: See details on a catalogue card opens the product's page with its starting price, price range, materials, dimensions, availability, customisation, personalisation options and care, plus Design in Creative Studio and Register.
- Fixed: the Show all versions button in What's new had no background.

## Changes in 0.1.6

- The Android app's newer look. Settings and What's new have a round back button at the top left on phones, with the screen's title beside it.
- Bold tab names in the navigation bar and sidebar.
- What's new opens on the newest version, with "Show all versions and their features" for the rest.
- Settings › Experimental › Fading interfaces: on phones the top bar stays at the top, and content blurs and fades into it as you scroll (no blur in Performance).

## Changes in 0.1.5

- Quicker welcome tour: on the first visit the progress line comes in with the text after 2 seconds, and Next after 3.
- The tour's wavy line and turning shape pause 10 seconds after the last touch or key, to save battery.
- Settings: the middle animation style is now called Balanced (was Default).

## Changes in 0.1.4

- Quicker welcome tour: on the first visit the progress line appears after 3 seconds and Next after 4 (was 5 and 6).

## Changes in 0.1.3

- Welcome tour like the Android app's introduction, shown on the first visit. The first page builds up one piece at a time (logo, title, text, progress line, Next); Skip is there from the start, and any tap, swipe or key shows everything at once. Reduce motion shows it all straight away.
- The tour's wavy progress line and its track have rounded ends, and Back fades in from the bottom-left corner.
- Settings › Help: Replay introduction (starts fully shown) and What's new, which lists everything added, changed and fixed in each web version.

## Changes in 0.1.2

- Page transitions like the Android app: tabs slide in from the side you tapped, Settings slides over the page, and content further down fades in as you scroll. Performance mode uses a quick slide; Reduce motion uses a short crossfade.
- The bubble behind the current tab in the navigation bar springs from tab to tab, and buttons, chips and icons shrink slightly when pressed and bounce back.
- New line icons in the navigation bar and for Settings (the old text symbols looked different on each phone).
- Fixed: the navigation bar's corners turned square for a moment while changing pages.
- Fixed: a blue box flashed over buttons when tapped, and long-pressing the navigation bar could select or copy its labels.
- Fixed: the third Collection tab (Achievements) was cut off on phones.
- Fixed: buttons and cards stayed raised after being tapped on touch screens.

## Changes in 0.1.1

- The deploy workflow moved to the repository root and now builds from `woodimension-web/`.
- Removed compiled `vite.config.js` and similar generated files that overrode `vite.config.ts`.
- Catalogue: added Miniature Personalised Sign, Custom Photo Frame, Wooden 3D Model Kit and Desk Organiser; "Design this piece" only appears for products the Studio supports.
- Studio: every control now changes the preview; clicking a heading no longer selects an option; changing product keeps the shape valid.
- Collection: open, edit, delete, import and back up designs; passport codes are validated, de-duplicated and removable.
- System theme follows the device, the browser bar colour follows the theme, and the device's reduce-motion setting is respected.
- Export downloads work in Safari and Firefox.
- DM Sans and Fraunces are now loaded and work offline.
- iPhone home-screen icon and Apple meta tags; PNG and maskable icons.
- The browser is asked to keep stored designs (important on iPhone).
- Bigger mobile navigation labels; the order timeline becomes a vertical list on phones.
- Android visitors see a link to the Android app; other visitors see a note that the app is Android-only.
- Screen reader fixes: switches, radio groups, tabs and the current page are announced.
- The version number now comes from `package.json`; the code is split into one file per screen.
- Build tools moved to `devDependencies`.

## Online service (Woodimension's Firebase project)

- **What it does:** Review & request sends the request to Woodimension (one write that needs a connection: offline, nothing is sent and the person is told). My Orders and the order pages read your own requests back, so approval, price, collection date and messages from Woodimension appear here. Until Woodimension approves it, a request can be cancelled from its order page. The catalogue shows the products Woodimension has published (a saved copy is kept for offline), falling back to the built-in samples.
- **Who you are:** a random guest identity (Firebase anonymous sign-in) kept in this browser. No name, email or phone number. Clearing the browser's data loses the link to your earlier requests.
- **Safety:** the Firestore security rules (`backend/firestore.rules`) decide what anyone can do; the values in `src/cloud/firebaseConfig.ts` identify the project and grant nothing. The page's Content-Security-Policy (`index.html`) allows connections only to `firestore.googleapis.com`, `identitytoolkit.googleapis.com` and `securetoken.googleapis.com`. No analytics or other optional Firebase services are started.
- **Code:** `src/cloud/` (`mapping.ts` is pure and checked by `npm run check:cloud`; `client.ts` is the only file that touches Firebase and is loaded on demand).
- **Without it:** build with `VITE_ONLINE=0` for the old sample-only behaviour.
- **Local development:** start the backend emulators (`backend/`: `npm run emulators`, `npm run seed`), then `VITE_USE_EMULATOR=1 npm run dev`. Emulator mode never touches the real project.
