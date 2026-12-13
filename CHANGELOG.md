# Woodimension changelog

The same changes are shown in the app under **Profile › About › What's new**
(`app/src/main/java/com/woodimension/app/ui/profile/WhatsNewScreen.kt`). Keep the two in step.

## 1.6.3

With Woodimension for Wear OS 0.5.6 (unchanged).

### Short release notes (fits a 500-character store limit)

```
• Theme shockwave: a soft ripple, like a drop in a pond
• Fixed: no flash when the theme changes
```

### Changed

- **Theme shockwave** (experimental): rebuilt as a ripple in one AGSL shader (`ThemeShockwave.kt`, Android 13 or newer). The old screen's picture is an input to the shader and melts into the new theme across a wide band behind the front, so there's no hard edge (it used to be cut away with a clip path, which left a sharp line under the glow). A train of rings follows the front, faint at the front, swelling and then dying away; they bend the content, and their crests catch light broken into streaks spaced along each ring (so they never bunch into spokes), with a faint shade behind each crest. The rings settle as they spread, and the middle stays calm. The wave runs a little longer (4 s) so the rings finish crossing the screen. Older phones get a soft fading edge and a few fading rings.

### Fixed

- The new theme flashed across the whole screen for about 100 ms when the wave began: the picture of the old screen only showed once the wave had started moving, while the theme underneath had already changed. It now shows from the moment it's taken.

## 1.6.2

With Woodimension for Wear OS 0.5.6.

### Short release notes (fits a 500-character store limit)

```
• Your watch follows this app's dark mode (Match my phone)
• Watch: Light mode, smoother scrolling and Card swipe
```

### Added

- **Match my phone follows dark mode** (phone + Watch 0.5.6): the phone sends whether it's showing dark mode (`WatchAppearance.dark`: its App theme, or the system's when it follows the system; `AppContainer.systemDark` is kept up to date from `WoodimensionApplication.onConfigurationChanged`, so the watch follows a scheduled switch while the app runs). The watch shows light or dark to match, and hides its own Light mode switch while it does. Optional both ways: older phones don't send it (the watch keeps its own setting) and older watches ignore it. Tested.

## Woodimension for Wear OS 0.5.5

Attached to the 1.6.1 release in place of 0.5.4 (the phone app is unchanged).

### Added

- **Light mode** (Settings › Appearance): light backgrounds with dark text. It's the watch's own choice, so it also works while matching the phone. Every colour theme has a light version (`WatchPalettes.lightScheme`), including Watch face colours (its colours become the seeds); High contrast and Highlight strength still apply. The window behind the app is light too, so it doesn't flash black when it opens.

### Fixed

- The clock uses the theme's text colour (it was faint on a light background).
- Sync now's confirmation (and the "No phone" dialogs) use colours that show on a light background.

## Woodimension for Wear OS 0.5.4

Attached to the 1.6.1 release in place of 0.5.3 (the phone app is unchanged).

### Fixed

- Scrolling: the Christmas banner, headings, paragraphs, "How it works", step bars and design previews no longer slide over their neighbours and vanish at the screen's edge; they shrink and fade like the cards (`edgeTransform` in `Components.kt`, the list's own container and content transformations for items that aren't surfaces).
- Card swipe no longer bounces at the end of a tab change: it eases to a stop at any animation strength (critically damped springs). A page now knows whether it's coming in or going out instead of guessing from a spring that overshoots, and only Living bounces on purpose.

## 1.6.1

With Woodimension for Wear OS 0.5.3.

### Short release notes (fits a 500-character store limit)

```
• Open on phone: open a Shop product from your watch
• Resume a design from your watch in Creative Studio
```

### Added

- **Open on phone** (Watch 0.5.3 + phone): a Shop product on the watch has an Open edge button that opens its page on the phone; a design has Resume, which opens it in Creative Studio. The watch uses `RemoteActivityHelper` (`androidx.wear:wear-remote-interactions` 1.2.0) with the M3E `OpenOnPhoneDialog` ("No phone" when it can't reach it), and targets the same app (release or demo).
- The phone accepts `woodimension://open/product/<id>` and `woodimension://open/design/<id>` (`WatchLink.parseOpen`, strict, tested) and sends each design's number to the watch (`WatchDesign.id`, optional: older watches ignore it, older phones don't send it and Resume stays hidden).

## Woodimension for Wear OS 0.5.2

Attached to the 1.6.0 release in place of 0.5.1 (the phone app is unchanged).

### Fixed

- Battery: the Sync icon's spin, the pairing ring (with Reduce motion), the Christmas banner's snow and the shelf lamp no longer run all the time. The snow and the lamp move for about 12 seconds and then rest on Balanced (`sceneTime` in `Components.kt`); they keep going on Quality and stay still on Performance.
- The welcome tour's pages were cut off at large text sizes: each page now scrolls, and nothing runs under the page dots or the ring.
- The ring's buttons are bigger to tap (42 dp, as far as the ring allows); TalkBack reads each slider by its name.
- Cards that only show information were disabled buttons (TalkBack said "disabled"); they are plain cards now.
- Watch face colours: a new watch face shows when you come back to the app, without a restart. The tile follows Highlight strength, and is only redrawn when its colours change.
- No clock over the white pickup code.
- Orders, products and pieces keep their place in lists when a new copy arrives (stable list keys).

### Added

- "Update the watch app" on Home when the phone sends a copy in a newer format (`WatchSnapshotCodec.isNewer`).

### Changed (Material 3 Expressive)

- The welcome tour uses the pager scaffold (pages shrink a little as they leave), with Start on an edge button.
- Order history and news are title cards; Home shows shimmering placeholders until the first copy arrives.
- Buttons, dialogs and pages move the expressive way, or the standard way with Reduce motion or Performance.

## Woodimension for Wear OS 0.5.1

Attached to the 1.6.0 release in place of 0.5.0 (the phone app is unchanged).

### Fixed

- An order, pickup code, piece or design that was open could switch to a different one (or go blank) when a new copy came from the phone and the list changed order. They now open by their own reference or serial (`WatchStore.kt` keys, `route()`), so the pickup code always belongs to the order you opened.
- With Swipe between screens, the pages could still be swiped while the app tour was running.
- Sync now kept saying "Asked your phone for the latest" until you left Home, and could be tapped again while it was asking.
- Forget this phone stayed on "Tap again to forget" after the first tap, so a stray tap later could unpair the watch.
- The tile's Pickup code button opened a second copy of the app on top of an open one (`launchMode="singleTask"`), and with no copy from the phone yet it could jump to a code later on.
- Forgetting the phone now also clears, straight away, which ready orders have been seen.

### Changed (Material 3 Expressive)

- Edge buttons for the main action: Pickup code at the end of a ready order (the button under the progress stays), Show on the Shop's Filter, Forget on Watch and phone.
- Forget this phone asks in a dialog; Sync now answers with a success or "No phone" confirmation.
- Button groups: Grid, List and Shelf in My collection (the pressed one widens and changes shape), and the two buttons on the app tour card and the tour offer on Home.

## 1.6.0

With Woodimension Studio 0.10.0 (the watch stays on 0.5.0).

### Short release notes (fits a 500-character store limit)

```
• Ideas: 22 ready-made designs, just add a name
• Basket: send several designs as one request
• Save 10% on 3 pieces, 15% on 5, 20% on 10
• Real prices for every new product
• See how long your request usually takes
• Photo-only designs can now be sent
```

### Added

- **Ideas** (`designkit/.../DesignIdeas.kt`, `ui/studio/IdeasScreen.kt`): 22 ready-made designs for all 11 products, filtered by occasion, this season's first. Type a name, see it live, Make it opens it in Creative Studio. On Home (Ideas widget), each Shop product page and in Studio.
- **Basket** (`ui/orders/BasketScreen.kt`, `designkit/.../RequestPieces.kt`): up to 10 designs, 1–20 of each, sent as one request through `submitOrder` (stored as the order's `items`). Order pages list every piece. Room v10 (`orders.items_json`).
- **Multi-piece discount and ready times** (`pricing.json` multiPiece, readyDays, slow): 3+ pieces 10% off, 5+ 15%, 10+ 20%; usually 1–2 days for up to 3 pieces, 2–4 for up to 6, 5–7 beyond. Wall art and desk organisers usually take 3–5 days and can be ready separately.
- **Real prices** (`pricing.json` products): name stand €10/€11, gaming decor €9/€10, wall art €22/€25, ornaments €5, phone stand €8, mini sign €6/€8, photo frame €14, desk organiser €16; engraving your own photo +€2.

### Fixed

- A design with only a photo (no text) could not be sent.
- An unsaved draft forgot a keychain's size and personalised back.

## 1.5.0

With Woodimension for Wear OS 0.5.0 and Woodimension Studio 0.9.0.

### Short release notes (fits a 500-character store limit)

```
• 8 more products in Creative Studio: name stands, ornaments, wall art and more
• Add your own photo, on the front or a keychain's back
• Crop it to fit, or show the whole photo
• Your photo stays on your phone and is checked there first
• Your watch gets the new Home, Shop and Discover
```

### Added

- **8 more products in Creative Studio** (`designkit/.../ProductPieces.kt`): name stand, gaming decor, layered 3D wall art, Christmas ornament, phone stand, mini sign, photo frame and desk organiser, each with its own shapes; long names shrink to stay on one line. Studio's laser files carry every piece (bases with slots, kickstand, wall-art layers, frame back and easel, organiser panels). Model kit is left for later.
- **Your own photo** (`data/photos/`, `ui/studio/PhotoSection.kt`): on the front, and on a keychain's personalised back (Back › Photo). Kept only in the app's private storage, re-saved without hidden details (location); never uploaded: a request only says there is a photo (`engraving.photo`). The customer emails it from the request's page (`OrderPhotoCard`), already cropped.
- **Photo check on the phone** (`PhotoCheck.kt`): nsfw_model (MIT) on LiteRT blocks nudity and sexual content before a photo can be used; fails closed. Studio asks staff to confirm they checked each photo before approving.
- **Crop your photo**: move and zoom into the photo's space, or fit the whole photo (Room v9, `photo_crop`).
- **Woodimension for Wear OS 0.5.0**: the new Home, Shop, Discover and collection views on the watch, with a tour.

### Improved

- Data export includes your photos; restoring checks them again. Delete all my data removes them.
- The Privacy page explains photos; Home's New design card lists the new products.

## 1.4.1

With Woodimension for Wear OS 0.4.2 (unchanged) and Woodimension Studio 0.8.1.

### Short release notes (fits a 500-character store limit)

```
• A new Home you can customise, with your designs up front
• A Christmas banner that follows the time of day
• The Shop: every product, with a filter
• A quick guided tour for new users
• A livelier navigation pill and dark mode fixes
```

### Added

- **New Home** (`ui/home`): widgets (`HomeWidget`, saved as `home_layout`) — seasonal banner, Your designs, categories, featured products, how it works, news, your pieces, badges — that you move, remove and add with the pen button (Customise Home). Split floating button: Resume (last design) + an arrow that opens another design and My orders; just the arrow once scrolled. My orders in the title bar with the count in progress.
- **Seasonal banner** (`Seasons`): changes by date; at Christmas a drawn scene (`FestiveScene.kt`) with lights on a cable, snow, a snowman, tyre tracks and a cottage, following the time of day (`skyAt`), with a Banner time setting (Live or a chosen time, `banner_hour`).
- **Shop tab** (replaces Profile in the navigation bar; Profile opens from Home's avatar): every product with a Filter sheet (`ShopFilter`: product, price band, wood, availability, Creative Studio, sort).
- **Guided tour** (`ui/guide/AppTour.kt`): offered 2 s after a new user's welcome tour (`home_tour_pending`), spotlight over the banner, your designs, My orders, the pen, Profile and each tab; Profile › Take the app tour.
- **Shelf lighting** (Experimental): a swaying lamp with a beam and dust over the display shelf.

### Improved

- Navigation pill: deeper colour and shadow, Black-weight labels, filled icons, a random Material 3 Expressive shape behind the chosen icon.
- My collection: Grid / List / Shelf as connected toggle buttons that widen when pressed.

### Fixed

- Dark mode: icons in a see-through title bar (and anything outside a surface) were black; they now use the theme colour (app and Studio).
- Living page transition: the scroll lean always settles at the top or bottom of a page.

## 1.3.0

With Woodimension for Wear OS 0.4.2 (unchanged) and Woodimension Studio 0.8.1.

### Short release notes (fits a 500-character store limit)

```
• Real wood: the Rounded tag keychain is shown in real birch, in the preview and in AR
• AR edges look like real laser-cut plywood
• Woodimension's own care guide for keychains, bookmarks and coasters
• Care reminders per piece: monthly for keychains and coasters, every 3 months for bookmarks
```

### Added

- **Real wood:** photos of real Rounded tags (Small, Medium, Large) in `res/drawable-nodpi/wood_tag_*.webp`, 12 px per mm, straightened to the exact outline, lighting evened out and everything outside the wood (desk, hole) filled with the piece's own grain. Used as the wood in Creative Studio's preview, the back preview (mirrored) and AR (`WoodPhotos.kt`). Other shapes keep the drawn wood until they're photographed.
- **AR edge:** 12 layers through the 3 mm, coloured from photos of real edges: three burnt plies with lighter glue lines.
- **Care guide:** Woodimension's Birch Wood Care Guide in `WoodCare.kt` (birch guide) and `CareContent` (quick care card plus keychain, bookmark and coaster care on product pages and passports; Discover guides General cleaning, Caring for keychains, Caring for bookmarks and Caring for coasters, replacing Everyday care and Refreshing coasters). The website shows the same care.
- **Care reminders per product** (`WoodCare.planFor`): keychains and coasters every 30 days, with the deeper care (wax, a fresh coat of finish) every third reminder; bookmarks every 90 days; other products follow their wood's guide.

## 1.2.0

With Woodimension for Wear OS 0.4.2 and Woodimension Studio 0.8.0.

### Short release notes (fits a 500-character store limit)

```
• Real keychain sizes: Small, Medium and Large, 3 mm birch
• Real prices: from €5, paid when you collect
• The back of your keychain: the Woodimension logo, or personalise it with text or a picture (+€2)
• AR pieces sit flat on the table instead of floating
```

### Added

- **Keychain sizes:** Small 61 × 34 mm, Medium 82.5 × 46 mm, Large 104 × 58 mm (Rounded Tag corner radius 10, 13 and 17 mm); the other shapes fit inside the same box; the punch hole is 7.74 mm, centred 10.84 mm from the edge, on every shape and size. All measurements in designkit's `KeychainSizes.kt`. New designs start on Medium; designs saved before are Small.
- **Prices** from `designkit/src/main/resources/pricing.json` (the app, Studio and the website read it): Small €5, Medium €7, Large €10; Shield, Heart and Flower +€1; personalised back +€2.
- **Keychain backs:** every back gets the Woodimension logo badge (1 cm, top-right where it fits). A personalised back puts the logo on a chosen side with a short divider, and text (any engraving font and size) or one of 12 built-in pictures opposite. Creative Studio's Back section shows it as you'll see it turned over.
- Saved designs: database version 7 (sizes in 6, backs in 7), with tests; backups and requests carry both.

### Fixed

- AR: pieces floated above (or sank into) the table because the phone mapped a surface that wasn't there, very close to the camera. Readings closer than 20 cm, and surfaces less than 18 cm below the phone, are ignored; the hint asks to lift the phone.
- Engraving files: rounded corners are written as single curves; the hexagon and flower fill their size exactly; text sits beside or below the hole.

### Woodimension for Wear OS 0.4.2

- Design previews on the watch use the real keychain sizes.

### Woodimension Studio 0.8.0

- Engraving files for keychains at their real size, with the back on a blue layer (flip the piece left to right, then engrave it); the job sheet shows the size and the back. All 6 shapes × 3 sizes checked: mm units, corners, hole, stroke-only cut lines, text as paths.

## Woodimension for Wear OS 0.4.1

Attached to the 1.1.0 release (the phone app is unchanged).

### Fixed

- A choice made on one of the watch's settings pages (for example Navigation › Swipe between screens) wasn't highlighted until the page was opened again, and the tabs didn't switch to swiping until then. Settings pages now update straight away.

## 1.1.0

With Woodimension for Wear OS 0.4.0.

### Short release notes (fits a 500-character store limit)

```
• Swipe between tabs: the page follows your finger and only changes when you let go
• Watch: the ring moves in your navigation bar style, tabs change with your page transition, or swipe between screens instead
• Watch: font, borders, highlight, animation strength, performance; the screen's name shows at the top for a moment
```

### Added

- **Woodimension for Wear OS 0.4.0:** the ring's bubble moves in the phone's navigation bar styles (Magnet can be dragged along the ring); tab changes use the phone's page transitions (Slide, Fade, Zoom, Card swipe, Depth stack, Expand, Living); an Animations screen with live demos; font (Google Sans Flex Rounded or standard, watch font, serif), button borders and thickness, highlight strength, animation strength and performance; a bubble with the screen's name in the clock's place for about two seconds when a screen opens (Settings › Screen name). With Match my phone, all of these follow the phone.
- **Swipe between tabs** (Appearance › Navigation bar, off by default): swipe sideways on a tab's screen to move to the next tab in your page transition. The page follows the finger and only finishes when you let go (past halfway or with a flick), otherwise it springs back; the bar and title stay on your tab until then. Rows that scroll sideways and dragging text in Creative Studio keep their own swipes.
- **Watch: Ring or Swipe between screens** (Settings › Navigation, watch only): without the ring, the main screens sit side by side with page dots, and the page transition follows the finger in the same way.
- Watch Settings grouped into Appearance, Motion and haptics, and Navigation. Magnet can only be dragged from the bubble itself, so the touch bezel keeps scrolling.
- The phone sends the watch its page transition, font, borders, highlight and performance settings too (still only phone to watch).

## 1.0.0

### Short release notes (fits a 500-character store limit)

```
• Woodimension 1.0: no longer a beta. Design, request and follow orders, register and gift pieces, the watch app and the website all work together.
• Still collects no data from you.
• Fixed: Home no longer says online features aren't connected yet.
```

### Changed

- **Version 1.0.0:** the end of the beta. Updates carry on as before.
- README rewritten with new screenshots of the phone app, the watch app and the website on a phone.

### Fixed

- The release app's Home could show an old "Offline-first beta… online registration, ordering and order updates aren't connected yet" notice. It now appears only in the demo app, with its own wording.

## 0.14.1

With Woodimension for Wear OS 0.3.1.

### Short release notes (fits a 500-character store limit)

```
• Engraving text uses the same fixed fonts everywhere, so your preview matches the engraved piece exactly
• Watch: switching between Home, Orders, Collection, News and Settings is smooth again
• Watch: "Updated …" keeps itself current
```

### Changed

- **Engraving fonts:** the five text styles (Rounded, Classic, Modern, Typewriter, Script) now use fixed open-licence fonts bundled in the app (Google Sans Flex, Fraunces, DM Sans, IBM Plex Mono, Dancing Script) instead of the phone's own fonts, and text breaks onto two lines the same way as in Woodimension's engraving files. Existing designs keep their style; the letters may look slightly different.

### Fixed

- **Woodimension for Wear OS 0.3.1:** changing tab blanked the screen for a moment and slid a whole new page in, and going back to Home showed two rings sliding past each other. The main screens now share one ring whose highlight springs to the new tab while the content slides gently towards it. Swipe right or Back returns to Home.
- Watch: the "Updated … ago" line on Home and Settings now keeps itself current while you look at it.

## 0.14.0

With Woodimension for Wear OS 0.3.0.

### Short release notes (fits a 500-character store limit)

```
• Woodimension for Wear OS 0.3.0: "Your piece is ready!" with a buzz, each order's history and a small preview of your design
• Your watch's animations follow your phone's animation settings
• The tile's progress ring is now clearly visible
```

### Added

- **Woodimension for Wear OS 0.3.0:** a "Your piece is ready!" card that pops in with a buzz the first time an order is ready (one tap to the pickup code); each order's history with dates and any message from Woodimension; a small preview of your design (the piece, its hole and the engraving); the watch's animations follow your phone's animation strength and navigation bar style (gentler on the wrist); the watch asks your phone for the latest whenever you open it.
- The phone sends your watch each order's history and design, and your animation settings (still only phone to watch, never online).
- Demo app: a "Demo: move to the next step" button on sample orders, to show tracking (and a paired watch) changing.

### Fixed

- The tile's progress ring was nearly invisible on the black background; done steps now show in the accent colour.

## 0.13.2

### Short release notes (fits a 500-character store limit)

```
• Star and dot patterns in Creative Studio now use only whole shapes: nothing is cut off at the edge or the hole
```

### Changed

- **Creative Studio patterns:** stars and dots are placed only where they fit whole on the piece, never cut off by the edge or over the hole. Whole stars in your existing designs stay where they were; cut-off ones are replaced by whole ones.
- Behind the scenes: the design drawing now lives in a module shared with Woodimension Studio, so the engraving files Woodimension makes match your preview exactly.

## 0.13.1

Email Woodimension.

### Short release notes (fits a 500-character store limit)

```
• Help & support: Email us, if you prefer email to in-app messages
• Send diagnostics can now email a report you've reviewed
• Order requests can be emailed with their PDF, as well as saved
```

### Added

- **Email us** in Help & support: opens your own email app addressed to woodimension.support@gmail.com. Woodimension sees your email address with an email (in-app messages stay anonymous).
- **Send diagnostics** is switched on: after you review the report, your email app opens addressed to woodimensionsupportdiagnostics@gmail.com.
- **Order requests** can be emailed to woodimensionsupportorders@gmail.com with the PDF attached, as well as saved.
- The Privacy page lists the three mailboxes. The app never sends email itself: nothing goes until you press Send in your email app.

## 0.13.0

New animations, with a screen that shows them all.

### Short release notes (fits a 500-character store limit)

```
• New Animations screen: every style plays a demo of itself, tap one to use it
• Three new navigation bar animations: Liquid, Hop and Magnet (swipe along the bar)
• Four new page transitions: Card swipe, Depth stack, Expand and Living
• They follow your finger when you swipe back
```

### Added

- **Animations** (Profile › Appearance › Animations): every navigation bar animation and page transition, each playing a demo of itself on a loop. Tap one to use it.
- **Navigation bar:** **Liquid** (the capsule flows like a drop: its front races ahead, its back follows through a thin neck, then it settles with a wobble), **Hop** (the capsule jumps to the new tab in an arc carrying its icon and lands with a squash) and **Magnet** (the capsule glides with friction and a magnet snaps it in with a click; swipe along the bar to flick it, and the icons lean towards your finger).
- **Page transitions:** **Card swipe** (screens are a deck of cards: changing tabs pulls the top card off towards that side, and deeper screens come in over it from the left), **Depth stack** (the new screen slides over while the one below sinks back), **Expand** (the new screen grows out of the spot you tapped) and **Living** (pages drop in with a bounce, build from the top down and lean a little when you scroll fast). They follow your finger when you swipe back.

### Changed

- Appearance has an **Animations** row in place of the Page transitions buttons, and Navigation bar links to the same screen.
- Performance mode and Reduce motion still use their own quicker, calmer motion.

## 0.12.0

See it in your room: augmented reality in Creative Studio.

### Short release notes (fits a 500-character store limit)

```
• See it in your room: place your keychain, bookmark or coaster design on a real table at its real size
• Turn it and move it, with a soft shadow where it rests
• A light check and tips for the steadiest view
• The camera is used only on that screen; nothing is recorded, saved or sent
```

### Added

- **See it in your room** (Creative Studio › the size card): your flat design (keychain, bookmark or coaster) cut to its shape, with its engraving and wood edge, placed on a table or desk at its estimated real size. Place here, Turn and Move. It finds the nearest real surface (not the floor behind a desk) using the phone's depth sensing, rests exactly on it with a soft contact shadow, and holds still instead of following ARCore's tiny corrections.
- **Light check:** a Light good / low / too dark chip, a note when the light is low, and tips (ⓘ) for a steady view.
- Needs Google Play Services for AR (most recent phones); the button only shows on phones that can use it. The camera is asked for only when you open that screen, and the picture stays on your phone. Uses ARCore through SceneView (Google's Filament renderer).

### Changed

- The app is larger (about 17 MB, was 7 MB) because of the 3D renderer.
- New permission: camera (only for See it in your room).

## 0.11.0

With Woodimension for Wear OS 0.2.0.

### Short release notes (fits a 500-character store limit)

```
• Woodimension for Wear OS 0.2.0: new look, a floating half ring to get around, a tour and a gesture guide
• A watch face complication and a better tile with a Pickup code button
• Your watch can match your phone's theme, text size and motion settings
```

### Added

- **Match my phone:** the phone now sends its colour theme, text size, bold text, reduced motion and haptics to a paired watch (nothing else, and still only phone to watch).
- **Woodimension for Wear OS 0.2.0:** Wear OS Material 3 (items morph at the round edges; crown and bezel scrolling with haptic ticks); a floating half ring at the bottom for Home, Orders, Collection, News and Settings; Settings with Match my phone or the watch's own theme (eight, including the watch face's colours), text size, bold, high contrast, reduce motion and haptics; animations throughout (all off with reduce motion); a welcome tour after pairing and a hands-on navigation guide; a Material 3 tile with a progress ring and a Pickup code button; a watch face complication (short text, ring or long text); the pickup code at full brightness with the screen kept on.
- **New icons:** an orange W for Woodimension for Wear OS, and DEMO icons for the demo phone and watch apps.

## 0.10.0

Safer pickups, with Woodimension Studio 0.5.0.

### Short release notes (fits a 500-character store limit)

```
• Safer pickups: the QR code of an order that's ready to collect now holds a one-time pickup code
• Woodimension scans it and checks your piece with you before handing it over
```

### Changed

- **Safer pickups:** when an order becomes ready to collect, Woodimension gives it a one-time pickup secret that only your app can read. The pickup QR code (phone and watch) now holds the order reference and that secret. Studio scans it, checks the piece with you, and the server hands it over only if it matches, once. Your watch gets it automatically; Woodimension for Wear OS needs no update.
- Saved orders move to a new database version (5) with the pickup secret; nothing is lost.

### Backend

- `adminConfirmHandover` (staff only, App Check): hands an order over after checking the secret; recorded in the audit log. `adminSetOrderStatus` and Studio give ready orders a pickup secret, and an order collected in person can no longer be marked collected directly (rules and function).

## 0.9.1

A small change, with Woodimension for Wear OS 0.1.1.

### Short release notes (fits a 500-character store limit)

```
• The demo app (and its widget, watch app and tile) is now called "Woodimension Demo"
```

### Changed

- **Demo builds are called "Woodimension Demo":** the demo phone app, its home-screen widget, the demo watch app and its tile, so they can't be mistaken for the real Woodimension. The real apps keep their name. Woodimension for Wear OS 0.1.1 has only this change.

## 0.9.0

Woodimension comes to Wear OS.

### Short release notes (fits a 500-character store limit)

```
• New: Woodimension for Wear OS – orders with the pickup code, your collection and news on your watch, plus a tile
• Pair it in Profile › Wear OS watch with the code your watch shows
• The watch gets a read-only copy straight from your phone; nothing goes through Woodimension
```

### Added

- **Woodimension for Wear OS 0.1.0** (separate APK, `Woodimension-Watch-0.1.0.apk`): My orders (stage, progress, Woodimension's message, and the pickup QR code when it's ready), My collection (passport details with the public serial), News and notices (including "a new version is out"), and a tile with your latest order. Wear OS 3 or newer.
- **Profile › Wear OS watch:** pair a watch by typing the 6-digit code it shows (codes last 10 minutes; five wrong tries make a new one), Sync now, and Unpair (which wipes the watch's copy).
- The phone sends the watch a fresh copy by itself whenever orders, the collection, news or notices change.

### Privacy

- The copy goes straight to the watch over Wear OS's own phone–watch link (Google Play services Wearable). Nothing reaches Woodimension, no private registration codes are sent, and a pickup code holds only the order reference. The watch app has no internet permission and no other permissions. Privacy information has a new section about it.

## 0.8.2

A small fix.

### Short release notes (fits a 500-character store limit)

```
• Cancelling a request no longer shows "Cancelled by you." as a message from Woodimension
```

### Fixed

- **Your own cancel:** "Cancelled by you." stays on the order's timeline but is no longer shown in the "Message from Woodimension" box. An earlier real message from Woodimension still shows. (Also on the website.)

## 0.8.1

Fixes found by a live gifting test.

### Short release notes (fits a 500-character store limit)

```
• Registered pieces now get their serial number (passport, NFC tags, gifts)
• Registering and gifting wait longer for the server instead of giving up
• Clearer note on the Register screen
```

### Fixed

- **Serial numbers:** Woodimension's service now gives every certificate code a public serial number (WDS-year-type-number) and sends it back when a piece is registered or received as a gift; a gift keeps the piece's serial. Pieces registered before this get their serial the next time the app opens (a few at a time).
- **Timeouts:** registering and gifting wait up to 45 seconds (was 20) and say "this can take a moment", so a server waking up after a quiet spell no longer shows "Couldn't reach Woodimension".
- **Register screen:** release builds no longer say registration is "still under development".

## 0.8.0

Real gifting and foldables. Woodimension still collects no data from you.

### Short release notes (fits a 500-character store limit)

```
• Give a registered piece to someone with a one-time gift code
• Foldables: Creative Studio and the catalogue line up with the fold
• The widget picker shows a preview of the widget
```

### Added

- **Gifting now works with Woodimension's service.** Make a gift code on a passport; when the new owner enters it they get the piece and their own new certificate code, and yours stops working. To check the piece is yours, its private code is sent once over HTTPS, as at registration; it isn't stored, and no name or contact details are sent. Gift codes last 14 days and work once.
- **Foldables:** half open, Creative Studio puts the preview and the controls on either side of the fold, and the catalogue splits at the fold like a book (androidx.window).
- **Widget preview** in the launcher's widget picker.

### Changed

- Privacy page: what giving and receiving a piece sends.
- A piece's size keeps its unit on the same line.

## 0.7.0

Android polish and the update finder. Woodimension still collects no data from you.

### Short release notes (fits a 500-character store limit)

```
• Home-screen widget: your latest order or next care reminder
• Optional update reminders, 1 day or 1 week after a new version
• Product beside the list and a wider shelf on tablets and foldables
• Still loading shape with Reduce motion
```

### Added

- **Home-screen widget** (Jetpack Glance): the latest order still in progress, otherwise the next care reminder, otherwise "Nothing to show right now". Tapping it opens the order or piece. Light and dark, wallpaper colours on Android 12+. Reads only what's saved on the phone.
- **Update reminders** (Check for updates): Off (default), 1 day or 1 week after a version is published on GitHub. Checked at most once a day on a network connection; one notification per version; tapping it shows what's new since your version. "App updates" in Settings › Notifications now works on the phone. The demo has *Send a sample reminder now*.
- **Two-pane catalogue** on tablets and unfolded foldables, and **two shelves side by side** on wide screens (pieces keep their places).

### Changed

- The loading shape stays still with Reduce motion or Remove animations.
- Privacy page: update reminders and the widget.

## 0.6.0

Passports and collection: QR codes for pickup, gifting and NFC tags. Woodimension still collects no data from you.

### Short release notes (fits a 500-character store limit)

```
• QR code to show when you collect an order (works offline)
• Give a registered piece as a gift with a one-time code
• Gift versions of shared designs and passports
• Tap a piece's NFC tag to open its passport, or write a tag
```

### Added

- **Collection QR code** on orders that are ready to collect: only the order reference, offline, full screen and bright.
- **Give a piece as a gift** (passport › Give this piece to someone) and **Received a gift?** (Register, Home & Gifts). Only the public serial number is sent; the new owner gets their own registration code. Needs Woodimension's online service (a sample in the demo).
- **Gift versions** of the shared design spec, design picture and passport image: "Made for you", without the reference, badge or price.
- **NFC passport tags**: tapping a tag opens the piece's passport; passports can write a tag. Tags hold only the public serial number. Hidden on phones without NFC. Adds the NFC permission (no prompt).

### Fixed

- A link or notification that opened the app from closed went to Home instead of its screen.

## 0.5.0

Creative Studio, part two: prices, sizes and new ways to look at your design. Everything is worked out on your phone; nothing new is sent anywhere.

### Short release notes (fits a 500-character store limit)

```
• Live price estimate while you design
• Approximate sizes, plus warnings for text that won't engrave well
• Engraving close-up and a real-size view with a ruler
• Compare saved designs side by side, or one design in each wood
• Choose centimetres or inches
```

### Added

- **Live price estimate** in Creative Studio, inside the product's price range. Woodimension confirms the final price.
- **Approximate sizes** in Studio, on the review screen and in requests, with **warnings** when text is cut off, split over two lines, too small, script too thin, or too close to the edge or hole. Warnings are advice only.
- **Engraving close-up**: pinch to zoom, and see Light, Medium and Deep side by side.
- **Show at real size**: the design at its approximate real size on screen, with a ruler to check it.
- **Compare designs** (My designs › Compare): up to three saved designs side by side, or one design in each wood.
- **Measurements** setting (Appearance): centimetres or inches, also used for sizes on product pages.

### Note

Sizes and price rules are estimates until Woodimension publishes its own; the app always says Woodimension confirms them.

## 0.4.1

A way to suggest ideas. Woodimension still collects no data from you: a feature request carries only what you type.

### Short release notes (fits a 500-character store limit)

```
• Request a feature: tell Woodimension your idea from Profile or Help & support
• Only what you type is sent; nothing else is attached
```

### Added

- **Request a feature** in Profile and in Help & support. It opens a short form; Woodimension receives only what you type and press Send on, you can read replies, and you can delete the request whenever you like.

### Changed

- The "Suggestion" topic in Help & support is now called **Feature request**.

## 0.4.0

> **Woodimension collects no data from you.** There is no analytics, no tracking, no automatic crash or diagnostics reports and no usage statistics. The only things that ever reach Woodimension are the ones you start yourself: a request you send, a vote you cast, a code you register, a message you choose to write, and (only if you switch on notifications about orders or replies) a push address. Nothing else is attached, ever.

Help & support, notices from Woodimension, live Labs and a clearer privacy page. Everything below is new since 0.3.5.

### Short release notes (fits a 500-character store limit)

```
• Woodimension collects no data from you: no analytics, tracking or automatic reports
• Help & support: optionally write to Woodimension; only what you type is sent
• Replies to your messages as an optional notification
• Notices and "new version" cards from Woodimension on Home
• Labs projects can now come from Woodimension
• A clearer Privacy page
• A new app icon
```

### Added

- **Help & support** (Profile): write to Woodimension, optionally. It receives only what you type and press Send on, plus the time and your random guest identity: no device details, logs, location, contacts or settings. Read replies in the app, delete a conversation (and every message in it) whenever you like; closed conversations are deleted after 90 days. Opening the screen sends nothing and creates no account.
- **Replies to your messages:** a notification kind in Profile › Notifications. It hides its details on the lock screen and never contains the reply.
- **Notices on Home:** a maintenance note, a short message, or a "version X is out" card, when Woodimension switches one on. The app only downloads these; nothing about you is sent.
- **Labs from Woodimension:** projects Woodimension publishes appear in Woodimension Labs, and the built-in ones stay until then.

### Changed

- **A new app icon:** a wooden W in three woods on dark green, for the release and the demo build, with a matching silhouette for Android's themed icons.
- **Privacy information** rewritten to match what the app really does, with a new "What Woodimension does not collect" section.
- **Send diagnostics** wording: the report stays on your phone and the app never uploads it.
- **Support form** scrolls and lifts above the keyboard, so Send is always reachable.

## 0.3.5

A font choice, a bold switch and a fresh shape on Home and Profile each visit, plus news and polls that show up while you use the app. Everything below is new since 0.3.4.

### Short release notes (fits a 500-character store limit)

```
• Choose your font: Google Sans Flex Rounded (default), Google Sans Flex, System font or Serif
• A Bold text switch for a heavier look
• The Profile badge and the spinning logo on Home take a new shape every visit
• An open poll card on Home
• News appears while you use the app, not only after a restart
```

### Added

- **Font** (Profile › Appearance › Font): **Google Sans Flex Rounded** (the default), **Google Sans Flex**, **System font** and **Serif**, each previewed in its own font, applied across the whole app.
- **Bold text:** steps every text weight up two levels (Normal to SemiBold, up to Black). Off by default.
- **A fresh shape every visit:** the letter badge on Profile and the spinning logo on Home pick a different shape each time you open them, never the same one twice in a row. The logo turns at the same speed whichever shape it has.
- **Open poll on Home:** a card appears when a poll is waiting for your vote, and takes you to Woodimension Labs.

### Changed

- **News** on Home, Discover and Labs updates as new posts arrive and refreshes when you open the screen. It used to read the news once, when the screen was created.
- **Google Sans Flex is bundled** (SIL Open Font Licence), so the brand font shows on every phone. Before, the app fell back to the system font because the file wasn't included. The app is about 2 MB bigger.

## 0.3.4

Woodimension now talks to Woodimension: send a request and follow it, register products with a verified code, read the workshop's news, vote in polls and (if you want) get notifications. Everything below is new since 0.3.3.

### Short release notes (fits a 500-character store limit)

```
• Connected to Woodimension: send requests, follow your order and cancel before approval
• Verified product registration with the code from your certificate
• News from the workshop and real, anonymous community polls
• Optional notifications for news, polls and order updates (off until you switch them on)
• The floating bar now follows your settings on tablets
• Dates shown day first (12-12-2026)
```

### Added

- **Online requests and orders.** A request you send reaches Woodimension. You can follow its progress, read updates and cancel it until it's approved. Nothing is shown as sent until Woodimension has received it; offline, it says so instead of queueing it.
- **Verified registration.** Woodimension checks the code on your certificate and claims it for you, so each code works once. The code is sent over HTTPS to check it and is never part of an export, share, QR code or notification.
- **News** from Woodimension in Discover and on Home, saved for offline. The built-in posts show until Woodimension publishes its own.
- **Community polls** in Labs: one anonymous vote each; counts appear when Woodimension shares the results.
- **Optional notifications** (Profile › Notifications): News from Woodimension, New community polls, and order updates (design approved, changes requested, manufacturing progress, ready for collection). Everything is off until you switch it on and allow Android's notification permission. Order updates never name your product or price and are hidden on the lock screen.
- **Online catalogue:** products Woodimension publishes replace the built-in samples.

### Changed

- **Tablets:** the floating pill now follows Appearance › Navigation bar (bottom, or side in landscape). The Classic style still uses the side rail.
- **Dates** are shown day first, like 12-12-2026.
- The app asks Android for the normal install-time `c2dm.RECEIVE` permission, which push messages need. The demo build doesn't have it.

## 0.3.3

The biggest update so far, with lots of changes and additions: how the app moves, a new look for the landscape bar, a new Update screen and an experimental theme switch. Everything below is new since 0.3.0.

### Short release notes (fits a 500-character store limit)

```
• The biggest update so far: lots of changes and additions
• Animation: three pill presets (Calm, Bouncy, Jelly), page transitions (Slide, Fade, Zoom) and a 12-step Animation strength slider
• A redesigned side pill in landscape, clear of the camera cutout, with content sliding behind it
• Update screen: What's new shows what changed since your version
• Experimental: a shockwave when switching between light and dark
```

### Added

- **Pill animation presets** (Profile › Appearance › Navigation bar › Animation): **Calm** (a smooth glide, no bounce), **Bouncy** (the pill's earlier feel) and **Jelly** (tabs squish when pressed, the capsule stretches as it moves and the icon pops, the new default). A sample bar lets you tap and try each one.
- **Page transitions** (Appearance › Motion and feedback): **Slide** (as before), **Fade**, and a new **Zoom** that zooms in when you go to a tab on the right and out when you go to one on the left. Performance mode and Reduce motion keep their own quick transitions.
- **Animation strength:** a 12-step slider from **Softer** to **Rougher** for every spring in the app (page slides, sheets, switches). The middle step keeps the app as it was; Softer settles without overshoot, Rougher bounces more.
- **Theme shockwave (experimental, Settings › Experimental features):** switching from dark to light zooms the content out and blurs it, then a thick glowing wave rises from the bottom to the top over three seconds, rippling the content and clearing the blur as it passes. Switching to dark does the same from the top down. Off by default, skipped with Reduce motion; the blur needs Android 12 and the ripple Android 13.
- **What's new in the update:** on the Check for updates screen, **What's new** opens a screen listing what changed in every release newer than yours, instead of opening GitHub.
- **Camera cutout:** the navigation pill and screens now stay clear of the camera cutout even on phones that draw under it without reporting it (for example with Samsung's "Hide camera cutout" turned off).
- Four new saved settings (pill animation, animation strength, page transition and the shockwave switch), included in your data backup.

### Changed

- **The landscape side bar** is rebuilt from the bottom pill: the selected tab's name sits under its icon, the capsule moves with the same springs, and the bar is clear of the camera. The selected name is drawn a little larger, so it looks bolder on any font.
- **Screens run the full width in landscape.** Rows and the title bar slide behind the side pill and come out the other side, and floating buttons move clear of it.
- **Saved-as-PDF requests** no longer say they were sent: the order says it's saved as a PDF to send to Woodimension, and "Made" instead of "Last updated by Woodimension". The online-ordering notice now mentions the PDF route.

### Removed

- The old horizontal side-pill look.
- The side padding that cut sideways-scrolling rows off in a straight line beside the side pill.
- The **What's new** button's link to the GitHub page.

## 0.3.0 (Open Beta)

The first **Open Beta**: public, but still being worked on. Your data, requests without the online service, and wood care reminders. Everything below is new
since 0.2.9.

### Added

- **Your data** (Profile › Your data): export everything the app stores to one .zip file (a readable JSON file, a short readme and a preview picture of each design), restore from a file (showing what's in it first, then "Add to what's here" or "Replace everything"; broken, newer or non-Woodimension files are refused with a plain explanation), and delete all data (asks twice, offers an export first, then the welcome tour starts again). Private registration codes are left out unless switched on. Android's own backup stays off: it copies nothing.
- **Save as PDF / Send by email** on Review & request while the online service isn't set up. The PDF is one page with the preview and every detail. Email appears only once `OrdersConfig.EMAIL_ADDRESS` is filled in. The request is kept in My orders as "Sent by email" or "Saved as a PDF", and says its tracking won't update by itself.
- **Wood care guides** for birch and spruce, from a piece's passport and My collection, and **care reminders** per piece, scheduled with WorkManager (kept across restarts and updates). A new **Care reminders** kind in Settings › Notifications. Marking care as done on three pieces counts toward Wood Care Expert.

### Behind the scenes

- **Database version 4** (migration 3 → 4, with device migration tests): care reminder fields on registered products, and how each order was sent.
- New library: WorkManager. Test-only: Room testing.
- Placeholders to fill in: see `WoodCare.kt` (care text and intervals, the number of care actions for Wood Care Expert) and `OrdersConfig.kt` (orders email).

## 0.2.9

Round back buttons and the fading title bar everywhere. Everything below is new since 0.2.8.

### Short release notes (fits a 500-character store limit)

```
• Every screen with a back button now has the round back button, with more room before the title
• Fading interfaces (experimental) now works on every screen: content blurs and fades into the top bar as you scroll
```

### Changed

- **Round back buttons on every remaining screen:** Product catalogue, product pages, your registered products (with their passport), wood pages, care guides, Woodimension Labs, My orders, order tracking, badge details, Navigation bar, Register a product and Review & request, with a little more space between the button and the title.
- **Fading interfaces (experimental) on those screens too.** With it on in Settings › Experimental features, content on every screen now scrolls up under the top bar and softly blurs and fades into it.

## 0.2.8

A big look-and-feel update: an experimental fading title bar, a clearer side pill in landscape,
circular back buttons and a tidier What's new. Everything below is new since 0.2.7.

### Short release notes (fits a 500-character store limit)

```
• New experiment: Fading interfaces, content blurs and fades into the title bar as you scroll
• Sideways pill: choose the top or bottom end of the phone; names now sit inside the bubble
• Fixed a square block behind the sideways pill
• Round back buttons and more room for titles in Settings
• Bold pill labels; What's new shows the newest version first
```

### Added

- **Fading interfaces (experimental).** In Settings › Experimental features. On the tabs (Home, Collection, Studio, Discover, Profile) and on Appearance, Performance, Notifications, Experimental features, Send diagnostics, Updates, What's new, About and Privacy, content scrolling up softly blurs and fades into the lower part of the top bar instead of being cut off at a hard edge. The top 70% of the bar stays solid. Blur needs Android 12 or newer; Performance mode and older phones get the fade without the blur.
- **Which end for the sideways pill.** With the bar on the side in landscape, choose **Top of phone** (by the camera, as before) or **Bottom of phone** (away from the camera) in Appearance › Navigation bar.
- **What's new** opens on the newest version, with **Show all versions and their features** at the bottom for the rest.

### Changed

- **Round back buttons** on Appearance, Performance, Notifications, Experimental features, Send diagnostics, Updates, What's new, About and Privacy, with a little more space between the button and the title.
- **Bold tab names** in the bottom and side pills.
- **Side pill with labels:** the selected tab's name now sits inside its bubble, together with the icon.

### Fixed

- **A square block behind the sideways pill** in landscape. The strip beside the pill now matches the screen.

## 0.2.7

Frame rates for each performance preset, a new Balanced preset for new users, a quicker welcome
tour and smoother battery saving. Everything below is new since 0.2.6.

### Short release notes (fits a 500-character store limit)

```
• Performance presets now set the frame rate: Quality up to 120/90 fps, Balanced 60 fps, Performance 30 fps
• "Default" is now called Balanced, and new installs start on it
• Welcome tour: the progress line comes in with the text at 2 s, Next at 3 s
• The tour's animations now rest after 10 s without a touch
```

### Added

- **Frame rate per preset.** Quality uses the screen's full rate (120 or 90 fps on fast screens), Balanced 60 fps and Performance 30 fps (on Android 15 and newer; 60 fps on older Android). While a preset limits the rate, touching the screen no longer speeds it up. A new "Frame rate" row on the Performance screen shows what the chosen preset does, and the screen notes that the phone's power saving mode and Motion smoothness setting can lower it further.

### Changed

- **"Default" is now "Balanced"**, and it's the starting preset on a fresh install. Anyone updating keeps the preset they had (Quality if they never chose one).
- **Welcome tour opening (first launch only):** the progress line now comes in with the text after 2 seconds, and Next follows after 3 (was 3 and 4).

### Fixed

- **The welcome tour kept animating while idle on first launch.** Its turning shape and wavy progress line now rest 10 seconds after the last touch, like the rest of the app, and carry on at the next one.

## 0.2.6

A friendlier welcome tour, with the same motion as Woodimension Web. Everything below is new
since 0.2.5.

### Short release notes (fits a 500-character store limit)

```
• Welcome tour builds up one piece at a time on first launch: logo, title, text, then the progress line and Next
• Skip is there from the start, and a tap shows everything at once
• Back fades in from the bottom-left corner in the tour
```

### Changed

- **Welcome tour opening (first launch only).** The first page builds up one piece at a time: the logo and its shape spin and grow in, the title follows after 1 second, the text after 2 seconds, the progress line drops in from the top after 3 seconds and Next rises in after 4 seconds. Skip is there from the start, and any tap, swipe or key shows everything at once. Replaying the introduction from Profile, or using Reduce motion, shows the whole page straight away.
- **Back button in the tour** fades in from the bottom-left corner with a small bounce when you move past the first page, and slips back out on page one.

All pages, text, shapes and controls of the tour are unchanged.

## 0.2.5

Connects Creative Studio to real wooden pieces: manufacturing requests, order tracking,
Woodimension Passports and a fuller collection. Everything below is new since 0.2.1.

### Short release notes (fits a 500-character store limit)

```
• Review a design and request manufacturing (opens with Woodimension's online service)
• My orders: drafts, requests and tracking with a production timeline
• Woodimension Passport for every registered piece, shareable without your code
• Collection grid, list and a display shelf you arrange
• 6 new badges, Labs polls, notification choices, experimental features
• Undo/redo in Studio, 3 animation modes
```

### Added

- **Review & request.** From Creative Studio, review a saved design (preview, product, wood, dimensions and estimated price from the catalogue, every customisation, design reference) and add optional instructions. Sending it makes a *manufacturing request*: it becomes an order only once Woodimension approves the design, how it's made and the final price. No payment is taken. **Release builds can't send requests yet** (Woodimension's ordering service doesn't exist); the demo build uses a labelled sample service on the phone.
- **My orders** (Profile, or the receipt button in Studio): Drafts, Awaiting approval, Active, Ready for collection, Completed, and Cancelled or declined. Cards show the preview, reference, wood, status, date sent, collection date and confirmed price when set.
- **Order tracking:** a segmented progress bar across the nine production stages, the current stage, a timeline with dates and Woodimension's messages, changes requested, delays, declines and cancellations, and when it was last updated. Only Woodimension moves an order on; new stages animate in the first time you see them. A saved copy is shown offline, marked as possibly out of date.
- **Woodimension Passport** on every registered piece: serial number, material, dimensions, manufacturing date, edition, personalisation, verification status and its badge, on wood grain with a soft sheen. **Share passport image** never includes the private registration code.
- **My collection views:** grid, list, and a **virtual display shelf** in birch or spruce. Tap a piece, then a spot, to arrange it; the arrangement is saved on the phone.
- **Official collections** (Everyday Essentials, Desk Set, Home & Gifts) with progress.
- **Six new badges:** From Concept to Reality, Material Explorer, Personal Touch, Collection Complete, Early Explorer (only Woodimension can award it) and Wood Care Expert. Every badge has a detail page. Existing badges are kept.
- **Woodimension Labs:** projects grouped as material experiments, prototypes, exploring and planned, each with development progress; **community polls** (anonymous, one vote each; live voting needs Woodimension's service, so release builds show none and the demo build has sample polls with no results); optional **feature previews**.
- **Settings › Notifications:** choose each kind. Only on-phone events can notify for now; order notifications hide details on the lock screen. The permission prompt appears once, only when you switch one on.
- **Settings › Experimental features:** off by default, clearly unfinished (shelf lighting, feature previews), with a reset that leaves products, designs and orders alone.
- **Three animation modes** (Quality, Default, Performance). Default keeps every effect with calmer, quicker buttons and cards.
- **Undo, redo and reset in Creative Studio.** A whole drag or a run of typing is one undo step; up to 50 steps are kept; Reset asks before discarding unsaved changes.

### Changed

- **Private codes stay private:** collection cards and the registration success screen show the public serial number; the product page hides the registration code until you tap Show.
- **Home:** the floating button opens Creative Studio; the stats tiles wrap on small phones; a dismissible note explains what works offline (worded for release or demo).
- **Catalogue cards** label placeholder pictures as sample artwork.
- **Privacy page** describes requests, orders, passports, voting and notifications as they actually work.

### Fixed

- Starting a new design or opening another one now reliably checks for unsaved work first.
- Update links only open if they really lead to github.com; unencrypted (HTTP) connections are refused.

### Behind the scenes

- **Database version 3**: public serial numbers on registered products, plus a local cache of orders and their production events. Migration keeps all existing data.
- **Online-ready architecture** (`data/remote`): service interfaces for ordering and voting, "not set up" versions for release, sample versions only in debug/demo builds, a portable JSON format, and access rules written as testable functions. See `docs/api/API_CONTRACT.md` and `docs/ADMIN_SETUP.md` (no server exists yet).
- **Release builds refuse to build unsigned**, whichever Gradle command is used.
- **Tests:** 71 unit tests.
- **Version:** `versionName` 0.2.5, `versionCode` 8.

## 0.2.1

The first bug-fix update for 0.2.x. Everything below is new since 0.2.0.

### Short release notes (fits a 500-character store limit)

```
• Fixed: the shape on Check for updates now rests in its true form, upright, instead of looking stretched
• The Updates screen uses the welcome tour's wavy progress line
```

### Changed

- **Updates screen line.** The squiggle between your version and the button is now the same wavy progress line as the welcome tour. It slides most of the way across while checking, then slides to the end in 0.65 seconds when the check finishes, staying wavy. It turns the error colour if the check fails, and is a plain line with Reduce motion or in Performance mode.

### Fixed

- **Check for updates shape.** Each morph eased slightly past its target, so shapes looked stretched, and the shape could stop at a slant. Morphs now land exactly on the next shape, and when checking ends the shape finishes its morph and turns back upright, resting in its original form.
- **Smoother turning while checking.** The steady spin and the quarter turn per shape were driving the same value, so each quarter turn cancelled the spin. They're now separate and add together.

### Behind the scenes

- **Version:** `versionName` 0.2.1, `versionCode` 7.

## 0.2.0

Everything below is new since 0.1.5. Prepared for school beta testing.

### Short release notes (fits a 500-character store limit)

Copy this block into the APK / store "What's new" field:

```
• New welcome tour on first launch (replay it in Profile)
• Creative Studio: rename, duplicate, design summary, references and image export
• Home puts Studio and the catalogue first; news cards are compact and dismissible
• Catalogue shows materials, starting price, availability and Studio support
• Clearer registration errors
• Diagnostics: choose what to include; nothing is sent automatically
```

### Added

- **Welcome tour.** Five short pages introduce Woodimension, the catalogue, Creative Studio, registering pieces and badges, and personalising the app. It appears once, on the first launch of a fresh install (not when updating), can be skipped at any time, and can be replayed from **Profile › Settings › Replay introduction**.
- **Creative Studio: manage designs.** Rename, duplicate and delete (with confirmation) from **My designs** in Studio or **Saved designs** in Profile.
- **Design references.** Every saved design gets a local reference such as `WDD-7F3K-92QD`. Existing designs are given one when you update. It's for your own records, not an order number.
- **Design summary** in Studio: product, wood, shape, dimensions (confirmed by Woodimension when ordering), text, font, size, depth, pattern, text position, reference and whether it's saved.
- **Export preview image.** Shares a PNG of the live preview with a caption that says it's a preview, not an order.
- **Dismissible news on Home.** Announcements (including spruce) are compact cards: tap to expand, × to dismiss, with Undo. Dismissals are remembered, and everything stays readable in **Discover › Woodimension Labs › Workshop news**, where you can put an item back on Home.
- **Catalogue details.** Cards show a short description, starting price, availability and whether you can design the product in Studio. Product pages list starting price, price range, materials, dimensions, availability and customisation. A filter shows only products you can design in Studio.
- **Expressive loading shape on Check for updates.** The button's refresh icon is now a Material 3 Expressive loading indicator: while checking, a shape morphs into another inside a round, theme-coloured highlight, playing all 35 expressive shapes in a random order and reshuffling after each round. It rests on a single shape when idle and with Reduce motion.
- **Diagnostics choices.** Choose what goes in a report (app version, Android version, device, settings, usage totals, error log, crash details), add a description, and review it before sharing. A small sanitised error log and the last crash are kept on the device for this, and can be cleared.

### Changed

- **Home** now leads with Creative Studio and the catalogue, with a more compact header and clearer spacing.
- **Registration errors** say exactly what's wrong (doesn't start with WD, too short, unknown product letters) as you type. After five codes in a row aren't found, there's a 30-second pause.
- **Clearer wording about registration:** verified product registration is still under development; demo codes are checked on the device only and are never called secure verification.
- **Saving vs ordering:** Studio, the summary and exports all state that saving keeps the design on your phone and nothing is sent to Woodimension.
- **Navigation bars:** each floating-pill tab is now a full 48 dp touch target, and the classic bar's selected tab name is bold as well as coloured.
- **"Finish & export"** is now **"Finish & share spec"**, to tell it apart from image export.
- **Privacy page** describes the error log, the diagnostics choices, and that reports aren't sent while no diagnostics address is configured.

### Fixed

- **Typing a registration code quickly dropped characters** (e.g. "WDBK1234" became "WD-BK-134"), because the field rewrote its text on every keystroke. The dashes are now display-only, so fast typing, hardware keyboards and pasting all work.
- A quick double tap on a back arrow could go back two screens.
- The navigation code used a restricted Android API (reported by lint as an error); it now uses public API only.
- The access-token part of `Authorization: Bearer …` text is now removed from logs (found by the new sanitiser tests).
- Long design names no longer push the buttons off saved-design rows.

### Behind the scenes

- **Database version 2** (adds design references), with a migration that keeps every existing design.
- **Catalogue loading** goes through a loading / error / empty state, ready for an online catalogue.
- **Product images** use one reusable component that takes a bundled photo, a future online photo, or labelled placeholder artwork.
- **Design submission interface** prepared for future manufacturing requests; it reports "not available" and never sends anything.
- **Diagnostics address** is one setting: `DiagnosticsConfig.EMAIL_ADDRESS`. Sending stays off until it's filled in.
- **Tests:** 40 unit tests (including the shape playlist) (sanitiser, diagnostics options, design references, catalogue facts, registration format, introduction rules, updates).
- **Version:** `versionName` 0.2.0, `versionCode` 6.

## 0.1.5

Everything below is new since 0.1.4.

### Short release notes (fits a 500-character store limit)

Copy this block into the APK / store "What's new" field:

```
• New Updates section in Profile: check for new versions and see what's new
• Fixed: going to Home could show the previous tab or a blank screen
• Fixed: tabs no longer reopen a product page you'd left
• Colour theme names fit, and right-to-left languages slide the right way
```

### Added

- **Updates section** in Profile, with **Check for updates** and **What's new** (moved here from About).
- **Updater screen.** Shows the version you have and the latest one on GitHub, with a squiggly line between them that wiggles while checking. If there's a newer version: **Download** it (opens your browser; Android asks before installing) or read **What's new** in it. Checks when you open the screen, and again whenever you tap **Check for updates**.

### Changed

- **Internet, for updates only.** The app now has internet permission, used only to ask GitHub for the latest version when you open Updates or tap Check for updates. Nothing about you is sent, it never checks in the background, and everything else still works offline. The Privacy page explains this.

### Fixed

- **Going from Profile (or any tab) to Home** could show the same tab again, or a blank screen (introduced in 0.1.4). Home now always appears; the screen you leave slides fully out of the way so Home is never covered.
- **Tapping a tab after "Design yours"** brought back the product page you'd left (with no navigation bar) instead of the tab. The tab now shows its own screen, where you left it.
- **"Woodimension" colour theme name** was cut off under its swatch.
- **Right-to-left languages:** tab changes now slide in the direction the tabs are laid out.

### Behind the scenes

- **No device transfers:** on Android 12 and newer, app data is now also excluded from device-to-device transfers, as the Privacy page promises (it was already excluded from cloud backups).
- **Smoother settings sliders and side bar:** the stepped sliders use the current Slider API, and two animated positions no longer rebuild the layout every frame.
- **Updated icon:** the announcement icon uses the newer, mirrored-for-RTL version.
- **Update check tests:** new unit tests cover version comparison, picking the right APK (release or demo) and friendly error messages.

## 0.1.4

Everything below is new since 0.1.3.

### Short release notes (fits a 500-character store limit)

Copy this block into the APK / store "What's new" field:

```
• New Performance setting: High quality or snappier Performance
• Smoother screen changes and a much smaller, faster app (1.9 MB)
• Going back to Home now slides in like every other tab
• Playful new icon shapes in Profile and settings
• Fixes: "unsaved" for no reason, collection filter chips, removing a product, and more
```

### Added

- **Performance setting.** Profile › Settings › Performance: **High quality** (default: every effect, smoother animations) or **Performance** (pages slide without cross-fading, quick plain title fades, quicker bars without overshoot, background animations and scroll fade-ins off). Switches straight away.

### Changed

- **Smoother screen changes.** Measured on a 120 Hz phone, the slowest frames when switching tabs dropped from about 32 ms to 14–17 ms in High quality, and to about 15 ms in Performance, so screen changes now hold 60 fps. How:
  - Wood-grain artwork (cards, Home header, Discover, the Studio preview) is drawn once into a cached image instead of redrawing every grain line on every frame.
  - Creative Studio opens in two lighter steps: the preview first, the controls a frame later.
  - Badge shapes are built once and reused instead of on every visit to Home and Profile.
  - The app ships a recorded startup profile, so Android compiles the code behind each screen ahead of time.
- **Faster, much smaller app.** Release and demo builds are now optimised with R8: the APK shrinks from 13.9 MB to 1.9 MB.
- **Playful icon shapes.** The pastel icons in Profile, Appearance, Navigation bar settings and What's new now sit on Material 3 Expressive shapes (cookies, clovers, flower, sunny, gem, puffy and more) instead of plain rounded squares. Each setting always keeps the same shape.
- **Profile initial.** The circle with your initial is now a slanted pill.
- **Release wording.** Release builds say "Reset app data" (it clears your real products and designs) and no longer call themselves a prototype with demonstration features; About and Privacy match. The demo build keeps its demo wording.
- **Resting animations.** The turning logo and shapes pause after 10 seconds without a touch and carry on where they stopped, so the app can go fully idle and save battery.

### Fixed

- **Going back to Home.** Tapping Home in the navigation bar now slides Home in like every other tab. Before, Home was drawn underneath the screen you were leaving, which covered it and then made it jump into view. With the system Back gesture, the screen you leave now slides fully out of the way instead.
- **"Unsaved" for no reason.** Tapping an option that's already selected in Creative Studio no longer marks the design unsaved or saves a pointless draft.
- **Collection filter chips** now scroll right to the screen edges instead of being cut off 16dp in.
- **Removing a product** while going back can no longer close two screens, and the removal always completes once confirmed.
- **Smoother text dragging in Studio.** The title bar no longer redraws on every frame while you move the text, and neither does the wood grain under your text.

### Behind the scenes

- **Recorded baseline profile.** A new `baselineprofile` module drives the demo app through real journeys (tabs, scrolling, settings) on a connected phone and records which code to compile ahead of time: `./gradlew :app:generateBaselineProfile`. It only ever runs against the demo app.
- **R8 rules** in `app/proguard-rules.pro`; the mapping file for crash reports is written to `app/build/outputs/mapping/`.

## 0.1.3

Everything below is new since 0.1.2.

### Short release notes (fits a 500-character store limit)

Copy this block into the APK / store "What's new" field:

```
• Colour themes: Woodimension, your wallpaper, six ready-made themes, or your own colours
• Choose your bar: Classic (now the default) or the floating Pill, with or without tab names
• New title bar and smoother, direction-aware screen transitions
• Content fades in faster as you scroll
• Fixes: switching bar style no longer resets the page you're on; Studio fits small phones sideways
```

### Added

- **Colour themes.** Appearance › Colour theme: Woodimension (default), Wallpaper (Material You), six ready-made themes (Forest, Ocean, Lavender, Rose, Honey, Slate), or Custom with your own main and accent colours. Text stays readable whatever you pick, in light and dark.
- **Bar style: Classic or Pill.** Appearance › Navigation bar › Bar style. Classic is the full-width bar with names under the icons; the bubble behind the selected icon slides to the tab you tap with a springy stretch. Switches straight away.
- **Title bar.** The five tabs share a title bar that stays still while the page slides underneath. Titles and each tab's own buttons crossfade, and Home greets you before changing to the app name. Long titles shrink or shorten instead of running under the buttons.
- **Show tab labels.** Turn off for icons only: the names fade away and the bar smoothly gets shorter (Classic) or the capsule holds just the icon (Pill). Screen readers still hear every tab's name.

### Changed

- **Classic bar is the default again.** The floating pill is still there as an optional style.
- **Pill navigation bar.** The selected tab gets a capsule with its name. When you switch, the old capsule squashes away where it is, the new one grows out of the icon with a little bounce to reveal the name, and the bar springs to its new width.
- **Screen transitions.** Switching tabs slides the new page in from the side of the tab you tapped while the old one drifts away and fades, settling with a slight bounce. A quick second tap redirects smoothly. Reduce motion, or the system's Remove animations setting, uses a plain crossfade.
- **Faster scroll fade-ins.** On Home and in Creative Studio, content fades in over half a second as it scrolls into view, with no pause before it starts.
- **Highlight strength and accent-tinted cards** now work with every colour theme except Woodimension's own, as well as with pure black.
- **Floating headers.** The Home and Profile header cards now sit below the title bar.

### Fixed

- **Switching bar style or turning the phone** no longer rebuilds the screens, so the page you're on, its scroll position and anything you've typed are kept.
- **Creative Studio on smaller phones held sideways.** The preview and controls now sit side by side, so the controls are never squeezed out of view.

### Behind the scenes

- **Signed releases.** Release builds are signed with the Woodimension key (read from a private `keystore.properties` or environment variables, never committed).
- **Named APKs.** Builds also produce `Woodimension-0.1.3.apk` and `Woodimension-0.1.3-demo.apk` in `app/build/outputs/woodimension/`.
- **More checks.** A new automatic test makes sure every generated colour theme keeps text readable.
- **One place for motion values.** Animation timings and springs live in `Motion.kt` for easy tuning.

## 0.1.2

Everything below is new since 0.1.1 (the original prototype).

### Short release notes (fits a 500-character store limit)

Copy this block into the APK / store "What's new" field:

```
• New floating navigation pill, with an icons-only option and a landscape side bar that sits next to the camera
• New Appearance screen: pure black (OLED), highlight strength, button borders
• Creative Studio autosaves your work and asks before anything is lost
• Smoother, faster screen changes, especially into Studio
• Lots of fixes: haptics, launch theme flash, code entry, favourites and more
```

### Added

- **Floating navigation pill.** A rounded bar that floats above the screen with your content visible around it. The bubble behind the selected tab flows to the next one like a liquid and settles with a little bounce.
- **Navigation bar settings.** Appearance › Navigation bar: turn the floating pill on or off, show or hide labels, and choose where the bar sits in landscape.
- **Icons-only bar.** Hide the names under the icons for a slimmer bar with a bolder selection bubble.
- **Side bar in landscape.** Stand the bar upright next to the camera: on the left when you turn your phone left, on the right when you turn it right.
- **Appearance screen.** Theme, colours, layout, buttons, motion and text size together in Profile › Settings › Appearance.
- **Pure black (OLED).** True black backgrounds in dark theme to save battery on OLED screens.
- **Highlight strength.** With Material You or pure black, cards and the bar take on your accent colour. Choose from five strengths.
- **Button borders.** Outline cards, settings and the navigation bar, with five thicknesses on a dotted slider.
- **Studio autosave.** Unsaved designs are kept automatically and restored when you come back, even after closing the app.
- **Save, Discard or Keep editing.** Opening a different design or product while you have unsaved work now asks what to do with it.
- **Confirm before deleting.** Deleting a design, or discarding unsaved changes, asks first.
- **Send diagnostics.** Email the developer a report about your phone and app settings. You see everything first, nothing personal is included, and you send it from your own email app.
- **What's new.** A page listing these changes, in Profile › About.
- **A livelier empty shelf.** An empty collection shows a turning shape that twists through circles, cookies and clovers, a new one every couple of seconds.
- **Content fades in as you scroll.** On Home and in Creative Studio, only what's on screen is built at first; the rest fades in as you reach it.

### Changed

- **New logo animation.** The logo is now an 8-leaf clover with a "W", turning once every 26 seconds.
- **Livelier icon shapes.** The shapes behind icons now turn and twist through circles, cookies and clovers, in a new random order each time you see them.
- **Screen transitions.** Screens slide with a light fade and settle with a gentle bounce. Tabs slide toward the one you tap.
- **Settings redesigned.** Clear tiles with colourful icons, bigger titles and each setting's current value shown underneath.
- **Settings moved.** Theme, motion and accessibility settings moved from the Profile page to the Appearance screen.
- **Floating headers.** The Home and Profile headers are now rounded cards that float below the status bar.
- **Accent-tinted cards.** With Material You or pure black on, cards and the navigation bar pick up your accent colour.
- **Bars on phones and tablets.** Phones keep the bottom bar in landscape. The side rail is now only used on tablets and unfolded foldables.
- **Explore spruce button.** Now forest green with cream text, so it's easy to read in every theme.
- **Registration example.** The example code shown on the Register screen now only shows the format.

### Fixed

- **Settings highlight.** Tapping a setting now highlights the whole tile, not a square in the middle.
- **Haptic feedback setting.** Turning haptics off now stops every vibration straight away, including badge pop-ups and "Design saved".
- **Theme flash on launch.** The app opens in your chosen theme and text size, without flashing the defaults first.
- **Removing a product.** No more brief "no longer in your collection" message while the screen closes.
- **Entering codes.** Fixing a character in the middle of a code no longer jumps the cursor to the end.
- **"Unsaved" label.** A design started from a product no longer says "unsaved" before you've changed anything.
- **Deleted designs.** A design deleted from Profile can no longer come back when you save in Studio.
- **Saving.** Changes made while a save is in progress are kept, and designs always get a name.
- **Curator badge.** Progress now goes down correctly when you remove products.
- **Home greeting.** "Good morning" changes to afternoon and evening while the app is open.
- **Keyboard in Studio.** Text fields stay above the keyboard while you type.
- **Favourite heart.** Quick taps on the heart always end up where you expect.
- **Cut-off labels.** Long tab names like "Collection" always fit in the bar.
- **Lag when switching screens.** Switching screens is smoother, and Creative Studio no longer pauses as it opens.
- **Dragging text in Studio.** Moving your text around the preview is much smoother.

### Removed

- **Morphing logo.** Replaced by the turning clover.
- **Circle-to-cookie wobble.** The old back-and-forth morph behind icons, replaced by the new turning shapes.
- **Settings on the Profile page.** Moved to the Appearance screen rather than removed.
- **Arrows on settings rows.** For a cleaner look, in line with the new tiles.
- **Squeezed side rail on phones.** Phones in landscape no longer switch to the tablet rail with the logo.
- **Demo codes in public builds.** Demonstration registration codes are no longer included in release versions. Registration opens when secure online verification launches.

### Behind the scenes

- **Safer updates.** Your collection, designs and badges are set up to carry over safely through future app updates (database schema export and migrations).
- **Faster start-up of screens.** The app's code is prepared ahead of time (baseline profile), fonts load in the background and artwork is reused instead of redrawn.
- **Testing build.** A separate `demo` build for testing, with sample registration codes, that installs alongside the app.
- **More checks.** New automatic tests make sure diagnostics reports never include personal details.
