# Woodimension Web v0.1.0

The independent web counterpart of the Woodimension Android app. It is a Vite + React + TypeScript PWA designed for iPhone, Huawei, Android, tablet and desktop browsers. It is a functional local-first beta, not a generic landing page and not a replacement for the Android project.

## Run locally

```bash
npm install
npm run dev
```

For a production build and local PWA preview:

```bash
npm run build
npm run preview
```

The app uses hash navigation, so refreshes and direct links work on static hosting. Build output is in `dist/`.

## GitHub Pages

The workflow at `.github/workflows/deploy-pages.yml` is prepared but manual-only (`workflow_dispatch`) and has not been run or published. In GitHub, enable Pages with **GitHub Actions** as the source, then run the workflow after reviewing the repository settings. The Vite base path, manifest, service worker scope and relative asset URLs are configured for project pages.

## Included in v0.1.0

- Responsive Material 3 Expressive-inspired shell with desktop sidebar, tablet-friendly layout and mobile floating navigation.
- Home, catalogue, Creative Studio, collection, orders demo, Labs and settings screens.
- Confirmed Android catalogue information only; prices are shown as indicative ranges from the Android source.
- SVG previews with product, material, shape, engraving text, font, pattern, size and depth controls.
- Local design save, generated reference numbers, JSON export and unverified local passport records.
- IndexedDB persistence for designs and passport records; preferences remain local as well.
- Explicitly labelled demonstration order timeline and no fake backend submission or production advancement.
- PWA manifest, offline application shell and versioned Workbox cache updates.
- Optional install guidance and reduced-motion/theme controls.

## Deliberately unfinished

There is no backend, account system, live order feed, secure passport verification, manufacturing submission, real product photography, community voting or cross-device synchronisation yet. The SVG is an idea preview and must not be treated as a manufacturing specification. Undo/redo and a full design-request review form are next workshop iterations.

## Privacy and security

No advertising, analytics, tracking scripts or automatic diagnostics are included. The app does not contain private keys or registration codes. Diagnostic text should be prepared and shared by the user manually. Local browser storage can be cleared by the browser or operating system; export important designs. A future API must enforce customer-specific access and keep administration endpoints off this public app.

## Android parity and testing

The Android project remains independent and unchanged by this web build. The web catalogue and content were derived from its confirmed product model, navigation concepts, Creative Studio direction, passport/collection concepts, Labs and settings. `npm run test` and `npm run build` are the automated checks. Device/browser checks on physical iPhone, iPad, Huawei, Samsung Internet and Android hardware still require access to those devices and must be recorded before claiming compatibility.
