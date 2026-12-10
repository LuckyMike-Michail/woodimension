import { afterAll, beforeAll, beforeEach, describe, it } from "vitest";
import {
  assertFails,
  assertSucceeds,
  initializeTestEnvironment,
  type RulesTestEnvironment,
} from "@firebase/rules-unit-testing";
import { doc, getDoc, setDoc, updateDoc, deleteDoc, serverTimestamp, Timestamp, collection, getDocs, query, where, writeBatch } from "firebase/firestore";
import { readFileSync } from "node:fs";

let env: RulesTestEnvironment;

beforeAll(async () => {
  env = await initializeTestEnvironment({
    projectId: "demo-woodimension",
    firestore: { rules: readFileSync("firestore.rules", "utf8"), host: "127.0.0.1", port: 8080 },
  });
});
afterAll(async () => { await env.cleanup(); });
beforeEach(async () => { await env.clearFirestore(); });

const anon = (uid: string) => env.authenticatedContext(uid, { firebase: { sign_in_provider: "anonymous" } }).firestore();
const admin = () => env.authenticatedContext("owner-1", { admin: true }).firestore();
const nobody = () => env.unauthenticatedContext().firestore();

/** Writes documents as the server would (bypassing rules), like a Cloud Function. */
async function seed(fn: (db: any) => Promise<void>) {
  await env.withSecurityRulesDisabled(async (ctx) => { await fn(ctx.firestore()); });
}

const REF = "WDO-AB12-CD34";
/** The design exactly as the app (WireFormat.designToJson) and the web (designToWire) send it. */
const DESIGN = {
  reference: "WD-AB12-CD34", name: "My tag", product: "keychain", wood: "birch", shape: "rounded", pattern: "none",
  engraving: { text: "MIKE", font: "rounded", size: "m", depth: "medium", offsetX: 0, offsetY: 0.25 },
  complete: true, updatedAt: "2026-12-03T10:15:30.123Z",
};
function newOrder(uid: string, over: Record<string, unknown> = {}) {
  return {
    schemaVersion: 1, reference: REF, ownerUid: uid, status: "submitted",
    productId: "keychain", productName: "Personalised Keychain",
    design: DESIGN, instructions: "Centre the text.",
    createdAt: serverTimestamp(), updatedAt: serverTimestamp(), ...over,
  };
}

describe("deny by default", () => {
  it("refuses everything for signed-out users and unknown collections", async () => {
    await assertFails(getDoc(doc(nobody(), "orders", REF)));
    await assertFails(setDoc(doc(anon("a"), "madeUp", "x"), { a: 1 }));
    await assertFails(getDoc(doc(anon("a"), "madeUp", "x")));
  });
});

describe("roles can't be self-granted", () => {
  it("a customer can't write an admin flag or role to their profile", async () => {
    const db = anon("alice");
    await assertFails(setDoc(doc(db, "users", "alice"), { createdAt: serverTimestamp(), admin: true }));
    await assertFails(setDoc(doc(db, "users", "alice"), { createdAt: serverTimestamp(), role: "admin" }));
    await assertSucceeds(setDoc(doc(db, "users", "alice"), { createdAt: serverTimestamp(), locale: "en-IE" }));
    await assertFails(updateDoc(doc(db, "users", "alice"), { admin: true }));
    await assertFails(updateDoc(doc(db, "users", "alice"), { role: "admin" }));
    await assertSucceeds(updateDoc(doc(db, "users", "alice"), { locale: "ga" }));
  });
  it("profile preferences are typed and small", async () => {
    const db = anon("alice");
    await assertFails(setDoc(doc(db, "users", "alice"), { createdAt: serverTimestamp(), locale: "x".repeat(21) }));
    await assertFails(setDoc(doc(db, "users", "alice"), { createdAt: serverTimestamp(), locale: 5 }));
    await assertFails(setDoc(doc(db, "users", "alice"), { createdAt: serverTimestamp(), notificationCategories: "all" }));
    await assertFails(setDoc(doc(db, "users", "alice"), { createdAt: serverTimestamp(), notificationCategories: Array(11).fill("news") }));
    await assertSucceeds(setDoc(doc(db, "users", "alice"), { createdAt: serverTimestamp(), notificationCategories: ["news", "orders"] }));
    await assertFails(updateDoc(doc(db, "users", "alice"), { locale: { big: "x" } }));
  });
  it("a customer can't write to someone else's profile", async () => {
    await assertFails(setDoc(doc(anon("mallory"), "users", "alice"), { createdAt: serverTimestamp() }));
  });
});

/** What the customer app sends: the request, the first timeline entry and the "last request" stamp, in one batch. */
async function sendRequest(db: any, uid: string, over: Record<string, unknown> = {}, opts: { stamp?: boolean; event?: boolean; profile?: "create" | "update" } = {}) {
  const batch = writeBatch(db);
  if (opts.stamp !== false) {
    const user = doc(db, "users", uid);
    if (opts.profile === "update") batch.update(user, { lastOrderAt: serverTimestamp() });
    else batch.set(user, { createdAt: serverTimestamp(), lastOrderAt: serverTimestamp() });
  }
  batch.set(doc(db, "orders", REF), newOrder(uid, over));
  if (opts.event !== false) batch.set(doc(collection(db, "orderEvents")), { orderId: REF, ownerUid: uid, visibility: "customer", status: "submitted", from: null, message: null, at: serverTimestamp() });
  return batch.commit();
}

/** What Studio sends for a status change: the order update, a timeline entry and an audit entry, in one batch. */
async function moveOrder(db: any, staffUid: string, to: string, fields: Record<string, unknown> = {}, opts: { eventStatus?: string; note?: string } = {}) {
  const batch = writeBatch(db);
  batch.update(doc(db, "orders", REF), { status: to, updatedAt: serverTimestamp(), updatedBy: staffUid, ...fields });
  batch.set(doc(collection(db, "orderEvents")), { orderId: REF, ownerUid: "alice", visibility: "customer", status: opts.eventStatus ?? to, from: null, message: (fields.message as string) ?? null, at: serverTimestamp() });
  if (opts.note) batch.set(doc(collection(db, "orderNotes")), { orderId: REF, text: opts.note, by: staffUid, at: serverTimestamp() });
  batch.set(doc(collection(db, "adminAuditLogs")), { action: "order.status", by: staffUid, orderId: REF, from: null, to, at: serverTimestamp() });
  return batch.commit();
}

async function seedOrderAt(status: string, extra: Record<string, unknown> = {}) {
  await seed((db) => setDoc(doc(db, "orders", REF), { ...newOrder("alice"), status, createdAt: Timestamp.now(), updatedAt: Timestamp.now(), ...extra }));
}

describe("orders: a customer sends a request", () => {
  it("lets a customer send their own first-status request, stamping their profile in the same batch", async () => {
    await assertSucceeds(sendRequest(anon("alice"), "alice"));
  });
  it("works for a returning customer whose profile already exists, once the last stamp is old enough", async () => {
    await seed((db) => setDoc(doc(db, "users", "alice"), { createdAt: Timestamp.now(), lastOrderAt: Timestamp.fromMillis(Date.now() - 120_000) }));
    await assertSucceeds(sendRequest(anon("alice"), "alice", {}, { profile: "update" }));
  });
  it("allows only one request a minute per customer", async () => {
    await seed((db) => setDoc(doc(db, "users", "alice"), { createdAt: Timestamp.now(), lastOrderAt: Timestamp.fromMillis(Date.now() - 10_000) }));
    await assertFails(sendRequest(anon("alice"), "alice", {}, { profile: "update" }));
    // ...and a different customer isn't affected
    await assertSucceeds(sendRequest(anon("bob"), "bob"));
  });
  it("refuses a request that doesn't stamp the profile (so the timer can't be skipped)", async () => {
    await assertFails(sendRequest(anon("alice"), "alice", {}, { stamp: false }));
  });
  it("refuses a request for someone else, in a later status, or with a price or schedule", async () => {
    const db = anon("alice");
    await assertFails(sendRequest(db, "alice", { ownerUid: "bob" }));
    await assertFails(sendRequest(db, "alice", { status: "approved" }));
    await assertFails(sendRequest(db, "alice", { priceCents: 100 }));
    await assertFails(sendRequest(db, "alice", { estimatedCollection: "2026-12-01" }));
    await assertFails(sendRequest(db, "alice", { message: "approved already" }));
  });
  it("refuses a bad reference, a long note, or no design", async () => {
    const db = anon("alice");
    await assertFails(sendRequest(db, "alice", { reference: "WDO-ZZZZ-ZZZZ" }));
    await assertFails(sendRequest(db, "alice", { instructions: "x".repeat(301) }));
    await assertFails(sendRequest(db, "alice", { design: "not a map" }));
    await assertFails(sendRequest(db, "alice", { design: { text: "no name" } }));
  });
  it("accepts only the known design fields, each short (no blobs parked in an order)", async () => {
    const db = anon("alice");
    await assertFails(sendRequest(db, "alice", { design: { ...DESIGN, extra: "x" } }));
    await assertFails(sendRequest(db, "alice", { design: { ...DESIGN, wood: "w".repeat(41) } }));
    await assertFails(sendRequest(db, "alice", { design: { ...DESIGN, name: "n".repeat(61) } }));
    await assertFails(sendRequest(db, "alice", { design: { ...DESIGN, engraving: { ...DESIGN.engraving, text: "t".repeat(61) } } }));
    await assertFails(sendRequest(db, "alice", { design: { ...DESIGN, engraving: { ...DESIGN.engraving, blob: "x" } } }));
    await assertFails(sendRequest(db, "alice", { design: { ...DESIGN, engraving: "MIKE" } }));
    await assertFails(sendRequest(db, "alice", { design: { ...DESIGN, complete: "yes" } }));
    await assertFails(sendRequest(db, "alice", { design: { ...DESIGN, engraving: { ...DESIGN.engraving, offsetX: "0" } } }));
    await assertSucceeds(sendRequest(db, "alice", { design: { name: "Minimal" } }));
  });
  it("won't take a basket written straight from the app: baskets go through submitOrder", async () => {
    const piece = { productId: "keychain", productName: "Keychain: Mum", design: DESIGN, quantity: 2 };
    await assertFails(sendRequest(anon("alice"), "alice", { items: [piece] }));
  });
  it("lets a design say it has the customer's photo, but never carry one", async () => {
    // Only the photo's size ("s", "m" or "l"): the photo itself stays on the customer's phone.
    await assertSucceeds(sendRequest(anon("alice"), "alice", { design: { ...DESIGN, engraving: { ...DESIGN.engraving, photo: "m" } } }));
    await env.clearFirestore();
    const db = anon("bob");
    await assertFails(sendRequest(db, "bob", { design: { ...DESIGN, engraving: { ...DESIGN.engraving, photo: "data:image/jpeg;base64,/9j/4AAQSkZJRgABAQ" } } }));
    await assertFails(sendRequest(db, "bob", { design: { ...DESIGN, engraving: { ...DESIGN.engraving, photo: true } } }));
    await assertFails(sendRequest(db, "bob", { design: { ...DESIGN, engraving: { ...DESIGN.engraving, photoData: "x" } } }));
  });
  it("makes a repeated send a failure, not a duplicate or an overwrite", async () => {
    await assertSucceeds(sendRequest(anon("alice"), "alice"));
    await assertFails(sendRequest(anon("alice"), "alice", {}, { profile: "update" }));
  });
  it("won't let a customer write someone else's timeline entry or a fake staff one", async () => {
    const db = anon("alice");
    const bad = writeBatch(db);
    bad.set(doc(db, "users", "alice"), { createdAt: serverTimestamp(), lastOrderAt: serverTimestamp() });
    bad.set(doc(db, "orders", REF), newOrder("alice"));
    bad.set(doc(collection(db, "orderEvents")), { orderId: REF, ownerUid: "alice", visibility: "customer", status: "approved", from: null, message: null, at: serverTimestamp() });
    await assertFails(bad.commit());
  });
});

describe("orders: reading and the customer can't change them", () => {
  it("lets owners read only their own orders", async () => {
    await seedOrderAt("submitted");
    await assertSucceeds(getDoc(doc(anon("alice"), "orders", REF)));
    await assertFails(getDoc(doc(anon("bob"), "orders", REF)));
    await assertFails(getDoc(doc(nobody(), "orders", REF)));
    await assertSucceeds(getDoc(doc(admin(), "orders", REF)));
  });
  it("can't be listed across customers", async () => {
    await seedOrderAt("submitted");
    await assertFails(getDocs(collection(anon("bob"), "orders")));
    await assertSucceeds(getDocs(query(collection(anon("alice"), "orders"), where("ownerUid", "==", "alice"))));
    await assertSucceeds(getDocs(collection(admin(), "orders")));
  });
  it("refuses a customer editing or deleting an order, including approving it themselves", async () => {
    await seedOrderAt("under_review");
    const db = anon("alice");
    await assertFails(updateDoc(doc(db, "orders", REF), { status: "approved", updatedAt: serverTimestamp(), updatedBy: "alice", priceCents: 1, currency: "EUR" }));
    await assertFails(updateDoc(doc(db, "orders", REF), { priceCents: 1 }));
    await assertFails(updateDoc(doc(db, "orders", REF), { instructions: "changed" }));
    await assertFails(deleteDoc(doc(db, "orders", REF)));
    await assertFails(deleteDoc(doc(admin(), "orders", REF)));
  });
});

describe("orders: staff change status", () => {
  const staff = "owner-1";
  it("lets staff make a valid move, with a timeline entry, a private note and an audit entry", async () => {
    await seedOrderAt("submitted");
    await assertSucceeds(moveOrder(admin(), staff, "under_review", { message: "Looking at it." }, { note: "Check the grain" }));
  });
  it("refuses a move the status table doesn't allow", async () => {
    await seedOrderAt("submitted");
    await assertFails(moveOrder(admin(), staff, "approved", { priceCents: 500, currency: "EUR" })); // skips review
    await assertFails(moveOrder(admin(), staff, "completed"));
    await assertFails(moveOrder(admin(), staff, "nonsense"));
  });
  it("needs a whole-cent euro price to approve, and only approving sets one", async () => {
    await seedOrderAt("under_review");
    await assertFails(moveOrder(admin(), staff, "approved"));
    await assertFails(moveOrder(admin(), staff, "approved", { priceCents: 5.5, currency: "EUR" }));
    await assertFails(moveOrder(admin(), staff, "approved", { priceCents: 500, currency: "USD" }));
    await assertFails(moveOrder(admin(), staff, "approved", { priceCents: -5, currency: "EUR" }));
    await assertSucceeds(moveOrder(admin(), staff, "approved", { priceCents: 650, currency: "EUR", estimatedCollection: "2026-12-12" }));
  });
  it("refuses a price on any other move", async () => {
    await seedOrderAt("approved", { priceCents: 650, currency: "EUR" });
    await assertFails(moveOrder(admin(), staff, "material_preparation", { priceCents: 700, currency: "EUR" }));
    await assertSucceeds(moveOrder(admin(), staff, "material_preparation"));
  });
  it("needs a message to decline, cancel or ask the customer, and a tracking reference to ship", async () => {
    await seedOrderAt("under_review");
    await assertFails(moveOrder(admin(), staff, "declined"));
    await assertFails(moveOrder(admin(), staff, "awaiting_customer", { message: "" }));
    await assertSucceeds(moveOrder(admin(), staff, "awaiting_customer", { message: "Which size would you like?" }));
    await seedOrderAt("ready_for_collection");
    await assertFails(moveOrder(admin(), staff, "shipped"));
    await assertSucceeds(moveOrder(admin(), staff, "shipped", { trackingReference: "AN123456789IE" }));
  });
  it("won't touch other fields (owner, design, reference, creation time)", async () => {
    await seedOrderAt("submitted");
    await assertFails(moveOrder(admin(), staff, "under_review", { ownerUid: "mallory" }));
    await assertFails(moveOrder(admin(), staff, "under_review", { design: { name: "swapped" } }));
    await assertFails(moveOrder(admin(), staff, "under_review", { createdAt: Timestamp.now() }));
  });
  it("refuses a timeline entry that doesn't match the order's new status, or a bad date", async () => {
    await seedOrderAt("submitted");
    await assertFails(moveOrder(admin(), staff, "under_review", {}, { eventStatus: "approved" }));
    await assertFails(moveOrder(admin(), staff, "under_review", { estimatedCollection: "next week" }));
  });
  it("lets only staff do any of it, and never from a customer or signed-out visitor", async () => {
    await seedOrderAt("submitted");
    await assertFails(moveOrder(anon("alice"), "alice", "under_review"));
    await assertFails(moveOrder(nobody(), "x", "under_review"));
  });
  it("needs a one-time pickup secret to become ready to collect, and nothing else may change it", async () => {
    await seedOrderAt("quality_inspection");
    await assertFails(moveOrder(admin(), staff, "ready_for_collection"));
    await assertFails(moveOrder(admin(), staff, "ready_for_collection", { pickupSecret: "short" }));
    await assertFails(moveOrder(admin(), staff, "ready_for_collection", { pickupSecret: "K7P2M9Q0" })); // 0 isn't used
    await assertSucceeds(moveOrder(admin(), staff, "ready_for_collection", { pickupSecret: "K7P2M9QX" }));
    await seedOrderAt("ready_for_collection", { pickupSecret: "K7P2M9QX" });
    await assertFails(moveOrder(admin(), staff, "quality_inspection", { pickupSecret: "AAAAAAAA" }));
  });
  it("never hands a ready order over directly: that needs the pickup code (adminConfirmHandover)", async () => {
    await seedOrderAt("ready_for_collection", { pickupSecret: "K7P2M9QX" });
    await assertFails(moveOrder(admin(), staff, "collected"));
    // Posting it is still a normal move.
    await assertSucceeds(moveOrder(admin(), staff, "shipped", { trackingReference: "AN123456789IE" }));
  });
  it("lets only the owner (and staff) read the pickup secret", async () => {
    await seedOrderAt("ready_for_collection", { pickupSecret: "K7P2M9QX" });
    await assertSucceeds(getDoc(doc(anon("alice"), "orders", REF)));
    await assertFails(getDoc(doc(anon("bob"), "orders", REF)));
  });
  it("ends orders for good", async () => {
    await seedOrderAt("collected");
    await assertFails(moveOrder(admin(), staff, "under_review"));
    await seedOrderAt("declined");
    await assertFails(moveOrder(admin(), staff, "submitted"));
  });
});

describe("order events and internal notes", () => {
  beforeEach(async () => {
    await seed(async (db) => {
      await setDoc(doc(db, "orderEvents", "e1"), { orderId: REF, ownerUid: "alice", visibility: "customer", at: Timestamp.now(), status: "under_review" });
      await setDoc(doc(db, "orderEvents", "e2"), { orderId: REF, ownerUid: "alice", visibility: "internal", at: Timestamp.now(), status: "under_review" });
      await setDoc(doc(db, "orderNotes", "n1"), { orderId: REF, text: "Check the grain direction", at: Timestamp.now() });
    });
  });
  it("shows an owner only the customer-visible events", async () => {
    await assertSucceeds(getDoc(doc(anon("alice"), "orderEvents", "e1")));
    await assertFails(getDoc(doc(anon("alice"), "orderEvents", "e2")));
    await assertFails(getDoc(doc(anon("bob"), "orderEvents", "e1")));
    await assertSucceeds(getDoc(doc(admin(), "orderEvents", "e2")));
  });
  it("keeps internal manufacturing notes private to staff", async () => {
    await assertFails(getDoc(doc(anon("alice"), "orderNotes", "n1")));
    await assertFails(getDoc(doc(nobody(), "orderNotes", "n1")));
    await assertSucceeds(getDoc(doc(admin(), "orderNotes", "n1")));
  });
  it("can't be edited or deleted by anyone", async () => {
    await assertFails(updateDoc(doc(admin(), "orderEvents", "e1"), { message: "edited" }));
    await assertFails(deleteDoc(doc(admin(), "orderEvents", "e1")));
    await assertFails(updateDoc(doc(admin(), "orderNotes", "n1"), { text: "edited" }));
    await assertFails(deleteDoc(doc(admin(), "orderNotes", "n1")));
    await assertFails(setDoc(doc(anon("alice"), "orderNotes", "n2"), { orderId: REF, text: "x", by: "alice", at: serverTimestamp() }));
  });
});

const product = (over: Record<string, unknown> = {}) => ({
  name: "Keychain", categoryId: "keychain", summary: "Small.", description: "Birch.", priceFromCents: 300, priceToCents: 800,
  woods: ["birch"], dimensions: "6 x 3 cm", customisations: ["Name"], manufacturingDays: 7, availability: "made_to_order",
  status: "published", createdAt: serverTimestamp(), updatedAt: serverTimestamp(), ...over,
});

describe("catalogue and announcements", () => {
  beforeEach(async () => {
    await seed(async (db) => {
      await setDoc(doc(db, "products", "pub"), { ...product(), createdAt: Timestamp.now(), updatedAt: Timestamp.now() });
      await setDoc(doc(db, "products", "draft"), { ...product({ name: "Secret", status: "draft" }), createdAt: Timestamp.now(), updatedAt: Timestamp.now() });
      await setDoc(doc(db, "announcements", "live"), { status: "published", publishAt: Timestamp.fromMillis(Date.now() - 60_000), title: "Hi" });
      await setDoc(doc(db, "announcements", "later"), { status: "published", publishAt: Timestamp.fromMillis(Date.now() + 3_600_000), title: "Soon" });
      await setDoc(doc(db, "announcements", "draft"), { status: "draft", publishAt: Timestamp.fromMillis(Date.now() - 60_000), title: "Wip" });
    });
  });
  it("shows published products to everyone and drafts only to staff", async () => {
    await assertSucceeds(getDoc(doc(nobody(), "products", "pub")));
    await assertFails(getDoc(doc(nobody(), "products", "draft")));
    await assertFails(getDoc(doc(anon("alice"), "products", "draft")));
    await assertSucceeds(getDoc(doc(admin(), "products", "draft")));
  });
  it("only staff can change products, and never delete them", async () => {
    await assertFails(setDoc(doc(anon("alice"), "products", "x"), product()));
    await assertFails(updateDoc(doc(anon("alice"), "products", "pub"), { name: "Hacked" }));
    await assertSucceeds(setDoc(doc(admin(), "products", "x"), product()));
    await assertFails(deleteDoc(doc(admin(), "products", "pub")));
  });
  it("validates what staff save: prices, woods, category, edition size and unknown fields", async () => {
    const db = admin();
    await assertFails(setDoc(doc(db, "products", "bad1"), product({ priceFromCents: 0 })));
    await assertFails(setDoc(doc(db, "products", "bad2"), product({ priceFromCents: 900, priceToCents: 800 })));
    await assertFails(setDoc(doc(db, "products", "bad3"), product({ woods: [] })));
    await assertFails(setDoc(doc(db, "products", "bad4"), product({ categoryId: "spaceship" })));
    await assertFails(setDoc(doc(db, "products", "bad5"), product({ name: "x" })));
    await assertFails(setDoc(doc(db, "products", "bad6"), product({ availability: "limited_edition" })));
    await assertFails(setDoc(doc(db, "products", "bad7"), product({ editionSize: 10 })));
    await assertFails(setDoc(doc(db, "products", "bad8"), product({ isAdminApproved: true })));
    await assertFails(setDoc(doc(db, "products", "bad9"), product({ status: "live" })));
    await assertSucceeds(setDoc(doc(db, "products", "ok1"), product({ availability: "limited_edition", editionSize: 50 })));
  });
  it("lets staff publish and archive with a partial update, but not rewrite when a product was created", async () => {
    const db = admin();
    await assertSucceeds(updateDoc(doc(db, "products", "draft"), { status: "published", updatedAt: serverTimestamp() }));
    await assertSucceeds(updateDoc(doc(db, "products", "draft"), { status: "archived", updatedAt: serverTimestamp() }));
    await assertFails(updateDoc(doc(db, "products", "draft"), { createdAt: Timestamp.now(), updatedAt: serverTimestamp() }));
    await assertFails(updateDoc(doc(db, "products", "draft"), { status: "published" })); // updatedAt must be the server time
    await assertFails(updateDoc(doc(anon("alice"), "products", "draft"), { status: "published", updatedAt: serverTimestamp() }));
  });
  it("shows an announcement only once it is published and due", async () => {
    await assertSucceeds(getDoc(doc(nobody(), "announcements", "live")));
    await assertFails(getDoc(doc(nobody(), "announcements", "later")));
    await assertFails(getDoc(doc(anon("alice"), "announcements", "draft")));
    await assertSucceeds(getDoc(doc(admin(), "announcements", "draft")));
    await assertFails(setDoc(doc(anon("alice"), "announcements", "mine"), { status: "published" }));
  });
});

describe("registration codes and collections", () => {
  it("hides codes from customers entirely and from client writes", async () => {
    await seed((db) => setDoc(doc(db, "redemptionCodes", "h1"), { redeemedBy: null, serial: "WDS-1" }));
    await assertFails(getDoc(doc(anon("alice"), "redemptionCodes", "h1")));
    await assertFails(updateDoc(doc(anon("alice"), "redemptionCodes", "h1"), { redeemedBy: "alice" }));
    await assertSucceeds(getDoc(doc(admin(), "redemptionCodes", "h1")));
    await assertFails(updateDoc(doc(admin(), "redemptionCodes", "h1"), { redeemedBy: "x" }));
    // Gift codes: no app can read or write them, not even staff writes.
    await seed((db) => setDoc(doc(db, "gifts", "WDG-AAAA-BBBB"), { fromUid: "alice", codeHash: "h1", status: "waiting" }));
    await assertFails(getDoc(doc(anon("alice"), "gifts", "WDG-AAAA-BBBB")));
    await assertFails(setDoc(doc(anon("bob"), "gifts", "WDG-CCCC-DDDD"), { fromUid: "bob", status: "waiting" }));
    await assertSucceeds(getDoc(doc(admin(), "gifts", "WDG-AAAA-BBBB")));
    await assertFails(updateDoc(doc(admin(), "gifts", "WDG-AAAA-BBBB"), { status: "accepted" }));
    // Serial counters: server only.
    await assertFails(getDoc(doc(anon("alice"), "serialCounters", "2026-BK")));
    await assertFails(setDoc(doc(admin(), "serialCounters", "2026-BK"), { last: 0 }));
  });
  it("keeps a customer's collection private and server-written", async () => {
    await seed((db) => setDoc(doc(db, "collections", "c1"), { ownerUid: "alice", serial: "WDS-1" }));
    await assertSucceeds(getDoc(doc(anon("alice"), "collections", "c1")));
    await assertFails(getDoc(doc(anon("bob"), "collections", "c1")));
    await assertFails(setDoc(doc(anon("alice"), "collections", "c2"), { ownerUid: "alice", serial: "WDS-2" }));
  });
});

describe("diagnostics and feedback are never collected", () => {
  const report = (uid: string) => ({
    schemaVersion: 1, ownerUid: uid, consent: "manual", category: "performance", severity: "low",
    appVersion: "0.3.5", build: 16, platform: "android", message: "Slow on Home", status: "new", createdAt: serverTimestamp(),
  });
  it("refuses a diagnostics report from any client, even a well-formed consented one", async () => {
    await assertFails(setDoc(doc(anon("alice"), "diagnostics", "r1"), report("alice")));
    await assertFails(setDoc(doc(admin(), "diagnostics", "r2"), report("owner-1")));
  });
  it("refuses feedback from any client", async () => {
    await assertFails(setDoc(doc(anon("alice"), "feedback", "f1"), { ownerUid: "alice", kind: "bug", message: "x", createdAt: serverTimestamp() }));
  });
  it("lets only staff read, tidy and delete anything stored earlier", async () => {
    await seed(async (db) => {
      await setDoc(doc(db, "diagnostics", "old"), { ...report("alice"), createdAt: Timestamp.now() });
      await setDoc(doc(db, "feedback", "oldf"), { ownerUid: "alice", kind: "bug", message: "x", createdAt: Timestamp.now() });
    });
    await assertFails(getDoc(doc(anon("alice"), "diagnostics", "old")));
    await assertFails(getDoc(doc(anon("alice"), "feedback", "oldf")));
    await assertSucceeds(getDoc(doc(admin(), "diagnostics", "old")));
    await assertSucceeds(updateDoc(doc(admin(), "diagnostics", "old"), { status: "confirmed" }));
    await assertFails(updateDoc(doc(admin(), "diagnostics", "old"), { message: "edited" }));
    await assertSucceeds(deleteDoc(doc(admin(), "diagnostics", "old")));
    await assertSucceeds(deleteDoc(doc(admin(), "feedback", "oldf")));
  });
});

describe("support: only what a customer typed, written by the server", () => {
  const seedTicket = () => seed(async (db) => {
    await setDoc(doc(db, "supportTickets", "t1"), { ownerUid: "alice", kind: "bug", subject: "Crash", status: "open", createdAt: Timestamp.now(), updatedAt: Timestamp.now() });
    await setDoc(doc(db, "supportTickets", "t1", "messages", "m1"), { author: "customer", text: "Hello", at: Timestamp.now() });
  });
  it("lets a customer read only their own conversation", async () => {
    await seedTicket();
    await assertSucceeds(getDoc(doc(anon("alice"), "supportTickets", "t1")));
    await assertSucceeds(getDoc(doc(anon("alice"), "supportTickets", "t1", "messages", "m1")));
    await assertFails(getDoc(doc(anon("bob"), "supportTickets", "t1")));
    await assertFails(getDoc(doc(anon("bob"), "supportTickets", "t1", "messages", "m1")));
  });
  it("refuses any customer write: tickets and messages only come through the server", async () => {
    await seedTicket();
    const alice = anon("alice");
    await assertFails(setDoc(doc(alice, "supportTickets", "t9"), { ownerUid: "alice", kind: "bug", subject: "x", status: "open", createdAt: serverTimestamp(), updatedAt: serverTimestamp() }));
    await assertFails(setDoc(doc(alice, "supportTickets", "t1", "messages", "m9"), { author: "customer", text: "Hi", at: serverTimestamp() }));
    await assertFails(updateDoc(doc(alice, "supportTickets", "t1"), { status: "closed" }));
    await assertFails(deleteDoc(doc(alice, "supportTickets", "t1")));
  });
  it("lets staff reply as staff only, with a bounded message, and close or reopen", async () => {
    await seedTicket();
    const staff = admin();
    await assertSucceeds(setDoc(doc(staff, "supportTickets", "t1", "messages", "s1"), { author: "staff", text: "Reply", at: serverTimestamp() }));
    await assertFails(setDoc(doc(staff, "supportTickets", "t1", "messages", "s2"), { author: "customer", text: "Faking the customer", at: serverTimestamp() }));
    await assertFails(setDoc(doc(staff, "supportTickets", "t1", "messages", "s3"), { author: "staff", text: "", at: serverTimestamp() }));
    await assertFails(setDoc(doc(staff, "supportTickets", "t1", "messages", "s4"), { author: "staff", text: "x".repeat(2001), at: serverTimestamp() }));
    await assertFails(setDoc(doc(staff, "supportTickets", "t1", "messages", "s5"), { author: "staff", text: "Hi", at: serverTimestamp(), deviceModel: "x" }));
    await assertSucceeds(updateDoc(doc(staff, "supportTickets", "t1"), { status: "closed", closedAt: serverTimestamp(), updatedAt: serverTimestamp() }));
    await assertFails(updateDoc(doc(staff, "supportTickets", "t1"), { ownerUid: "mallory", updatedAt: serverTimestamp() }));
  });
});

describe("remote config, release notice, labs and stats", () => {
  it("lets staff set only the named switches, in a bounded shape; everyone reads them", async () => {
    const staff = admin();
    await assertSucceeds(setDoc(doc(staff, "featureFlags", "maintenanceMode"), { enabled: true, text: "Back soon", updatedAt: serverTimestamp() }));
    await assertSucceeds(setDoc(doc(staff, "featureFlags", "minVersion"), { enabled: true, value: 16, updatedAt: serverTimestamp() }));
    await assertFails(setDoc(doc(staff, "featureFlags", "madeUp"), { enabled: true, updatedAt: serverTimestamp() }));
    await assertFails(setDoc(doc(staff, "featureFlags", "notice"), { enabled: true, text: "x".repeat(301), updatedAt: serverTimestamp() }));
    await assertFails(setDoc(doc(staff, "featureFlags", "notice"), { enabled: true, secret: "x", updatedAt: serverTimestamp() }));
    await assertFails(setDoc(doc(anon("alice"), "featureFlags", "notice"), { enabled: true, updatedAt: serverTimestamp() }));
    await assertSucceeds(getDoc(doc(nobody(), "featureFlags", "maintenanceMode")));
  });
  it("lets staff announce a version and everyone read it", async () => {
    const note = { versionName: "0.4.0", versionCode: 17, notes: "New things", minVersionCode: 0, publishedAt: serverTimestamp() };
    await assertSucceeds(setDoc(doc(admin(), "appReleases", "customer"), note));
    await assertFails(setDoc(doc(admin(), "appReleases", "other"), note));
    await assertFails(setDoc(doc(admin(), "appReleases", "customer"), { ...note, versionCode: -1 }));
    await assertFails(setDoc(doc(anon("alice"), "appReleases", "customer"), note));
    await assertSucceeds(getDoc(doc(nobody(), "appReleases", "customer")));
  });
  it("shows customers only published Labs projects, and only staff write them", async () => {
    const project = (published: boolean) => ({ title: "Walnut", summary: "Testing", details: "Details", status: "Testing", sortOrder: 1, published, updatedAt: serverTimestamp() });
    await assertSucceeds(setDoc(doc(admin(), "labsProjects", "p1"), project(true)));
    await assertSucceeds(setDoc(doc(admin(), "labsProjects", "p2"), project(false)));
    await assertFails(setDoc(doc(admin(), "labsProjects", "p3"), { ...project(true), status: "Done" }));
    await assertFails(setDoc(doc(anon("alice"), "labsProjects", "p4"), project(true)));
    await assertSucceeds(getDoc(doc(nobody(), "labsProjects", "p1")));
    await assertFails(getDoc(doc(nobody(), "labsProjects", "p2")));
    await assertSucceeds(getDoc(doc(admin(), "labsProjects", "p2")));
    await assertSucceeds(getDocs(query(collection(nobody(), "labsProjects"), where("published", "==", true))));
  });
  it("keeps the stats for staff to read and nobody to write", async () => {
    await seed((db) => setDoc(doc(db, "adminStats", "latest"), { counts: { ordersTotal: 3 }, at: Timestamp.now() }));
    await assertSucceeds(getDoc(doc(admin(), "adminStats", "latest")));
    await assertFails(getDoc(doc(anon("alice"), "adminStats", "latest")));
    await assertFails(setDoc(doc(admin(), "adminStats", "latest"), { counts: {} }));
  });
});

describe("poll voting", () => {
  beforeEach(async () => {
    await seed((db) => setDoc(doc(db, "polls", "wood"), { closesAt: Timestamp.fromMillis(Date.now() + 3_600_000), options: ["oak", "ash"] }));
    await seed((db) => setDoc(doc(db, "polls", "old"), { closesAt: Timestamp.fromMillis(Date.now() - 3_600_000), options: ["oak", "ash"] }));
  });
  it("allows one vote per customer per poll and refuses a second", async () => {
    const db = anon("alice");
    await assertSucceeds(setDoc(doc(db, "pollVotes", "wood_alice"), { pollId: "wood", option: "oak", createdAt: serverTimestamp() }));
    await assertFails(setDoc(doc(db, "pollVotes", "wood_alice"), { pollId: "wood", option: "ash", createdAt: serverTimestamp() }));
    await assertFails(updateDoc(doc(db, "pollVotes", "wood_alice"), { option: "ash" }));
    await assertFails(deleteDoc(doc(db, "pollVotes", "wood_alice")));
  });
  it("refuses a vote under someone else's id, or on a closed poll", async () => {
    await assertFails(setDoc(doc(anon("mallory"), "pollVotes", "wood_alice"), { pollId: "wood", option: "oak", createdAt: serverTimestamp() }));
    await assertFails(setDoc(doc(anon("alice"), "pollVotes", "old_alice"), { pollId: "old", option: "oak", createdAt: serverTimestamp() }));
  });
  it("keeps individual votes private", async () => {
    await seed((db) => setDoc(doc(db, "pollVotes", "wood_alice"), { pollId: "wood", option: "oak", createdAt: Timestamp.now() }));
    await assertSucceeds(getDoc(doc(anon("alice"), "pollVotes", "wood_alice")));
    await assertFails(getDoc(doc(anon("bob"), "pollVotes", "wood_alice")));
    await assertFails(getDoc(doc(admin(), "pollVotes", "wood_alice")));
  });
});

describe("audit logs and flags", () => {
  it("are created by staff only (as themselves) and never edited or removed", async () => {
    await seed((db) => setDoc(doc(db, "adminAuditLogs", "l1"), { action: "approve", by: "owner-1", at: Timestamp.now() }));
    await assertFails(getDoc(doc(anon("alice"), "adminAuditLogs", "l1")));
    await assertSucceeds(getDoc(doc(admin(), "adminAuditLogs", "l1")));
    await assertSucceeds(setDoc(doc(admin(), "adminAuditLogs", "l2"), { action: "x", by: "owner-1", at: serverTimestamp() }));
    await assertFails(setDoc(doc(admin(), "adminAuditLogs", "l3"), { action: "x", by: "someone-else", at: serverTimestamp() }));
    await assertFails(setDoc(doc(anon("alice"), "adminAuditLogs", "l4"), { action: "x", by: "alice", at: serverTimestamp() }));
    await assertFails(updateDoc(doc(admin(), "adminAuditLogs", "l1"), { action: "edited" }));
    await assertFails(deleteDoc(doc(admin(), "adminAuditLogs", "l1")));
  });
  it("lets everyone read feature flags but only staff change them", async () => {
    await seed((db) => setDoc(doc(db, "featureFlags", "phoneAuth"), { enabled: false }));
    await assertSucceeds(getDoc(doc(nobody(), "featureFlags", "phoneAuth")));
    await assertFails(updateDoc(doc(anon("alice"), "featureFlags", "phoneAuth"), { enabled: true, updatedAt: serverTimestamp() }));
    await assertSucceeds(updateDoc(doc(admin(), "featureFlags", "phoneAuth"), { enabled: true, updatedAt: serverTimestamp() }));
  });
});

describe("poll tallies, redeem counters and push tokens", () => {
  it("keeps tallies for staff only and nobody writes them from a client", async () => {
    await seed(async (db) => { await setDoc(doc(db, "pollTallies/p1"), { counts: { a: 1 }, total: 1 }); });
    await assertSucceeds(getDoc(doc(admin(), "pollTallies/p1")));
    await assertFails(getDoc(doc(anon("alice"), "pollTallies/p1")));
    await assertFails(setDoc(doc(admin(), "pollTallies/p1"), { total: 99 }));
    await assertFails(setDoc(doc(anon("alice"), "pollTallies/p1"), { total: 99 }));
  });
  it("never lets a client touch the redeem-attempt counter", async () => {
    await assertFails(setDoc(doc(anon("alice"), "redeemAttempts/alice"), { count: 0 }));
    await assertFails(getDoc(doc(anon("alice"), "redeemAttempts/alice")));
  });
  it("lets a customer store, replace and remove only their own push token, and nobody read it", async () => {
    const alice = anon("alice");
    await assertSucceeds(setDoc(doc(alice, "pushTokens/alice"), { token: "t1", updatedAt: serverTimestamp() }));
    await assertSucceeds(setDoc(doc(alice, "pushTokens/alice"), { token: "t2", updatedAt: serverTimestamp() }));
    await assertFails(getDoc(doc(alice, "pushTokens/alice")));
    await assertFails(getDoc(doc(admin(), "pushTokens/alice")));
    await assertFails(setDoc(doc(anon("bob"), "pushTokens/alice"), { token: "evil", updatedAt: serverTimestamp() }));
    await assertFails(setDoc(doc(alice, "pushTokens/alice"), { token: "t3", updatedAt: serverTimestamp(), role: "admin" }));
    await assertSucceeds(deleteDoc(doc(alice, "pushTokens/alice")));
  });
});
