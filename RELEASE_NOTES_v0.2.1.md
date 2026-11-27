# Woodimension 0.2.1

The first bug-fix update for 0.2.x.

## Changed

- **Updates screen:** the squiggle between your version and the button is now the welcome tour's wavy progress line. It slides along while checking and slides to the end when the check finishes.

## Fixed

- **Check for updates shape:** shapes no longer look stretched while they morph, and when checking ends the shape turns back upright and rests in its original form.
- **Smoother turning** while checking: the slow spin no longer stops each time the shape changes.

Everything from [0.2.0](https://github.com/LuckyMike-Michail/woodimension/releases/tag/v0.2.0) is included: the welcome tour, Creative Studio design management, dismissible news, the catalogue details, clearer registration and optional diagnostics.

> [!IMPORTANT]
> **Verified product registration is still under development**, and ordering isn't available yet.
> The demo build checks sample codes on the phone only, which is not a secure verification.

## Which APK should I install?

| File | For | Registration |
|---|---|---|
| `Woodimension-0.2.1.apk` (release) | Everyday use and beta testing | Not available yet (verified registration is under development) |
| `Woodimension-0.2.1-demo.apk` (demo) | Trying every feature, including registration with sample codes | Sample codes, checked on the phone only |

- **Updating:** install over 0.2.0 or earlier. Your collection, designs, badges and settings are kept (same signing key).
- **Checking for updates:** Profile › Updates.

<details>
<summary><strong>Behind the scenes</strong></summary>

- **Tests:** 40 unit tests pass; lint reports no errors.
- **Version:** `versionName` 0.2.1, `versionCode` 7.

</details>

## Known issues

- **Send diagnostics** can't send yet: the diagnostics email address hasn't been set up. **Copy report** works.
- Product images are placeholder artwork, and dimensions aren't published yet.
- Ordering and payments aren't available.
