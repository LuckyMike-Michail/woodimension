// Fills the LOCAL emulators with a test staff account and a few sample orders, so Studio can be
// tried without any real project. It refuses to run unless the emulators are the target, and
// every sample document is marked `sample: true`.
//
//   npm run emulators          (in one terminal)
//   npm run seed               (in another)
//
// Sign in to a debug build of Studio with  owner@woodimension.test  /  local-emulator-only
import { initializeApp } from "firebase-admin/app";
import { getAuth } from "firebase-admin/auth";
import { getFirestore, Timestamp } from "firebase-admin/firestore";

process.env.FIREBASE_AUTH_EMULATOR_HOST ??= "127.0.0.1:9099";
process.env.FIRESTORE_EMULATOR_HOST ??= "127.0.0.1:8080";
if (!process.env.FIREBASE_AUTH_EMULATOR_HOST.match(/^(127\.0\.0\.1|localhost)/)) {
  console.error("Refusing to seed: the Auth emulator host isn't local.");
  process.exit(2);
}

const PROJECT = "demo-woodimension";
initializeApp({ projectId: PROJECT });
const auth = getAuth();
const db = getFirestore();

const EMAIL = "owner@woodimension.test";
const PASSWORD = "local-emulator-only";
let owner;
try { owner = await auth.getUserByEmail(EMAIL); } catch { owner = await auth.createUser({ email: EMAIL, password: PASSWORD, emailVerified: true }); }
await auth.setCustomUserClaims(owner.uid, { admin: true });

// An ordinary account with NO staff claim, to check Studio refuses it.
const CUSTOMER_EMAIL = "customer@woodimension.test";
try { await auth.getUserByEmail(CUSTOMER_EMAIL); } catch { await auth.createUser({ email: CUSTOMER_EMAIL, password: PASSWORD, emailVerified: true }); }

const customer = "sample-customer-1";
const samples = [
  ["WDO-AAAA-0001", "submitted"], ["WDO-AAAA-0002", "submitted"], ["WDO-AAAA-0003", "under_review"],
  ["WDO-AAAA-0004", "approved"], ["WDO-AAAA-0005", "engraving"], ["WDO-AAAA-0006", "ready_for_collection"],
  ["WDO-AAAA-0007", "collected"],
];
for (const [reference, status] of samples) {
  await db.collection("orders").doc(reference).set({
    schemaVersion: 1, reference, ownerUid: customer, status, productId: "keychain", productName: "Personalised Keychain",
    design: { name: "Sample design", text: "SAMPLE" }, instructions: "Sample order (emulator only)", sample: true,
    createdAt: Timestamp.now(), updatedAt: Timestamp.now(),
  });
}
// One published product and one draft: the apps must show the first and never the second.
await db.collection("products").doc("seed-walnut-coaster").set({
  status: "published", name: "Seed Walnut Coaster", categoryId: "coaster", summary: "A solid coaster.", description: "Cut from one piece.",
  priceFromCents: 450, priceToCents: 600, customisations: ["Name"], availability: "limited_edition", dimensions: "9 x 9 cm",
  createdAt: Timestamp.now(), updatedAt: Timestamp.now(),
});
await db.collection("products").doc("seed-draft-pen").set({
  status: "draft", name: "Seed Draft Pen", categoryId: "keychain", summary: "Not ready.", description: "Not ready.",
  priceFromCents: 100, priceToCents: 200, createdAt: Timestamp.now(), updatedAt: Timestamp.now(),
});
await db.collection("featureFlags").doc("phoneAuth").set({ enabled: false });
console.log(`Seeded the emulators: staff ${EMAIL}, non-staff ${CUSTOMER_EMAIL} (both: ${PASSWORD}) ${samples.length} sample orders and 2 products (1 published, 1 draft).`);
