# Woodimension 0.3.4

> **Woodimension is now connected.** Send a request and follow it, register products with a verified code, read the workshop's news, vote in polls and, if you like, get notifications.

## ✨ What's new

- **Online requests and orders:** your request reaches Woodimension. Follow it, read updates and cancel it until it's approved. Nothing is shown as sent until Woodimension has it.
- **Verified registration:** Woodimension checks the code on your certificate. Each code works once, and your private code is never shared or exported.
- **News from Woodimension** in Discover and on Home, kept for offline.
- **Community polls:** one anonymous vote each in Labs; results appear when Woodimension shares them.
- **Optional notifications** (Profile › Notifications): news, polls and order updates. All off until you switch them on. Order updates never name your product or price.
- **Online catalogue:** products Woodimension publishes appear in the catalogue.

## 🔧 Changed

- **Tablets:** the floating pill now follows your Navigation bar choices (bottom or side). Classic still uses the side rail.
- **Dates** are shown day first, like 12-12-2026.

The full list is in [CHANGELOG.md](CHANGELOG.md#034) and in the app under Profile › What's new.

## Which APK should I install?

| File | For | Registration, ordering, polls, news |
|---|---|---|
| `Woodimension-0.3.4.apk` (release) | Everyday use | Online, with Woodimension |
| `Woodimension-0.3.4-demo.apk` (demo) | Trying every feature | Sample codes, orders and polls, kept on the phone; nothing is sent |

- **Updating:** install over 0.3.3 or earlier. Your collection, designs, badges and settings are kept.
- **New permission:** the release app asks Android for the normal install-time `c2dm.RECEIVE` permission so push messages can arrive. There's no prompt for it; the demo doesn't have it.

## Known issues

- **Care guide text and reminder intervals are placeholders** (marked TODO in the guides). Don't rely on them as woodworking advice yet.
- **Email isn't switched on:** Review & request only offers *Save as PDF* until Woodimension's orders address is set.
- **Product photos** aren't shown yet.
- **Send diagnostics** can't send yet: the diagnostics email address hasn't been set up. **Copy report** works.
- Push messages haven't been tested at scale; if one doesn't arrive, the app still shows everything when you open it.
