import { beforeAll, beforeEach, describe, expect, it } from "vitest";
import { initializeApp as initAdmin } from "firebase-admin/app";
import { getAuth as adminAuth } from "firebase-admin/auth";
import { getFirestore as adminFirestore, Timestamp } from "firebase-admin/firestore";
import { deleteApp, initializeApp, type FirebaseApp } from "firebase/app";
import { connectAuthEmulator, getAuth, signInWithCustomToken } from "firebase/auth";
import { connectFunctionsEmulator, getFunctions, httpsCallable } from "firebase/functions";

// These run against the real functions in the Auth, Firestore and Functions emulators (no cloud).
process.env.FIREBASE_AUTH_EMULATOR_HOST ??= "127.0.0.1:9099";
process.env.FIRESTORE_EMULATOR_HOST ??= "127.0.0.1:8080";
const PROJECT = "demo-woodimension";
initAdmin({ projectId: PROJECT });
const db = adminFirestore();
const REF = "WDO-AB12-CD34";
let counter = 0;

async function clientFor(uid: string, claims: Record<string, unknown> = {}) {
  const token = await adminAuth().createCustomToken(uid, claims);
  const app: FirebaseApp = initializeApp({ projectId: PROJECT, apiKey: "fake", authDomain: "localhost" }, `client-${counter++}`);
  const auth = getAuth(app);
  connectAuthEmulator(auth, "http://127.0.0.1:9099", { disableWarnings: true });
  await signInWithCustomToken(auth, token);
  const fns = getFunctions(app, "europe-west1");
  connectFunctionsEmulator(fns, "127.0.0.1", 5001);
  return {
    call: (name: string, data: unknown) => httpsCallable(fns, name)(data),
    close: () => deleteApp(app),
  };
}

async function seedOrder(status: string, owner = "alice") {
  await db.collection("orders").doc(REF).set({
    schemaVersion: 1, reference: REF, ownerUid: owner, status, productId: "keychain",
    design: { name: "Tag" }, createdAt: Timestamp.now(), updatedAt: Timestamp.now(),
  });
}
async function clearAll() {
  for (const c of ["orders", "orderEvents", "orderNotes", "adminAuditLogs", "redemptionCodes", "collections", "redeemAttempts", "polls", "pollVotes", "pollTallies", "supportTickets", "supportLimits", "adminStats", "gifts", "serialCounters"]) {
    const snap = await db.collection(c).get();
    await Promise.all(snap.docs.map((d) => d.ref.delete()));
  }
}
const failsWith = async (p: Promise<unknown>, code: string) => {
  await expect(p).rejects.toMatchObject({ code: `functions/${code}` });
};

beforeAll(async () => { await clearAll(); });
beforeEach(async () => { await clearAll(); });

describe("adminSetOrderStatus", () => {
  it("refuses signed-in customers, even if their request says they are staff", async () => {
    await seedOrder("submitted");
    const alice = await clientFor("alice");
    await failsWith(alice.call("adminSetOrderStatus", { orderId: REF, to: "under_review", admin: true, role: "admin" }), "permission-denied");
    expect((await db.collection("orders").doc(REF).get()).get("status")).toBe("submitted");
    await alice.close();
  });

  it("lets staff review, then approve with a price, writing the order, a customer event and an audit log", async () => {
    await seedOrder("submitted");
    const staff = await clientFor("owner-1", { admin: true });
    await staff.call("adminSetOrderStatus", { orderId: REF, to: "under_review", internalNote: "Check the grain", customerMessage: "We're looking at it." });
    await staff.call("adminSetOrderStatus", { orderId: REF, to: "approved", priceCents: 650, currency: "EUR", estimatedDate: "2026-12-12" });
    const order = (await db.collection("orders").doc(REF).get()).data()!;
    expect(order).toMatchObject({ status: "approved", priceCents: 650, currency: "EUR", estimatedCollection: "2026-12-12", updatedBy: "owner-1" });

    const events = (await db.collection("orderEvents").get()).docs.map((d) => d.data());
    expect(events).toHaveLength(2);
    expect(events.every((e) => e.ownerUid === "alice" && e.visibility === "customer")).toBe(true);
    const notes = (await db.collection("orderNotes").get()).docs.map((d) => d.data());
    expect(notes).toHaveLength(1);
    expect(notes[0]).toMatchObject({ text: "Check the grain", by: "owner-1" });
    const audit = (await db.collection("adminAuditLogs").get()).docs.map((d) => d.data());
    expect(audit.map((a) => `${a.from}>${a.to}`).sort()).toEqual(["submitted>under_review", "under_review>approved"]);
    await staff.close();
  });

  it("validates transitions and required details on the server", async () => {
    await seedOrder("submitted");
    const staff = await clientFor("owner-1", { admin: true });
    await failsWith(staff.call("adminSetOrderStatus", { orderId: REF, to: "approved", priceCents: 500, currency: "EUR" }), "failed-precondition"); // skips review
    await failsWith(staff.call("adminSetOrderStatus", { orderId: REF, to: "nonsense" }), "invalid-argument");
    await failsWith(staff.call("adminSetOrderStatus", { orderId: "not-a-ref", to: "under_review" }), "invalid-argument");
    await staff.call("adminSetOrderStatus", { orderId: REF, to: "under_review" });
    await failsWith(staff.call("adminSetOrderStatus", { orderId: REF, to: "approved" }), "invalid-argument"); // no price
    await failsWith(staff.call("adminSetOrderStatus", { orderId: REF, to: "declined" }), "invalid-argument"); // no message
    await staff.call("adminSetOrderStatus", { orderId: REF, to: "declined", customerMessage: "Too detailed to engrave." });
    await failsWith(staff.call("adminSetOrderStatus", { orderId: REF, to: "under_review" }), "failed-precondition"); // ended
    await failsWith(staff.call("adminSetOrderStatus", { orderId: "WDO-ZZZZ-ZZZZ", to: "under_review" }), "not-found");
    await staff.close();
  });

  it("refuses signed-out callers", async () => {
    await seedOrder("submitted");
    const app = initializeApp({ projectId: PROJECT, apiKey: "fake" }, `anon-${counter++}`);
    const fns = getFunctions(app, "europe-west1");
    connectFunctionsEmulator(fns, "127.0.0.1", 5001);
    await failsWith(httpsCallable(fns, "adminSetOrderStatus")({ orderId: REF, to: "under_review" }), "unauthenticated");
    await deleteApp(app);
  });
});

describe("pickup handover", () => {
  it("gives an order a pickup secret when it becomes ready, and won't mark it collected directly", async () => {
    await seedOrder("quality_inspection");
    const staff = await clientFor("staff1", { admin: true });
    await staff.call("adminSetOrderStatus", { orderId: REF, to: "ready_for_collection" });
    const secret = (await db.collection("orders").doc(REF).get()).get("pickupSecret");
    expect(secret).toMatch(/^[ABCDEFGHJKLMNPQRSTUVWXYZ23456789]{8}$/);
    await failsWith(staff.call("adminSetOrderStatus", { orderId: REF, to: "collected" }), "failed-precondition");
    await staff.close();
  });

  it("hands over with the right code, once, and records it", async () => {
    await seedOrder("ready_for_collection");
    await db.collection("orders").doc(REF).update({ pickupSecret: "K7P2M9QX" });
    const staff = await clientFor("staff1", { admin: true });
    await failsWith(staff.call("adminConfirmHandover", { orderId: REF, secret: "AAAAAAAA" }), "permission-denied");
    expect((await db.collection("orders").doc(REF).get()).get("status")).toBe("ready_for_collection");
    await staff.call("adminConfirmHandover", { orderId: REF, secret: "K7P2M9QX" });
    const order = (await db.collection("orders").doc(REF).get()).data()!;
    expect(order.status).toBe("collected");
    expect(order.handover).toBe("code");
    expect(order.pickupSecret).toBeUndefined();
    const events = await db.collection("orderEvents").where("orderId", "==", REF).get();
    expect(events.docs.map((d) => d.get("status"))).toContain("collected");
    const audit = await db.collection("adminAuditLogs").where("action", "==", "order.handover").get();
    expect(audit.size).toBe(1);
    await failsWith(staff.call("adminConfirmHandover", { orderId: REF, secret: "K7P2M9QX" }), "failed-precondition");
    await staff.close();
  });

  it("needs an explicit confirmation to hand over without a code, and only for ready orders", async () => {
    await seedOrder("engraving");
    const staff = await clientFor("staff1", { admin: true });
    await failsWith(staff.call("adminConfirmHandover", { orderId: REF, withoutCode: true }), "failed-precondition");
    await seedOrder("ready_for_collection");
    await failsWith(staff.call("adminConfirmHandover", { orderId: REF }), "invalid-argument");
    await staff.call("adminConfirmHandover", { orderId: REF, withoutCode: true });
    expect((await db.collection("orders").doc(REF).get()).get("handover")).toBe("checked_without_code");
    await staff.close();
  });

  it("is staff only", async () => {
    await seedOrder("ready_for_collection");
    const alice = await clientFor("alice");
    await failsWith(alice.call("adminConfirmHandover", { orderId: REF, withoutCode: true }), "permission-denied");
    await alice.close();
  });
});

describe("customerCancelOrder", () => {
  it("lets the owner cancel before approval and records it", async () => {
    await seedOrder("under_review");
    const alice = await clientFor("alice");
    await alice.call("customerCancelOrder", { orderId: REF });
    expect((await db.collection("orders").doc(REF).get()).get("status")).toBe("cancelled");
    expect((await db.collection("orderEvents").get()).size).toBe(1);
    await alice.close();
  });
  it("refuses once approved, and answers 'not found' for someone else's order", async () => {
    await seedOrder("approved");
    const alice = await clientFor("alice");
    const bob = await clientFor("bob");
    await failsWith(alice.call("customerCancelOrder", { orderId: REF }), "failed-precondition");
    await failsWith(bob.call("customerCancelOrder", { orderId: REF }), "not-found");
    await failsWith(bob.call("customerCancelOrder", { orderId: "WDO-ZZZZ-ZZZZ" }), "not-found");
    expect((await db.collection("orders").doc(REF).get()).get("status")).toBe("approved");
    await alice.close(); await bob.close();
  });
});

describe("submitOrder", () => {
  const design = (text = "MIKE") => ({ reference: "WDD-1", name: "My tag", product: "keychain", engraving: { text } });
  const request = (over: Record<string, unknown> = {}) => ({
    clientRequestId: `req-${Math.random().toString(36).slice(2)}-${Date.now()}`, productId: "keychain",
    productName: "Keychain: My tag", design: design(), instructions: "Centre it.", ...over,
  });

  it("creates the order on the server: its own reference, the caller as owner, first status and a timeline entry", async () => {
    const alice = await clientFor("alice");
    const res = (await alice.call("submitOrder", request())).data as { reference: string; alreadyReceived: boolean };
    expect(res.reference).toMatch(/^WDO-[A-HJ-NP-Z2-9]{4}-[A-HJ-NP-Z2-9]{4}$/);
    expect(res.alreadyReceived).toBe(false);
    const order = (await db.collection("orders").doc(res.reference).get()).data()!;
    expect(order).toMatchObject({ ownerUid: "alice", status: "submitted", productId: "keychain", schemaVersion: 1 });
    expect(order.priceCents).toBeUndefined();
    const events = (await db.collection("orderEvents").where("orderId", "==", res.reference).get()).docs.map((d) => d.data());
    expect(events).toHaveLength(1);
    expect(events[0]).toMatchObject({ ownerUid: "alice", visibility: "customer", status: "submitted" });
    await alice.close();
  });

  it("is safe to retry: the same request id returns the same order, not a duplicate", async () => {
    const alice = await clientFor("alice");
    const body = request();
    const first = (await alice.call("submitOrder", body)).data as { reference: string };
    const second = (await alice.call("submitOrder", body)).data as { reference: string; alreadyReceived: boolean };
    expect(second.reference).toBe(first.reference);
    expect(second.alreadyReceived).toBe(true);
    expect((await db.collection("orders").where("ownerUid", "==", "alice").get()).size).toBe(1);
    await alice.close();
  });

  it("validates the request", async () => {
    const alice = await clientFor("alice");
    await failsWith(alice.call("submitOrder", request({ clientRequestId: "short" })), "invalid-argument");
    await failsWith(alice.call("submitOrder", request({ productId: "" })), "invalid-argument");
    await failsWith(alice.call("submitOrder", request({ instructions: "x".repeat(301) })), "invalid-argument");
    await failsWith(alice.call("submitOrder", request({ design: design("   ") })), "invalid-argument");
    await failsWith(alice.call("submitOrder", request({ design: { name: "x".repeat(61), engraving: { text: "HI" } } })), "invalid-argument");
    await failsWith(alice.call("submitOrder", request({ design: { name: "tag", engraving: { text: "x".repeat(5000) } } })), "invalid-argument");
    expect((await db.collection("orders").get()).size).toBe(0);
    await alice.close();
  });

  it("accepts a design with the customer's photo instead of text (front, or a keychain's back)", async () => {
    const alice = await clientFor("alice");
    await alice.call("submitOrder", request({ design: { name: "Cat", product: "name_stand", engraving: { text: "", photo: "m" } } }));
    await alice.call("submitOrder", request({ design: { name: "Tag", engraving: { text: "" }, back: { content: "photo", logoSide: "left" } } }));
    // Neither text nor a photo: still refused.
    await failsWith(alice.call("submitOrder", request({ design: { name: "Empty", engraving: { text: "" }, back: { content: "text" } } })), "invalid-argument");
    expect((await db.collection("orders").where("ownerUid", "==", "alice").get()).size).toBe(2);
    await alice.close();
  });

  it("takes a basket: several pieces in one request, each checked like a design", async () => {
    const alice = await clientFor("alice");
    const piece = (text: string, quantity = 1) => ({ productId: "keychain", productName: `Keychain: ${text}`, design: design(text), quantity });
    const res = (await alice.call("submitOrder", request({ items: [piece("ANN"), piece("TOM", 4), { ...piece(""), design: { name: "Cat", engraving: { text: "", photo: "m" } } }] }))).data as { reference: string };
    const order = (await db.collection("orders").doc(res.reference).get()).data()!;
    expect(order.items).toHaveLength(3);
    expect(order.items[1]).toMatchObject({ productId: "keychain", quantity: 4 });
    expect(order.design).toMatchObject({ engraving: { text: "MIKE" } }); // the first piece, kept for older apps
    await failsWith(alice.call("submitOrder", request({ items: [] })), "invalid-argument");
    await failsWith(alice.call("submitOrder", request({ items: Array.from({ length: 11 }, () => piece("A")) })), "invalid-argument");
    await failsWith(alice.call("submitOrder", request({ items: [piece("A", 0)] })), "invalid-argument");
    await failsWith(alice.call("submitOrder", request({ items: [piece("A", 21)] })), "invalid-argument");
    await failsWith(alice.call("submitOrder", request({ items: [{ ...piece("A"), photoData: "x" }] })), "invalid-argument");
    await failsWith(alice.call("submitOrder", request({ items: [piece("   ")] })), "invalid-argument");
    await alice.close();
  });

  it("limits how many a customer can send in an hour, per customer", async () => {
    const alice = await clientFor("alice");
    const bob = await clientFor("bob");
    for (let i = 0; i < 5; i++) await alice.call("submitOrder", request());
    await failsWith(alice.call("submitOrder", request()), "resource-exhausted");
    await bob.call("submitOrder", request()); // someone else is unaffected
    await alice.close(); await bob.close();
  });

  it("refuses signed-out callers and can't be used to create orders for someone else", async () => {
    const app = initializeApp({ projectId: PROJECT, apiKey: "fake" }, `anon-submit-${counter++}`);
    const fns = getFunctions(app, "europe-west1");
    connectFunctionsEmulator(fns, "127.0.0.1", 5001);
    await failsWith(httpsCallable(fns, "submitOrder")(request()), "unauthenticated");
    await deleteApp(app);
    const mallory = await clientFor("mallory");
    const res = (await mallory.call("submitOrder", request({ ownerUid: "alice" }))).data as { reference: string };
    expect((await db.collection("orders").doc(res.reference).get()).get("ownerUid")).toBe("mallory");
    await mallory.close();
  });
});

describe("registration codes", () => {
  it("lets only staff make codes, stores hashes, and returns the plain codes once", async () => {
    const alice = await clientFor("alice");
    await failsWith(alice.call("adminCreateCodes", { categoryId: "bookmark", count: 2 }), "permission-denied");
    const owner = await clientFor("owner", { admin: true });
    const res = (await owner.call("adminCreateCodes", { categoryId: "bookmark", count: 3, productName: "Oak bookmark", batch: "Dec fair" })).data as { codes: string[] };
    expect(res.codes).toHaveLength(3);
    for (const code of res.codes) expect(code).toMatch(/^WD-BK-[A-Z2-9]{4}$/);
    const stored = await db.collection("redemptionCodes").get();
    expect(stored.size).toBe(3);
    expect(JSON.stringify(stored.docs.map((d) => d.data()))).not.toContain(res.codes[0]);
    await failsWith(owner.call("adminCreateCodes", { categoryId: "bookmark", count: 0 }), "invalid-argument");
    await failsWith(owner.call("adminCreateCodes", { categoryId: "sofa", count: 1 }), "invalid-argument");
    await alice.close(); await owner.close();
  });

  it("claims a code once: the same customer can ask again, anyone else is told it's taken", async () => {
    const owner = await clientFor("owner", { admin: true });
    const { codes } = (await owner.call("adminCreateCodes", { categoryId: "keychain", count: 1, productName: "Oak keychain" })).data as { codes: string[] };
    const alice = await clientFor("alice");
    const bob = await clientFor("bob");
    const typed = codes[0].toLowerCase().replace(/-/g, " ");
    expect((await alice.call("redeemCode", { code: typed })).data).toMatchObject({ status: "valid", categoryId: "keychain", productName: "Oak keychain", alreadyYours: false });
    expect((await alice.call("redeemCode", { code: codes[0] })).data).toMatchObject({ status: "valid", alreadyYours: true });
    expect((await bob.call("redeemCode", { code: codes[0] })).data).toEqual({ status: "claimed_elsewhere" });
    const owned = await db.collection("collections").where("ownerUid", "==", "alice").get();
    expect(owned.size).toBe(1);
    expect((await db.collection("collections").where("ownerUid", "==", "bob").get()).size).toBe(0);
    await alice.close(); await bob.close(); await owner.close();
  });

  it("says unknown for a made-up code, and stops guessing after 10 tries an hour", async () => {
    const mallory = await clientFor("mallory");
    expect((await mallory.call("redeemCode", { code: "WD-BK-AAAA" })).data).toEqual({ status: "unknown" });
    expect((await mallory.call("redeemCode", { code: "garbage" })).data).toEqual({ status: "unknown" });
    for (let i = 0; i < 8; i++) await mallory.call("redeemCode", { code: "WD-BK-AAAA" });
    await failsWith(mallory.call("redeemCode", { code: "WD-BK-AAAB" }), "resource-exhausted");
    await mallory.close();
  });

  it("gives every code a public serial number, in order, and returns it when the piece is registered", async () => {
    const owner = await clientFor("owner", { admin: true });
    const year = new Date().getUTCFullYear();
    const first = (await owner.call("adminCreateCodes", { categoryId: "bookmark", count: 2 })).data as { codes: string[]; serials: string[] };
    expect(first.serials).toEqual([`WDS-${year}-BK-00001`, `WDS-${year}-BK-00002`]);
    const second = (await owner.call("adminCreateCodes", { categoryId: "bookmark", count: 1 })).data as { serials: string[] };
    expect(second.serials).toEqual([`WDS-${year}-BK-00003`]);
    const other = (await owner.call("adminCreateCodes", { categoryId: "coaster", count: 1 })).data as { serials: string[] };
    expect(other.serials).toEqual([`WDS-${year}-CO-00001`]);
    const alice = await clientFor("alice");
    expect((await alice.call("redeemCode", { code: first.codes[1] })).data).toMatchObject({ status: "valid", serial: `WDS-${year}-BK-00002` });
    // Asking again gives the same serial.
    expect((await alice.call("redeemCode", { code: first.codes[1] })).data).toMatchObject({ alreadyYours: true, serial: `WDS-${year}-BK-00002` });
    await alice.close(); await owner.close();
  });

  it("gives a serial to a code made before serials existed, once, when it's registered", async () => {
    const { hashCode } = await import("../functions/lib/codes.js");
    await db.collection("redemptionCodes").doc(hashCode("WD-KC-OLD2")).set({ categoryId: "keychain", productName: "Old tag", woodId: "birch", redeemedBy: null, redeemedAt: null, createdAt: Timestamp.now() });
    const alice = await clientFor("alice");
    const got = (await alice.call("redeemCode", { code: "WD-KC-OLD2" })).data as { serial: string };
    expect(got.serial).toMatch(/^WDS-\d{4}-KC-\d{5}$/);
    expect(((await alice.call("redeemCode", { code: "WD-KC-OLD2" })).data as { serial: string }).serial).toBe(got.serial);
    await alice.close();
  });

  it("needs a signed-in customer", async () => {
    const app = initializeApp({ projectId: PROJECT, apiKey: "fake" }, `anon-${counter++}`);
    const fns = getFunctions(app, "europe-west1");
    connectFunctionsEmulator(fns, "127.0.0.1", 5001);
    await failsWith(httpsCallable(fns, "redeemCode")({ code: "WD-BK-AAAA" }), "unauthenticated");
    await deleteApp(app);
  });
});

describe("gifts", () => {
  async function ownedCode(uid: string) {
    const owner = await clientFor("owner-1", { admin: true });
    const { codes } = (await owner.call("adminCreateCodes", { categoryId: "coaster", count: 1, productName: "Oak coaster" })).data as { codes: string[] };
    await owner.close();
    const c = await clientFor(uid);
    await c.call("redeemCode", { code: codes[0] });
    return { code: codes[0], client: c };
  }

  it("moves a piece to the person who enters the gift code, with a new code, and retires the giver's code", async () => {
    const { code, client: alice } = await ownedCode("alice");
    const offer = (await alice.call("offerGift", { code })).data as { giftCode: string; expiresAt: string };
    expect(offer.giftCode).toMatch(/^WDG-[A-HJ-NP-Z2-9]{4}-[A-HJ-NP-Z2-9]{4}$/);
    // Asking again gives the same open code.
    expect(((await alice.call("offerGift", { code })).data as { giftCode: string }).giftCode).toBe(offer.giftCode);
    expect((await alice.call("giftStatus", { giftCode: offer.giftCode })).data).toEqual({ status: "waiting" });

    const bob = await clientFor("bob");
    const got = (await bob.call("receiveGift", { giftCode: offer.giftCode.toLowerCase() })).data as Record<string, unknown>;
    expect(got).toMatchObject({ status: "valid", categoryId: "coaster", productName: "Oak coaster" });
    expect(got.code).toMatch(/^WD-CO-[A-Z0-9]{4}$/);
    expect(got.code).not.toBe(code);
    // The piece keeps its public serial when it changes hands.
    expect(got.serial).toMatch(/^WDS-\d{4}-CO-00001$/);
    expect((await alice.call("giftStatus", { giftCode: offer.giftCode })).data).toEqual({ status: "accepted" });

    // Collections moved; the old code is dead for everyone, the new one is Bob's.
    const owners = (await db.collection("collections").get()).docs.map((d) => d.get("ownerUid"));
    expect(owners).toEqual(["bob"]);
    expect((await alice.call("redeemCode", { code })).data).toEqual({ status: "claimed_elsewhere" });
    expect((await bob.call("redeemCode", { code: got.code })).data).toMatchObject({ status: "valid", alreadyYours: true });
    // The gift can't be used twice.
    const carol = await clientFor("carol");
    expect((await carol.call("receiveGift", { giftCode: offer.giftCode })).data).toEqual({ status: "accepted" });
    await alice.close(); await bob.close(); await carol.close();
  }, 30_000);

  it("only the owner can give a piece, and nobody can receive their own gift", async () => {
    const { code, client: alice } = await ownedCode("alice");
    const mallory = await clientFor("mallory");
    await failsWith(mallory.call("offerGift", { code }), "permission-denied");
    await failsWith(mallory.call("offerGift", { code: "WD-CO-AAAA" }), "permission-denied");
    const { giftCode } = (await alice.call("offerGift", { code })).data as { giftCode: string };
    expect((await alice.call("receiveGift", { giftCode })).data).toEqual({ status: "own_gift" });
    await failsWith(mallory.call("giftStatus", { giftCode }), "not-found");
    await failsWith(mallory.call("cancelGift", { giftCode }), "not-found");
    expect((await mallory.call("receiveGift", { giftCode: "WDG-AAAA-BBBB" })).data).toEqual({ status: "unknown" });
    await alice.close(); await mallory.close();
  });

  it("a cancelled or expired gift can't be received, and the piece stays put", async () => {
    const { code, client: alice } = await ownedCode("alice");
    const { giftCode } = (await alice.call("offerGift", { code })).data as { giftCode: string };
    expect((await alice.call("cancelGift", { giftCode })).data).toEqual({ status: "cancelled" });
    const bob = await clientFor("bob");
    expect((await bob.call("receiveGift", { giftCode })).data).toEqual({ status: "cancelled" });

    const second = ((await alice.call("offerGift", { code })).data as { giftCode: string }).giftCode;
    expect(second).not.toBe(giftCode);
    await db.collection("gifts").doc(second).update({ expiresAt: Timestamp.fromMillis(Date.now() - 1000) });
    expect((await bob.call("receiveGift", { giftCode: second })).data).toEqual({ status: "expired" });
    expect((await db.collection("collections").get()).docs.map((d) => d.get("ownerUid"))).toEqual(["alice"]);
    await alice.close(); await bob.close();
  });
});

describe("polls", () => {
  it("counts valid votes privately and publishes the counts onto the poll only when staff say so", async () => {
    await db.collection("polls").doc("p1").set({
      title: "Next wood?", options: [{ id: "oak", label: "Oak" }, { id: "walnut", label: "Walnut" }],
      closesAt: Timestamp.fromMillis(Date.now() + 86_400_000), resultsPublished: false,
    });
    await db.collection("pollVotes").doc("p1_a").set({ pollId: "p1", option: "oak", createdAt: Timestamp.now() });
    await db.collection("pollVotes").doc("p1_b").set({ pollId: "p1", option: "oak", createdAt: Timestamp.now() });
    await db.collection("pollVotes").doc("p1_c").set({ pollId: "p1", option: "made-up", createdAt: Timestamp.now() });
    await db.collection("pollVotes").doc("p1_d").set({ pollId: "p1", option: "walnut", createdAt: Timestamp.now() });
    for (let i = 0; i < 50 && ((await db.collection("pollTallies").doc("p1").get()).get("total") ?? 0) < 3; i++) await new Promise((r) => setTimeout(r, 200));
    expect((await db.collection("pollTallies").doc("p1").get()).get("counts")).toEqual({ oak: 2, walnut: 1 });
    expect((await db.collection("polls").doc("p1").get()).get("resultsPublished")).toBe(false);

    const alice = await clientFor("alice");
    await failsWith(alice.call("adminPublishPollResults", { pollId: "p1" }), "permission-denied");
    const owner = await clientFor("owner", { admin: true });
    await owner.call("adminPublishPollResults", { pollId: "p1" });
    const poll = (await db.collection("polls").doc("p1").get()).data()!;
    expect(poll.resultsPublished).toBe(true);
    expect(poll.options).toEqual([{ id: "oak", label: "Oak", votes: 2 }, { id: "walnut", label: "Walnut", votes: 1 }]);
    await failsWith(owner.call("adminPublishPollResults", { pollId: "nope" }), "not-found");
    await alice.close(); await owner.close();
  }, 30_000);
});

describe("support", () => {
  const messagesOf = async (ticketId: string) => (await db.collection("supportTickets").doc(ticketId).collection("messages").orderBy("at").get()).docs.map((d) => d.data());

  it("stores exactly what the customer typed, and nothing else", async () => {
    const alice = await clientFor("alice");
    const { ticketId } = (await alice.call("sendSupportMessage", { kind: "bug", subject: "Crash on Home", text: "It closed by itself.", deviceModel: "SM-S938B", logs: "secret", imei: "123" })).data as { ticketId: string };
    const ticket = (await db.collection("supportTickets").doc(ticketId).get()).data()!;
    expect(Object.keys(ticket).sort()).toEqual(["createdAt", "kind", "ownerUid", "status", "subject", "updatedAt"]);
    expect(ticket).toMatchObject({ ownerUid: "alice", kind: "bug", subject: "Crash on Home", status: "open" });
    const messages = await messagesOf(ticketId);
    expect(messages).toHaveLength(1);
    expect(Object.keys(messages[0]).sort()).toEqual(["at", "author", "text"]);
    expect(messages[0]).toMatchObject({ author: "customer", text: "It closed by itself." });
    await alice.close();
  });

  it("lets the owner add a message (reopening a closed conversation) but nobody else", async () => {
    const alice = await clientFor("alice");
    const bob = await clientFor("bob");
    const { ticketId } = (await alice.call("sendSupportMessage", { subject: "Question", text: "Hello?" })).data as { ticketId: string };
    await db.collection("supportTickets").doc(ticketId).update({ status: "closed", closedAt: Timestamp.now() });
    await alice.call("sendSupportMessage", { ticketId, text: "One more thing" });
    const after = (await db.collection("supportTickets").doc(ticketId).get()).data()!;
    expect(after.status).toBe("open");
    expect(after.closedAt).toBeUndefined();
    expect(await messagesOf(ticketId)).toHaveLength(2);
    await failsWith(bob.call("sendSupportMessage", { ticketId, text: "I am not the owner" }), "not-found");
    await failsWith(bob.call("sendSupportMessage", { ticketId: "no-such-ticket", text: "Nothing here" }), "not-found");
    await alice.close(); await bob.close();
  });

  it("checks the text, the subject and who is asking", async () => {
    const alice = await clientFor("alice");
    await failsWith(alice.call("sendSupportMessage", { subject: "Hi", text: "   " }), "invalid-argument");
    await failsWith(alice.call("sendSupportMessage", { subject: "Hi", text: "x".repeat(2001) }), "invalid-argument");
    await failsWith(alice.call("sendSupportMessage", { subject: "x", text: "Hello" }), "invalid-argument");
    await failsWith(alice.call("sendSupportMessage", { kind: "spam", subject: "Hello", text: "Hello" }), "invalid-argument");
    const app = initializeApp({ projectId: PROJECT, apiKey: "fake" }, `anon-support-${counter++}`);
    const fns = getFunctions(app, "europe-west1"); connectFunctionsEmulator(fns, "127.0.0.1", 5001);
    await failsWith(httpsCallable(fns, "sendSupportMessage")({ subject: "Hello", text: "Hello" }), "unauthenticated");
    await deleteApp(app); await alice.close();
  });

  it("limits how many messages and open conversations one customer can have", async () => {
    const mallory = await clientFor("mallory");
    for (let i = 0; i < 5; i++) await mallory.call("sendSupportMessage", { subject: `Topic ${i}`, text: "Hello" });
    await failsWith(mallory.call("sendSupportMessage", { subject: "A sixth", text: "Hello" }), "resource-exhausted");
    const spammer = await clientFor("spammer");
    const { ticketId } = (await spammer.call("sendSupportMessage", { subject: "Once", text: "Hello" })).data as { ticketId: string };
    for (let i = 0; i < 9; i++) await spammer.call("sendSupportMessage", { ticketId, text: `Again ${i}` });
    await failsWith(spammer.call("sendSupportMessage", { ticketId, text: "Too many" }), "resource-exhausted");
    await mallory.close(); await spammer.close();
  }, 60_000);

  it("lets a customer delete their whole conversation, and only their own", async () => {
    const alice = await clientFor("alice");
    const bob = await clientFor("bob");
    const { ticketId } = (await alice.call("sendSupportMessage", { subject: "Delete me", text: "Hello" })).data as { ticketId: string };
    await failsWith(bob.call("deleteSupportTicket", { ticketId }), "not-found");
    await alice.call("deleteSupportTicket", { ticketId });
    expect((await db.collection("supportTickets").doc(ticketId).get()).exists).toBe(false);
    expect(await messagesOf(ticketId)).toHaveLength(0);
    await alice.close(); await bob.close();
  });
});

describe("cloud monitor stats", () => {
  it("lets staff refresh the business counts, which hold totals only", async () => {
    await seedOrder("submitted");
    const alice = await clientFor("alice");
    await failsWith(alice.call("adminRefreshStats", {}), "permission-denied");
    const owner = await clientFor("owner", { admin: true });
    const { counts } = (await owner.call("adminRefreshStats", {})).data as { counts: Record<string, number> };
    expect(counts.ordersTotal).toBe(1);
    expect(counts.ordersPending).toBe(1);
    expect(Object.keys(counts).sort()).toEqual(["codesMade", "codesRegistered", "newsPublished", "ordersDone", "ordersInProduction", "ordersPending", "ordersTotal", "polls", "productsPublished", "supportOpen"]);
    const stored = (await db.collection("adminStats").doc("latest").get()).data()!;
    expect(stored.counts.ordersTotal).toBe(1);
    // ...and the trends, made from the orders' own dates and product ids: counts only, nobody named
    const trends = (await db.collection("adminStats").doc("trends").get()).data()!;
    expect(Object.keys(trends).sort()).toEqual(["at", "daysToFinish", "months", "outcomes", "topProducts", "weeks"]);
    expect(trends.outcomes.open).toBe(1);
    expect(trends.topProducts).toEqual([{ productId: "keychain", name: "Keychain", count: 1 }]);
    expect(JSON.stringify(trends)).not.toContain("alice");
    await alice.close(); await owner.close();
  });
  it("lists only staff accounts, and only for staff", async () => {
    const alice = await clientFor("alice");
    await failsWith(alice.call("adminListStaff", {}), "permission-denied");
    const owner = await clientFor("owner", { admin: true });
    await adminAuth().setCustomUserClaims("owner", { admin: true });
    const { staff, appCheckEnforced } = (await owner.call("adminListStaff", {})).data as { staff: { uid: string }[]; appCheckEnforced: boolean };
    expect(staff.map((s) => s.uid)).toEqual(["owner"]);
    expect(appCheckEnforced).toBe(false);
    await alice.close(); await owner.close();
  });
});
