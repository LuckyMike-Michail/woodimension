# Woodimension connected ecosystem: architecture (Phase 1)

**Status: Phases 1 and most of 2 are built and tested locally (see section 13). Nothing is deployed, no Firebase
project exists, no billing is enabled, and no app version was changed.** Everything below runs on
the developer's PC through the Firebase Emulator Suite.

Three apps share one backend:

| App | What it is | State |
|---|---|---|
| **Woodimension** (`:app`) | The Android customer app | Unchanged for customers. Debug builds can sign in as an anonymous guest against the local emulators. Demo and release builds contain **no Firebase code at all**. |
| **Woodimension Web** (`woodimension-web/`) | The browser app | Untouched in Phase 1. Integration is Phase 2. |
| **Woodimension Studio** (`:studio`) | The owner's private admin app | New. Signs in staff, checks the staff claim, shows real order counts and backend health. Every other area says it isn't built yet. |

## 1. Architectural decisions

1. **Firebase** (Auth, Firestore, Cloud Functions, later FCM, App Check, Crashlytics, Remote
   Config, Storage). No backend existed in the repository, only a draft REST contract
   (`docs/api/API_CONTRACT.md`) and admin notes (`docs/ADMIN_SETUP.md`). Their ideas carry over
   (anonymous customers, server decides, hashed single-use codes, no staff actions in the
   customer interface) with Firebase's SDKs instead of hand-built REST.
2. **The server decides, the apps ask.** Orders are created only by the `submitOrder` Cloud
   Function (which issues the reference, validates, rate limits and makes a retry harmless), and
   their status, price and schedule are changed only by Cloud Functions (the Admin SDK), which
   re-validate every move. No client, not even staff, writes an order directly.
3. **Staff = a custom claim** (`admin: true`) on the Firebase Auth token, set only by
   `backend/scripts/set-admin.mjs`. No app, client or function can set it. Studio reads the claim
   only to decide what to *show*; the rules and functions check it again on every action.
4. **Admin sign-in is the owner's Google account** (free, protected by Google's 2-step
   verification). Email and password exist **only** for the local emulator
   (`SignInPolicy.passwordAllowed`); a live backend never offers them. There is no "create
   account" anywhere in Studio. Firebase's built-in multi-factor sign-in needs the Identity
   Platform upgrade (billing), so it isn't used.
5. **Firebase is created by hand, not by the google-services plugin.** `FirebaseApp` is built
   from a `CloudConfig` in code. A debug build can only reach the emulators (a `demo-` project id
   can never reach a real project), and a build without a configured project doesn't start
   Firebase at all.
6. **Demo and release cannot reach customer data by construction.** In `:app`, Firebase is a
   `debugImplementation` dependency and the cloud code lives in `src/debug`; demo and release
   compile `src/noCloud` instead (a stub). Verified: the release and demo APKs contain zero
   Firebase classes, are byte-for-byte the same size as before, and request the same 7
   permissions.
7. **One source of truth for order statuses**: `backend/spec/order-status.json`. The Cloud
   Functions read it; the Kotlin `OrderStatus` enum in `:shared` is checked against it by a unit
   test, so the app, Studio and the server cannot drift apart.
8. **`:shared`** (Android library, plain Kotlin): `OrderStatus` and `OrderRules`, `StaffAccess`,
   collection and function names, `FeatureFlag`, `CloudConfig`. No Android or Firebase types.
   The customer app's existing models are untouched.
9. **Studio is a separate app**: `com.woodimension.studio` (debug: `.debug`), its own icon, name
   and signing key.

## 2. Repository structure

```
app/            customer app (+ src/debug cloud code, src/noCloud stub)
shared/         :shared  order rules, staff check, names, cloud config (JVM-tested)
studio/         :studio  Woodimension Studio
backend/
  firebase.json            emulator ports and config (demo-woodimension project)
  firestore.rules          deny-by-default security rules
  storage.rules            Storage rules
  firestore.indexes.json   indexes
  spec/order-status.json   statuses and allowed transitions (shared contract)
  functions/               Cloud Functions (TypeScript): adminSetOrderStatus, customerCancelOrder
  scripts/set-admin.mjs    the only way a staff claim is set
  scripts/seed-emulator.mjs  local test staff, a non-staff user and sample orders
  tests/                   rules, storage and end-to-end function tests
woodimension-web/  browser app (Phase 2)
docs/           this file, API_CONTRACT.md (draft REST idea), ADMIN_SETUP.md
```

## 3. Running everything locally

Needs Node 20+ (24 is installed), Java 21+ (for the Firestore emulator) and the Android SDK.

```bash
cd backend
npm install
npm --prefix functions install
npm run emulators        # Auth 9099, Firestore 8080, Functions 5001, Storage 9199, UI http://127.0.0.1:4000
npm run seed             # in another terminal: staff owner@woodimension.test, non-staff customer@woodimension.test (both: local-emulator-only), 7 sample orders
```

- **Studio**: `./gradlew :studio:installDebug`, then sign in as the test staff account. The Android
  emulator reaches the PC as `10.0.2.2`. For a real phone run
  `adb reverse tcp:9099 tcp:9099` (and 8080, 5001, 9199) and build with
  `-Pwoodimension.emulatorHost=127.0.0.1`.
- **Customer app (debug)**: `CloudBootstrap.identity(context).ensureGuest()` signs in anonymously.
  Nothing in the app's screens uses it yet; it's the foundation for Phase 2 ordering.

### Tests

| Where | Command | What it covers |
|---|---|---|
| Functions logic | `cd backend && npm run test:functions` | order status machine and transition requirements (10) |
| Rules, storage, functions end to end | `cd backend && npm test` | 41 tests in the Firestore, Storage, Auth and Functions emulators (incl. `submitOrder`: idempotent retry, validation, rate limit) |
| Kotlin shared | `./gradlew :shared:testDebugUnitTest` | status parity with the backend spec, staff check, config safety, product rules (15) |
| Studio | `./gradlew :studio:testDebugUnitTest` | sign-in policy, order and product mapping, euro parsing (9) |
| Customer app | `./gradlew :app:testDebugUnitTest` | all existing tests, incl. `theCustomerApiHasNoStaffActions`, plus the cloud order mapper (106) |
| Customer app on a device | start the emulators and `npm run seed`, then `./gradlew :app:connectedDebugAndroidTest` | guest sign-in and access (3), and the whole loop: request sent, approved by staff through the real function, read back with price, date and message (3), plus the existing PDF and migration tests |

## 3a. Test results (30 Nov 2026)

All passing: backend 51 (10 + 41), shared 15, Studio 9, customer app 106 unit tests and 10 device tests
(6 of them against the local backend). Studio was also run end to end on the Android emulator: staff sign-in,
claim check, real counts from Firestore (matching the seed), backend health check, and a
non-staff account refused and signed out.

## 4. Firestore data model

Document ids and fields are validated by `firestore.rules`. "Server" means Cloud Functions only.

| Collection | Who reads | Who writes | Notes |
|---|---|---|---|
| `products`, `productCategories` | Anyone (products only when `status == published`) | Staff; a product's shape is validated by the rules (prices, woods, category, edition size, allowed fields); products are archived, never deleted | Public catalogue, separate from customer data |
| `announcements` | Anyone, once `published` and `publishAt` has passed; staff all | Staff | Drafts and scheduled posts are staff-only |
| `users/{uid}` | Owner, staff | Owner: `locale`, `notificationCategories` only | No roles, no personal data |
| `orders/{reference}` | Owner, staff | Server only (`submitOrder`, `adminSetOrderStatus`, `customerCancelOrder`) | Id **is** the server-issued reference (`WDO-XXXX-XXXX`); `clientRequestId` makes a retried send return the same order |
| `orderEvents` | Owner (only `visibility == customer`), staff | Server | The customer-visible timeline |
| `orderNotes` | Staff only | Server | Private manufacturing notes |
| `collections` | Owner, staff | Server | Registered products; written by the redeem function (Phase 3) |
| `redemptionCodes` | Staff | Server | Hashed codes; atomic redemption (Phase 3). Each has a public `serial` (section 19); a gifted code is retired (`redeemedBy: "gifted"`, `giftedTo`) |
| `gifts/{giftCode}` | Staff | Server (`offerGift`, `giftStatus`, `cancelGift`, `receiveGift`) | One-time gift codes `WDG-XXXX-XXXX`: `codeHash`, `fromUid`, `status`, `expiresAt`, then `toUid`. No app reads them (section 19) |
| `serialCounters/{year}-{XX}` | Nobody | Server | `last`: the last serial number given for that year and product type. Never reset or deleted |
| `achievements`, `featureFlags`, `appReleases`, `polls` | Anyone | Staff | |
| `pollVotes/{pollId}_{uid}` | The voter | The voter, once | One vote per customer per poll: the id makes a second vote a refused re-create; not editable or deletable |
| `diagnostics` | Staff | Create: signed-in user with `consent`; staff update `status` and `adminNote` only | Allowlist of fields; **no** IMEI, serial, location, contacts, clipboard, tokens or advertising id |
| `feedback`, `supportTickets` (+ `messages`) | Owner, staff | Owner creates; staff reply and triage | Customers only ever see their own conversations |
| `adminAuditLogs` | Staff | Server | Immutable |
| everything else | nobody | nobody | Deny by default |

**Retention (proposed, not yet implemented as jobs):** diagnostics 90 days; resolved support tickets
12 months after closing; completed orders kept for the business's legal retention period, then
anonymised; audit logs 7 years. Deleting a customer's data must remove their `users`, `orders`
(anonymised if retention requires), `collections`, `supportTickets`, `feedback`, `pollVotes`,
`diagnostics` and Storage `designs/{uid}/` files.

## 5. Order statuses

From `backend/spec/order-status.json`. The first nine ids match the customer app's existing
`OrderStage` ids, so existing orders and backups stay valid.

`submitted → under_review → (awaiting_customer ↔ under_review) → approved → material_preparation →
engraving → finishing → quality_inspection → ready_for_collection → collected`, or
`ready_for_collection → shipped → completed`. `declined` and `cancelled` end an order.
Documented steps back exist between manufacturing steps. Required details: a whole-cent EUR price
to approve; a customer message to decline, cancel or ask the customer; a tracking reference to
ship. Customers can cancel their own request only before approval.

*Mapping to the brief's ten statuses:* "In manufacturing" is `engraving` + `finishing`; "Ready for
collection or shipping" is `ready_for_collection`; "Completed" is `collected` or `completed`.
Extending the customer app's `OrderStage` with `awaiting_customer`, `shipped` and `completed` is
part of Phase 2 (stored as id strings, so no database migration is needed).

## 6. Cloud Functions (region `europe-west1`)

- `adminSetOrderStatus` (staff only): validates the claim, the order's real current status, the
  transition and its required details; then writes the order, a customer-visible event, an
  optional private note and an audit log entry in **one transaction**.
- `customerCancelOrder` (the owner only): works only while `customerCanCancel`; a wrong reference
  and someone else's reference both answer "not found" so existence can't be probed.

App Check is in monitor mode (`enforceAppCheck: false`): a sideloaded APK can't pass Play
Integrity. See limitations.

## 7. Administrator provisioning

Public administrator registration doesn't exist. To make an account staff:

- **Emulator:** `FIREBASE_AUTH_EMULATOR_HOST=127.0.0.1:9099 node scripts/set-admin.mjs owner@example.com` (`npm run seed` does this for the test owner).
- **Real project (after approval):** create a service account key in the Firebase Console, store it
  **outside** this repository, point `GOOGLE_APPLICATION_CREDENTIALS` at it, and run
  `node scripts/set-admin.mjs <email> --project <id> --production`. The script refuses anonymous
  accounts and refuses to touch a real project without those flags. Delete the key when done. It
  must never be committed, pasted into chat, or placed in either app.
- The person signs out and in again to receive the claim.

## 8. Firebase Console setup (do this only when you're ready; nothing here has been done)

1. Create a Firebase project (suggested id: `woodimension`). Choose the Google Cloud location
   `eur3` (Europe) for Firestore and `europe-west1` for Functions, to keep data in the EU.
2. **Don't enable billing yet.** Cloud Functions deployment and (for new projects) Cloud Storage need
   the Blaze (pay as you go) plan. When you do, immediately set a budget with alerts (see costs).
3. Register three Android apps: `com.woodimension.app`, `com.woodimension.studio`, and (for
   testing only) their `.debug` ids. Add the SHA-256 fingerprints of the signing keys
   (customer release `…58075c2fd633`; Studio `DF:BE:E1:55:…:8F:B1`).
4. Authentication → enable **Anonymous** and **Google**. Leave **Phone** off. In Google sign-in
   settings note the **Web client ID**.
5. Firestore → create the database in Native mode, then deploy rules and indexes (see §9).
6. App Check → register the apps in monitor mode first (Play Integrity for Play-distributed builds;
   see limitations for sideloaded ones). Don't enforce until you've read the monitoring data.
7. Fill in the public identifiers in `studio/build.gradle.kts` (`FIREBASE_PROJECT_ID`,
   `FIREBASE_APP_ID`, `FIREBASE_API_KEY`, `GOOGLE_WEB_CLIENT_ID`). These identify the project; they
   authorise nothing (the rules do).
8. Provision the owner's staff claim (§7).

## 9. Deployment procedures (not run, for later)

```bash
cd backend
npm --prefix functions run build
npx firebase deploy --only firestore:rules,firestore:indexes,storage --project <id>   # rules first
npx firebase deploy --only functions --project <id>                                   # needs Blaze
```

Never use `--force`, and run `npm run test:all` first.

## 10. Potential service costs (verify current pricing before enabling anything)

- Free (Spark): Authentication (anonymous and Google), Firestore within daily free quotas,
  Cloud Messaging, Remote Config, Crashlytics, App Check.
- Needs **Blaze** (pay as you go, with a free allowance): Cloud Functions deployment, Cloud Storage
  for new projects, and anything beyond the Firestore free quota.
- Can cost extra: **SMS phone sign-in** (per message), **Identity Platform** upgrade
  (multi-factor, blocking functions), **reCAPTCHA Enterprise** (web App Check) beyond its free tier.
- A small school-scale shop should stay inside the free allowances, but set a budget alert of a
  few euro and review it monthly.

## 11. Privacy considerations (Ireland, customers under 16)

- **Data minimisation:** guests are anonymous; no name, address, school or phone number is
  collected. Orders hold the design, the customer's short note (300 characters, with a warning not
  to include personal details) and status. School collection needs no home address.
- **Diagnostics are off by default** and consent-based; the rules refuse fields that identify a
  person or device. Reports are kept apart from orders and phone numbers.
- **Phone verification stays off** behind `FeatureFlag.PhoneAuth` until billing, privacy notice and
  parental-consent arrangements are reviewed.
- Before launch: a Data Protection Impact Assessment (children's data), an updated privacy
  notice, Firebase's data processing terms, EU data location, and a documented deletion process
  (including a customer-initiated "delete my data" path).
- Crashlytics, analytics-style collection and any telemetry must default to **off** until consent.

## 12. Remaining limitations and open decisions

- **No real Firebase project exists**, so nothing is deployed and the Studio **Google sign-in
  code is written but untested** (it needs a real OAuth client). The emulator email sign-in is
  the only path tested.
- **App Check is not enforced.** Play Integrity cannot attest sideloaded APKs, the main
  distribution so far (GitHub releases). Options for later: enforce only for Play builds; or
  accept monitor mode plus server-side rate limiting.
- **Rate limiting** is currently validation and size limits in the rules; request throttling
  (per account and address) for support, feedback and orders still needs function-level
  enforcement (Phase 4).
- **Anonymous account recovery:** phone linking is the planned recovery path but is not
  implemented (SMS send flow needs an Activity and billing). A privacy-friendly alternative (a
  server-hashed recovery code) is an open design decision for Phase 2/3.
- **Order status extension** in the customer app (`awaiting_customer`, `shipped`, `completed`) and
  the screens that submit and track online orders: Phase 2.
- **Studio's areas** beyond Overview are placeholders that name their phase. Quick actions are
  not shown yet because none works yet. No analytics or service-usage numbers are shown: Firebase's
  usage data isn't available to the app, so Studio will link to the Firebase Console instead of
  inventing figures.
- Studio's launcher icon and theme are placeholders; the palette is a copy of the customer app's
  (move to `:shared` when the customer theme is split out).
- Studio's signing key is `C:\AndroidKeys\WoodimensionStudio.jks` with its passwords only in the
  git-ignored `studio/keystore.properties`. **Back both up**: if they are lost, Studio can never be
  updated in place.
- Data retention and deletion jobs are designed above but not implemented.

## 13. Phase 2 status (connected business services)

**Built and tested against the local backend:**

- **`submitOrder` function:** the only way an order is created. Issues the unguessable reference,
  validates the request (note length, design name and text, size), limits each customer to 5 a
  hour, and returns the existing order for a repeated `clientRequestId`. Direct client creates
  are refused by the rules.
- **Studio Order Manager:** live list with filters and counts, order detail (customer's request,
  quote and schedule, history with private notes marked), and every status change through
  `adminSetOrderStatus` with the inputs that move requires (price to approve, message to decline,
  tracking to ship), a private internal note, an estimated date, and an audit log entry.
  Run end to end on the emulator: approving an order wrote the order, a customer-visible event, the
  private note and the audit log, and the screen updated live.
- **Studio Product Manager:** create, edit, publish, unpublish and archive products, with price
  range, woods, dimensions, customisation options, manufacturing time, availability and limited
  editions, validated by both `ProductRules` and the Firestore rules. A signed-out visitor sees a
  product only once published. Photo upload (Firebase Storage, shrunk to 1600 px) is written, and
  Storage rules are tested, but picking and uploading a photo has not been run on a device.
- **Customer app (debug builds):** `FirebaseOrderService` implements the app's existing
  `OrderService`, so Review & request and My orders use the backend with no screen changes. It
  never reports a request as sent until the server has answered (offline shows as offline), and maps
  backend statuses to the app's stages (`awaiting_customer` as "changes requested", `shipped` as ready
  with the tracking reference, `declined`/`cancelled` keeping the stage reached).
- **Fixed on the way:** Studio crashed on launch with a saved session that had become invalid;
  it now signs out and says so.

**Not done yet in Phase 2:**

- **The customer app reading the catalogue from the backend** (the products Studio publishes). The
  app still uses its built-in sample catalogue. Needs a Firestore-backed `CatalogRepository`.
- **Woodimension Web integration** (adding the Firebase web library to the web app).
- **A customer "cancel my request" button** (the `customerCancelOrder` function exists and is
  tested; no screen uses it yet).
- **Push notifications** for status changes (Phase 3).
- **Release and demo builds still have no online ordering**: Firebase is debug-only until you decide
  to ship it (which also adds roughly 3 to 4 MB to the APK).
- **No real Firebase project:** creating one needs you to sign in (`npx firebase login` in `backend/`).

## 14. The real Firebase project (set up 30 Nov 2026)

A free-plan Firebase project exists and the database and security rules are live. No billing is
enabled, no customer data exists, and no app is pointed at it yet.

| | |
|---|---|
| Project | **Woodimension** (`woodimension`, number `832683860219`), owner account `mcpanaghiu@gmail.com` |
| Firestore | default database, region **eur3** (Europe, permanent), rules and indexes from `backend/` deployed |
| Android apps | `com.woodimension.app` (`1:832683860219:android:7b9e96268cc0adcbe6505e`), `com.woodimension.studio` (`1:832683860219:android:e19ac9ce97772950e6505e`), `com.woodimension.studio.debug` (`1:832683860219:android:abbfb7449580f497e6505e`). The demo app is deliberately **not** registered. |
| Fingerprints | SHA-1 and SHA-256 of the customer release key and Studio's release key; the standard debug key for Studio debug |
| CLI alias | `backend/.firebaserc`: `default` is still the local demo project; `prod` is `woodimension`. Real-project commands need `--project woodimension`, so nothing can hit it by accident. |

**Not done (needs you, or billing):**

- **Switch on sign-in** in the Console (Authentication → Sign-in method): **Anonymous** and **Google**. Leave **Phone** off.
- **Cloud Functions** (`submitOrder`, `adminSetOrderStatus`, `customerCancelOrder`) and **Cloud Storage** need the
  Blaze plan, so they are *not* deployed. Until they are, orders can't be created or moved in the real project (and
  photos can't be uploaded). The local emulator behaves as if they were.
- **App Check**, the staff claim for your account (`set-admin.mjs --production`, after Google sign-in is on), a
  **budget alert** when billing is turned on, and adding your **parent as an Owner** of the project.
- Studio and the customer app are **not yet configured** with this project's identifiers
  (`studio/build.gradle.kts` still has the `FIREBASE_*` placeholders), so every build still uses the emulator or says "not set up".

**Lesson from the live check:** a rule written as one `published || isAdmin()` was refused for signed-out
visitors in production (the staff check has no login to read), although it passed in the emulator. Products and
announcements are now two separate `allow read` rules. A news query must also filter `publishAt <= now`, or the
rule can't prove it is safe. Test rules against the live project, not only the emulator, before relying on them.

**Update (30 Nov 2026, later):** Anonymous and Google sign-in are enabled and verified (a throwaway anonymous
account was created and deleted). The owner's Google account (`mcpanaghiu@gmail.com`) has the staff claim, set once
with a service account key kept outside the repository and **deleted afterwards** (the project then had exactly one
user, the owner). Studio's release build carries the real project settings from the git-ignored
`studio/firebase.properties` and is installed on the owner's phone. **Still to do:** delete the key itself in the Google
Cloud Console (Service accounts, Keys), because removing the file does not revoke it.

## 15. Free-plan mode: the release app sends requests, the catalogue syncs (30 Nov 2026)

No Cloud Functions or Storage (both need the Blaze plan, which is not approved), so **the Firestore rules are the server**:

- **Customer request**: one transaction writes `orders/{WDO-XXXX-XXXX}`, stamps `users/{uid}.lastOrderAt`, and writes the first `orderEvents` entry. The rules check every field, that `ownerUid` is the caller, status is `submitted`, and that the previous stamp is over 60 s old (one request a minute per guest). Guests are anonymous Firebase users; no account, no personal data beyond the design the customer chose to send.
- **Staff change**: Studio runs one transaction: order update + customer-visible event + optional private note + audit log. `validOrderUpdate()` allows only listed fields, only legal moves (`backend/spec/order-status.json`), a whole-cent euro price when approving, a message when declining/cancelling/asking, a tracking reference when shipping. `updatedBy` must be the caller but may stay unchanged between two changes by the same person (fixed 30 Nov: it used to be required to change, which blocked a second change).
- Nobody can delete orders, events, notes or audit entries.
- **Catalogue**: Studio's published `products` replace the built-in samples in the customer app once at least one exists; the last good copy is saved on the phone (`catalog-cache.json`); nothing published or offline-with-no-copy shows the samples. Categories use the app's 12 ids; price is per product (from/to cents).
- **Demo builds** contain no Firebase code at all (verified: 0 references; APK byte-identical to the published 0.3.3 demo). The release build includes Firebase; the push and Play-services permissions the libraries ask for are removed from the manifest.
- **Tests**: backend 60 pass; shared 15; app unit 113 (+ catalogue 7); device 11 (full request → staff approve → customer sees it loop on the emulator).
- **Still needs Blaze or later phases**: product photos (Storage), Cloud Functions, push notifications, SMS sign-in, Woodimension Web integration, customer cancel button, news sync.

## 16. Customer cancel (30 Nov 2026)

A customer can cancel their own request until Woodimension approves it. Rules (`validCustomerCancel()`): only the owner; only `status` and `updatedAt` may change; only from `submitted`, `under_review` or `awaiting_customer`; only to `cancelled`. The matching timeline entry ("Cancelled by you.") is allowed only alongside it. Once approved, the customer can't cancel from the app (production may have started); Woodimension cancels from Studio. The app re-reads the order in the same transaction, so if Woodimension moved it on a moment earlier the customer is told and nothing changes. Tests: backend 75, device test for the round trip and for "refused after approval".

## 17. Woodimension Web is online (30 Nov 2026)

The web companion now uses the same backend as the Android app: it sends a request (one transaction, anonymous guest identity, same fields and rules), reads the guest's own orders and timeline, cancels a not-yet-approved request, and reads the published catalogue (with a saved copy). Registered as a web app in the `woodimension` project; the Firebase JS SDK is used in its lightweight form (Firestore Lite: no offline write queue, so nothing is ever queued and then shown as sent) and loaded on demand. The site's Content-Security-Policy allows exactly the three Google endpoints Firebase needs. Verified in a real browser against the emulators: send, staff approval shown with price/date/message, the one-request-a-minute message, cancel, and a published product replacing the samples. Not started: web push, product photos (Storage needs Blaze).

## 18. Phase 5: analytics, security, performance, accessibility (3 Dec 2026)

**Analytics without tracking.** `collectStats` (daily) and `adminRefreshStats` now also write `adminStats/trends`,
worked out by `functions/src/trends.ts` from the orders' own `createdAt`, `updatedAt`, `status` and `productId` only:
requests and finished orders per week (12) and month (12), average and median days to finish, outcomes, and the five
most-requested products. Nothing comes from the apps, nothing is per customer, nobody is named. Studio shows it under
More > Analytics (chart + table; chart colours checked for colour blindness). Crashlytics and Google Analytics stay off
for good under the no-customer-data rule.

**App Check.**
- Customer calls (`submitOrder`, `customerCancelOrder`, `redeemCode`, `sendSupportMessage`, `deleteSupportTicket`):
  never enforced. The customer app is sideloaded (no Play Integrity), and web App Check needs reCAPTCHA, which sends
  details about the visitor's browser to Google, so it would break the no-customer-data promise. These calls rely on
  sign-in, server-side validation and per-customer limits.
- Staff calls (`adminSetOrderStatus`, `adminCreateCodes`, `adminPublishPollResults`, `adminRefreshStats`,
  `adminListStaff`) use `staffCallable` (functions/src/security.ts): enforced when `ENFORCE_STAFF_APP_CHECK=true` is set
  in `backend/functions/.env.woodimension`. Off until the owner's phone is registered.
- Studio uses the App Check **debug provider** with the live project (it's sideloaded too). To register a phone: open
  Studio > More > Security, copy this phone's secret (or read `adb logcat | grep "App Check debug token"`), then Firebase
  console > App Check > Studio app > ⋮ > Manage debug tokens (or `npx firebase appcheck:debugtokens:create <secret>
  --project woodimension --app <studio app id>`). Then set the env flag and redeploy functions. To revoke a lost phone,
  delete its token in the console.

**Rules hardening.** A customer's request design must have exactly the fields the app and web send, each short
(`validDesign`); profile preferences are typed and small. New adversarial tests in `tests/rules.test.ts`.

**Staff list.** `adminListStaff` returns the accounts with the admin claim (never customers); Studio > Security shows
it with the latest audit-log entries.

**Performance.** Studio's Orders and Support lists load 50 at a time with "Show older", plus every waiting request /
open conversation in full, so paging never hides something that needs an answer. The web keeps Firebase lazy-loaded
(main bundle 375 KB, 116 KB compressed; React itself is most of it).

**Accessibility.** Studio: screen titles are headings, pill tabs are read once, the sign-in heading is readable in the
dark theme, the banner title never breaks inside a word with large text. Web: arrow keys / Home / End move between
radio options (polls, support topic, settings) without choosing. The customer app already honoured "Remove animations"
and had labelled buttons.

**Feature requests (3 Dec 2026).** The customer app (Profile > Request a feature, and in Help & support) and the web
(Settings > Request a feature, and in Help & support) open the support form on the "Feature request" kind
(`suggestion`). It's the same explicit-send path as support (only what the customer typed; deletable; 90-day cleanup),
so no new rules or functions. Studio lists them on their own **Feature requests** screen; the Support inbox shows
everything else.

**Studio fingerprint lock (3 Dec 2026).** Optional, Settings > App lock. Android's own BiometricPrompt (no library;
`USE_BIOMETRIC` permission), strong biometrics only, no PIN fallback. Locks on every start and whenever Studio leaves
the screen (not on rotation, and not while the prompt itself is showing). Turning it on or off needs a fingerprint.
Recovery: Sign out on the lock screen turns the lock off and requires the Google staff sign-in again. With the lock on,
the recent-apps preview is hidden.

**App Check status (3 Dec 2026).** The owner's phone token is registered for the Studio app, but the project's
*Firebase App Check API* (`firebaseappcheck.googleapis.com`) was still disabled, so token exchange fails with 403.
Enable it in Google Cloud console, confirm Studio > Security says "passes App Check", then set
`ENFORCE_STAFF_APP_CHECK=true` and redeploy functions.

**App Check enforced for staff (3 Dec 2026).** The owner enabled the App Check API; the phone's token now exchanges.
`functions/.env.woodimension` sets `ENFORCE_STAFF_APP_CHECK=true` and the five staff functions were redeployed. Probe:
a staff call without App Check gets `UNAUTHENTICATED` before any code runs; customer calls are unchanged. To undo:
set it to `false` and redeploy those functions. A new or reset Studio phone must have its token registered first.

## 19. Gifting and serial numbers (3–4 Dec 2026)

**Serial numbers.** Every certificate code has a public serial, `WDS-<year>-<XX>-<NNNNN>` (e.g. `WDS-2026-BK-00001`):
the year the code was made (or, for older codes, the year it got its serial), the product-type letters and a running
number per year and type, kept in `serialCounters` (server only, transaction-safe). The serial is public: it's printed
beside the private code, shown on the passport and written to NFC tags (`woodimension://passport/<serial>`). It proves
nothing on its own; only the private code registers a piece.
- `adminCreateCodes` returns `{ codes, serials }` (`serials[i]` belongs to `codes[i]`); Studio > Passport & codes shows
  and shares both.
- `redeemCode` returns `serial`. A code made before serials existed is given one the first time it's registered (or
  asked about by its owner), inside the same transaction.
- The customer app reads it (`CloudCommunityMapper.certificate`). Pieces it verified before serials existed are asked
  about once at start-up, three at a time (so the 10-an-hour registration limit is never used up).

**Gifting** (`functions/src/gifts.ts`, live since 3 Dec 2026). A registered piece moves to someone else:
1. `offerGift({ code })`: the giver's app sends the piece's **private code once** (as at registration). The server
   checks by its hash that the caller owns it (`permission-denied` otherwise, without saying whether the code exists),
   and returns a one-time gift code valid for 14 days (`GIFT_DAYS`). An open code for the same piece is returned again.
2. `receiveGift({ giftCode })`: in one transaction the gift is used up, a **new** certificate code is made for the new
   owner (same product, same serial, `giftedFrom`), the giver's code is retired (`redeemedBy: "gifted"`, so it answers
   "already registered" to anyone), and the `collections` entry moves. Answers: `valid` (+ the new code and the piece),
   `own_gift`, `accepted`, `cancelled`, `expired` or `unknown`. Wrong guesses share the registration limit.
3. `giftStatus` / `cancelGift({ giftCode })`: the giver only (`not-found` for anyone else).

Nothing new is stored about either person: guest ids, the code hash and dates. Gift documents are closed to every app
(staff can read them). Tests: `tests/functions.test.ts` ("gifts", "registration codes") and `tests/rules.test.ts`.
The demo build uses `DemoTransferService` (sample code `WDG-GJFT-XMAS`, "pretend the other person accepted").

**Live test (4 Dec 2026).** Owner's code `WD-BK-RBAF` registered on one emulator (release build), gifted as
`WDG-ZBMY-9DKT` to another, received there ("Verified"), giver's collection emptied, old code refused afterwards. The
test's records (gift, both codes, collection entry, attempt counters, push addresses, two anonymous accounts) were then
deleted with the CLI account; `serialCounters/2026-BK` was kept so serials never repeat.

**Deleting test data later.** Firestore documents can be removed from the Firebase console, or with the signed-in CLI
(`npx firebase firestore:delete <path> --project woodimension`). Anonymous accounts: Firebase console > Authentication
> Users. Never delete `serialCounters`.

**Customer cancel note.** A customer's own cancel writes "Cancelled by you." on the order's timeline (server, app and
web). The apps show it in the timeline only, never in the "Message from Woodimension" box
(`CloudOrderMapper.CUSTOMER_CANCEL_NOTE`, web `CUSTOMER_CANCEL_NOTE`).

## 20. Woodimension for Wear OS (4 Dec 2026)

No backend involvement. The `:wear` module (application id `com.woodimension.app`, same signing key; demo:
`.demo` with the debug key) gets everything from the phone app over the Wearable Data Layer (Play services
Wearable), never from Firebase. The format and pairing rules live in `:shared` (`shared/.../watch/WatchSync.kt`).

- **Pairing:** the watch shows a 6-digit code (SecureRandom; 10 minutes; 5 wrong tries make a new one). The phone sends
  the typed code as a Data Layer *request* (`/woodimension/pair`) to watches with the `woodimension_watch` capability;
  the watch answers `Ok`, `Wrong`, `NewCode` or `Taken` and remembers the phone's node id.
- **Copies:** `/woodimension/snapshot` messages (JSON, under ~90 KB), only from the paired phone, only to the paired
  watch (messages, not data items, so other watches on the same phone never get it). Holds orders (stage, message,
  pickup code = order reference), pieces (name, kind, wood, public serial, dates, engraving), news and notices. Never the
  private registration code. The phone sends one when any of those change, on pairing, on Sync now, and when the watch
  asks (`/woodimension/sync`).
- **Unpairing:** `/woodimension/unpair` either way; the watch wipes its copy and shows a new code.
- The watch app has **no permissions** (no internet). The capability array must survive resource shrinking:
  `wear/src/main/res/raw/keep.xml`.
- Test on the owner's watch with the demo builds on both devices.

## 21. Pickup confirmation (Handovers, 4 Dec 2026)

- When an order becomes `ready_for_collection` it gets `pickupSecret`: 8 characters from
  `ABCDEFGHJKLMNPQRSTUVWXYZ23456789`, made by `adminSetOrderStatus` or by Studio's status transaction (the rules
  require a new valid one on that move, and refuse any other change to it). Readable by the owner and staff only.
- The customer app stores it (Room version 5, `orders.pickup_secret`) and shows it in the pickup QR code as
  `WDO-AB12-CD34/K7P2M9QX` (`shared/.../PickupCode.kt`); the watch gets the same text from the phone.
- **`adminConfirmHandover({ orderId, secret? , withoutCode? })`** (staff, App Check enforced): only for a
  `ready_for_collection` order; the secret must match (constant-time), or `withoutCode: true` must be sent (older apps,
  typed references). Sets `collected`, `collectedAt`, `handover` (`code` / `checked_without_code`), deletes the secret,
  writes the customer timeline entry and an `order.handover` audit entry. Once only.
- A ready order can't go to `collected` any other way (rules and `adminSetOrderStatus`). `shipped` → `completed` is
  unchanged.
- Studio 0.5.0 › Handovers: waiting (status `ready_for_collection`), posted (`shipped`) and the last 30 handovers
  (index `orders: status, updatedAt desc`). Scanning uses Google's code scanner (`play-services-code-scanner`), which
  runs in Play services, so Studio has no CAMERA permission.

