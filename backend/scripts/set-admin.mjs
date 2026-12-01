// Gives one account the staff ("admin") role by setting a custom claim. This is the ONLY way
// a claim is ever set: no app, no client and no Cloud Function can do it.
//
//   Emulator (safe, local):
//     set FIREBASE_AUTH_EMULATOR_HOST=127.0.0.1:9099
//     node scripts/set-admin.mjs owner@example.com
//
//   Real project: only after the owner has approved creating one. Needs a service account key
//   kept OUTSIDE the repository and pointed to by GOOGLE_APPLICATION_CREDENTIALS, plus the
//   explicit flag below. Never commit or share that key.
//     node scripts/set-admin.mjs owner@example.com --project <id> --production
import { initializeApp } from "firebase-admin/app";
import { getAuth } from "firebase-admin/auth";

const args = process.argv.slice(2);
const email = args.find((a) => !a.startsWith("--"));
const production = args.includes("--production");
const projectIdx = args.indexOf("--project");
const projectId = projectIdx >= 0 ? args[projectIdx + 1] : "demo-woodimension";
const emulator = Boolean(process.env.FIREBASE_AUTH_EMULATOR_HOST);

if (!email) { console.error("Usage: node scripts/set-admin.mjs <email> [--project <id> --production]"); process.exit(2); }
if (!emulator && !production) {
  console.error("Refusing to run: no Auth emulator is set (FIREBASE_AUTH_EMULATOR_HOST), and --production was not given.");
  process.exit(2);
}
if (production && (!process.env.GOOGLE_APPLICATION_CREDENTIALS || projectId.startsWith("demo-"))) {
  console.error("--production needs GOOGLE_APPLICATION_CREDENTIALS (a key kept outside the repo) and a real --project id.");
  process.exit(2);
}

initializeApp({ projectId });
const auth = getAuth();
const user = await auth.getUserByEmail(email);
if (user.providerData.length === 0 || user.providerData.every((p) => p.providerId === "anonymous")) {
  console.error("That account is anonymous. Staff must sign in with a real account.");
  process.exit(2);
}
await auth.setCustomUserClaims(user.uid, { ...(user.customClaims ?? {}), admin: true });
console.log(`admin claim set for ${email} (${user.uid}) in ${emulator ? "the emulator" : projectId}. They must sign in again to get it.`);
