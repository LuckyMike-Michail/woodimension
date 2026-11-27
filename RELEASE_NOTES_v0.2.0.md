# Woodimension 0.2.0

The school beta release. A **welcome tour**, a more capable **Creative Studio**, a **Home screen**
that puts Studio and the catalogue first, a more informative **catalogue**, clearer
**registration** messages and **optional diagnostics** you control.

> [!IMPORTANT]
> **Verified product registration is still under development.** The release build can't
> register certificates yet; it opens when secure online verification launches. The **demo**
> build checks sample codes on the phone only, which is not a secure verification.
> **Ordering isn't available yet:** saving or exporting a design never sends anything to Woodimension.

## ✨ Highlights

- **Welcome tour** on first launch (skip any time; replay from Profile › Settings › Replay introduction).
- **Creative Studio:** rename, duplicate, a design summary, a local reference for each design, and **Export preview image**.
- **Home:** Studio and the catalogue first; news cards are compact and dismissible (dismissed news stays in Woodimension Labs).
- **Catalogue:** starting price, materials, dimensions, availability and Studio support on every product.
- **Diagnostics:** choose what to include and review it first. Reports aren't sent anywhere yet.

## Added

- **Welcome tour:** five pages, with Material 3 Expressive shapes and a wavy progress bar. Shown only on the first launch of a fresh install, not when updating.
- **Rename and duplicate designs** in Studio (My designs) and Profile (Saved designs). Delete still asks first.
- **Design references** like `WDD-7F3K-92QD`, given when a design is saved. Existing designs get one when you update.
- **Design summary:** product, wood, shape, dimensions, text, font, size, depth, pattern, text position, reference and save status.
- **Export preview image:** a PNG of the live preview, captioned "Preview only, not an order".
- **Dismissible announcements** with Undo, remembered across restarts, and a **Workshop news** archive in Labs where you can put them back on Home.
- **Check for updates** shows a Material 3 Expressive loading shape: all 35 expressive shapes morph into one another in a random order, inside a round theme-coloured highlight.
- **Catalogue filter** for products you can design in Studio, plus loading, empty and error states.
- **Diagnostics choices:** app version, Android version, device, settings, usage totals, error log and crash details, each optional, plus a problem description. A small sanitised error log is kept on the phone for this and can be cleared.

## Changed

- **Home** order: Studio → featured products → your numbers → workshop news → recent products → badges.
- **Registration** explains format problems as you type, and pauses for 30 seconds after five codes in a row aren't found.
- **Navigation:** 48 dp touch targets on the floating pill; the selected classic tab's name is bold.
- **"Finish & export"** is now **"Finish & share spec"**.
- **Privacy page** updated for the error log and diagnostics.

## Fixed

- Typing a registration code quickly could drop characters.
- A quick double tap on a back arrow could go back two screens.
- Lint error: navigation used a restricted Android API.
- Long design names could push row buttons off screen.

<details>
<summary><strong>Behind the scenes</strong></summary>

- **Database version 2** with a migration that keeps all existing products, designs and badges.
- **Ready for later:** an online catalogue, real product photos, and design submissions (the submission interface reports "not available" and never sends anything).
- **Diagnostics address:** set `DiagnosticsConfig.EMAIL_ADDRESS` to switch on email reports.
- **Tests:** 40 unit tests pass; lint reports no errors.
- **Version:** `versionName` 0.2.0, `versionCode` 6.

</details>

## Which APK should I install?

| File | For | Registration |
|---|---|---|
| `Woodimension-0.2.0.apk` (release) | Everyday use and beta testing | Not available yet (verified registration is under development) |
| `Woodimension-0.2.0-demo.apk` (demo) | Trying every feature, including registration with sample codes | Sample codes, checked on the phone only |

- **Updating:** install over 0.1.5 or earlier. Your collection, designs, badges and settings are kept (same signing key). You won't see the welcome tour, but you can open it from Profile.
- **Checking for updates:** Profile › Updates.

## Known issues

- **Send diagnostics** can't send yet: the diagnostics email address hasn't been set up. **Copy report** works.
- Product images are placeholder artwork, and dimensions aren't published yet.
- Ordering and payments aren't available.
