# Woodimension API contract (v1, draft)

This is what the Woodimension Android app expects from a server, and what a browser-based
companion (for example for iPhone users) can use too. **No server exists yet.** Nothing here has
been deployed, and no service, account or domain was created. The app's base URL is blank
(`RemoteConfig.API_BASE_URL`), so release builds say "not set up yet" and send nothing.

Everything is plain JSON over HTTPS. Ids are strings, times are ISO-8601 UTC
(`2026-11-28T10:15:30Z`), dates are `YYYY-MM-DD`, money is whole cents plus an ISO currency.
Nothing depends on Android: the same shapes work for a web client.

## Principles

1. **HTTPS only.** The app refuses a base URL that doesn't start with `https://`.
2. **The server decides, the app asks.** The app never confirms an order, sets a price, moves
   a production stage, awards a server-side badge or counts a vote. It sends requests and reads
   results.
3. **Identity comes from the token, never the body.** Every request carries
   `Authorization: Bearer <token>`. The server looks up who the token belongs to and what role it
   has. The app never sends a customer id or role, and a request that tries is ignored.
4. **Least personal data.** Customers are anonymous accounts: no name, address, school, date of
   birth or location. Order instructions are free text capped at 300 characters, with a warning
   not to include personal details.
5. **No enumeration.** Order references are random (`WDO-XXXX-XXXX`, 8 characters from a 32
   character alphabet, about 40 bits) and every lookup checks ownership. A wrong reference and
   someone else's reference both answer `404`, so existence can't be probed.
6. **Rate limits** on registration, voting and order creation, per token and per address.

## Authentication

`POST /v1/accounts` creates an anonymous customer and returns `{ "token": "…" }`. The app
stores the token in Android's encrypted storage. No email or phone is needed. Optional account
recovery (later) would be a separate, opt-in step. Staff use a different system entirely (see
`docs/ADMIN_SETUP.md`); **staff tokens are never issued to, or accepted from, the app.**

## Customer endpoints

| Method and path | Purpose | Notes |
|---|---|---|
| `POST /v1/orders` | Send a manufacturing request | Body: `ManufacturingRequest`. Returns `Order` (`201`). `422` with `{ "message": "…" }` if the design isn't acceptable. |
| `GET /v1/orders` | The caller's own orders | Only the caller's. Returns `{ "orders": [Order] }`. |
| `GET /v1/orders/{reference}` | One order | `404` unless it belongs to the caller. |
| `POST /v1/orders/{reference}/cancel` | Cancel a request | Only the owner, only before approval; else `409`. |
| `POST /v1/registrations` | Redeem a registration code | Body: `{ "code": "WD-BK-7X92" }`. Atomic, single use. See below. |
| `GET /v1/passports` | The caller's passports | Returns `{ "passports": [Passport] }`. |
| `GET /v1/polls` | Open and recently closed polls | Returns `{ "polls": [Poll] }` with `myVote` for the caller. |
| `POST /v1/polls/{id}/vote` | Vote once | Body: `{ "option": "oak" }`. `409` if already voted, `410` if closed. |
| `POST /v1/devices` | Register for push notifications (later) | Opt-in; sends only an FCM/APNs token and the categories chosen. |

## Shapes

### ManufacturingRequest (customer to server)

```json
{
  "design": {
    "reference": "WDD-7F3K-92QD",
    "name": "Reading bookmark",
    "product": "bookmark",
    "wood": "birch",
    "shape": "arch_bookmark",
    "pattern": "leaves",
    "engraving": { "text": "READ MORE", "font": "rounded", "size": "m", "depth": "medium", "offsetX": 0.0, "offsetY": 0.0 },
    "complete": true,
    "updatedAt": "2026-11-28T10:15:30Z"
  },
  "productId": "engraved-bookmark",
  "customerInstructions": "Centre the text a little lower"
}
```

The server re-checks everything against its own catalogue (the app's catalogue is not
trusted): the product exists, the wood is available, the text fits, the size is makeable.

### Order (server to customer)

```json
{
  "reference": "WDO-7F3K-92QD",
  "productName": "Bookmark: Reading bookmark",
  "design": { "...": "as above" },
  "stage": "engraving",
  "issue": null,
  "submittedAt": "2026-11-20T09:00:00Z",
  "estimatedCollection": "2026-12-03",
  "confirmedPriceCents": 500,
  "currency": "EUR",
  "customerInstructions": "",
  "message": "Your piece is on the laser now.",
  "updatedAt": "2026-11-27T14:02:00Z",
  "events": [
    { "stage": "submitted", "issue": null, "at": "2026-11-20T09:00:00Z", "message": "" },
    { "stage": "under_review", "issue": null, "at": "2026-11-21T08:00:00Z", "message": "" },
    { "stage": "approved", "issue": null, "at": "2026-11-22T10:30:00Z", "message": "Design approved. Final price confirmed." }
  ]
}
```

`stage` is one of `submitted`, `under_review`, `approved`, `material_preparation`, `engraving`,
`finishing`, `quality_inspection`, `ready_for_collection`, `collected`.
`issue` is `null` or one of `changes_requested`, `delayed`, `declined`, `cancelled`.
`confirmedPriceCents` and `estimatedCollection` are `null` until staff set them. An unknown
`stage` makes the app discard that order rather than guess.

**A request is not an order until `stage` reaches `approved`.** Before that the app calls it a
request. Stages and events change only when staff change them; the app never advances them on a
timer.

### Passport and registration

`POST /v1/registrations` checks the code on the server and, in one atomic step, marks it
redeemed by the caller. Responses: `200` with the `Passport` (success), `404` unknown code,
`409` already redeemed (by anyone), `429` too many attempts.

```json
{
  "serialNumber": "WDS-2026-BK-00142",
  "productName": "Engraved Bookmark · Forest Path",
  "product": "bookmark",
  "wood": "birch",
  "modelNumber": "WDM-BK-02",
  "manufactured": "2026-10-14",
  "edition": "Everyday Essentials",
  "personalisation": "Keep reading, Aoife",
  "verified": true
}
```

**Two different numbers.** The *registration code* (`WD-XX-XXXX`) is private and single-use: it
proves ownership once and must never appear on a shared image or in a log. The *serial number*
(`WDS-YYYY-XX-NNNNN`) is public: it identifies the piece, is safe on a passport image, and
doesn't let anyone register the piece. The server stores only a hash of each registration code.
No valid code is ever in the app.

### Poll

```json
{
  "id": "wood-2026-12",
  "title": "Which wood should we try next?",
  "description": "…",
  "topic": "Material",
  "options": [ { "id": "oak", "label": "Oak", "description": "", "votes": null } ],
  "closesAt": "2026-12-14T00:00:00Z",
  "resultsPublished": false,
  "myVote": null
}
```

`votes` is `null` unless staff publish results. One vote per customer per poll is a unique
constraint on `(poll, customer)` in the server's database.

## Errors

`{ "error": "code", "message": "Plain-language message the app may show" }` with a standard HTTP
status. The app maps `401/403` to "no access", network failure to "offline" (and shows its saved
copy), `5xx` to "try again later".

## Browser companion (iPhone and others)

A web app can use the same endpoints with the same token model. Customers should be able to
see their orders and passports on any supported platform once accounts can be linked (an
optional step, not required to use the app). Cross-platform needs: CORS limited to Woodimension's
own origins, `SameSite` cookies or bearer tokens (never both), and the same rate limits.
