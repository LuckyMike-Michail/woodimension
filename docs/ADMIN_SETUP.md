# Administration setup

> **Update (30 Nov 2026):** a Firebase-based design and a Phase 1 implementation now exist, run only
> against local emulators: see [BACKEND_ARCHITECTURE.md](BACKEND_ARCHITECTURE.md) and the `studio/`
> and `backend/` folders. The text below is the original requirements list; where it suggests a
> hand-built REST server, the Firebase design replaces it. Nothing is deployed.

**Original status: not built.** The Android app contains only the customer side. Everything below has to
be created on a server, and nothing was deployed, purchased or registered for this release. No
admin screen, hidden button, admin flag, key or password exists in the app, and none should.

## Why administration is not in the app

The app is public: anyone can unpack it and read everything inside. So any "admin mode", secret
gesture, locally stored flag or key in it protects nothing. All staff powers must be checked by
the server, against its own records, on every request. The customer app also has no staff
methods at all (a unit test, `theCustomerApiHasNoStaffActions`, fails if one is added).

## What staff need to do

| Staff action | Server endpoint (suggested) | Rule |
|---|---|---|
| Review submitted designs | `GET /admin/requests` | Staff role |
| Approve a request (it becomes an order) | `POST /admin/orders/{ref}/approve` | Staff role; must set the price |
| Decline a request | `POST /admin/orders/{ref}/decline` | Staff role; message required |
| Ask for changes | `POST /admin/orders/{ref}/request-changes` | Staff role; message required |
| Confirm the final price | included in approve, or `PUT …/price` | Staff role; cents and currency |
| Update the production stage | `POST /admin/orders/{ref}/stage` | Staff role; the server only allows the next stage or a documented step back |
| Set the estimated collection date | `PUT /admin/orders/{ref}/collection` | Staff role |
| Mark collected | `POST /admin/orders/{ref}/collected` | Staff role; only from `ready_for_collection` |
| Generate registration codes | `POST /admin/codes` | Staff role; see below |
| Manage passport information | `PUT /admin/passports/{serial}` | Staff role |
| Create community polls | `POST /admin/polls` | Staff role |

Each action is written to an audit log (who, what, when) and, where a customer should know,
creates a production event that appears on their timeline and may send a notification.

## Security requirements

1. **Separate system.** A web admin portal on its own address, not part of the customer API's
   token issuing. Customer tokens never carry staff rights.
2. **Strong staff sign-in.** Individual staff accounts with multi-factor authentication
   (for example through an identity provider). No shared password.
3. **Role checks on every endpoint**, using the account the server authenticated
   (see `AccessRules.kt` for the rules, written as plain functions that can be ported).
4. **No secrets in the app.** The app holds only the public base URL. API keys, signing keys,
   database passwords and the code-generation secret live on the server.
5. **Least privilege and audit.** Roles such as `reviewer` and `workshop` (stage updates only);
   every change logged and not editable.
6. **Rate limiting and lockout** on sign-in and on registration attempts.

## Generating registration codes

- Codes look like `WD-BK-7X92` (`WD`, a two letter product type from `ProductCategory.codePrefix`,
  four characters). Four characters is only about a million combinations per type, so they must
  **not** be treated as secret by themselves: the server must rate-limit attempts per account and
  per address, lock out repeated misses, and ideally add a second factor (for example the
  serial number's last digits printed beside the code) before launch.
- Generate with a cryptographically secure random source, one record per physical certificate,
  and store **only a hash** (with a server-side pepper). Print the code once on the certificate.
- Each record also holds the public serial number, product details and manufacturing date that
  become the passport.
- Redemption is atomic: `UPDATE codes SET redeemed_by = ? WHERE hash = ? AND redeemed_by IS NULL`
  and check one row changed. A second attempt, by anyone, gets `409`.
- Never email or log full codes. Provide staff a printable batch once, then show only the serial.

## Suggested minimal stack (a decision for Woodimension, not made here)

Any HTTPS service with a SQL database works. Whatever is chosen: managed hosting with automatic
backups, a database with row level ownership checks (customer id on every order), and a hosted
identity provider for staff. Choosing and paying for any of this is outside this update and
needs Woodimension's approval.

## What to configure in the app afterwards

1. Set `RemoteConfig.API_BASE_URL` (in `data/remote/RemoteServices.kt`) to the HTTPS address.
2. Add an HTTP-backed `OrderService`, `PollService` and `ProductCodeVerifier` implementing
   `docs/api/API_CONTRACT.md`, and use them in `AppContainer` when `RemoteConfig.isConfigured`.
3. Store the account token in encrypted storage, never in plain preferences.
4. Set `DiagnosticsConfig.EMAIL_ADDRESS` when the diagnostics address exists (unchanged).
5. For notifications from Woodimension: set up Firebase Cloud Messaging (or similar), and send
   a push when an order's stage changes. The app already has category switches, a permission
   flow and lock-screen-safe notifications; it only lacks the receiving service.

## Test data

Sample orders, sample polls and sample registration codes exist only in `src/demoData` (debug
and demo builds). The release build compiles empty versions, so no sample or test data can reach
real customers. Keep it that way: never move sample data into `src/main`.
