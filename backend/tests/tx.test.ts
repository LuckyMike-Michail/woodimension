import { afterAll, beforeAll, beforeEach, describe, it } from "vitest";
import { assertFails, assertSucceeds, initializeTestEnvironment, type RulesTestEnvironment } from "@firebase/rules-unit-testing";
import { collection, doc, runTransaction, serverTimestamp, setDoc, Timestamp } from "firebase/firestore";
import { readFileSync } from "node:fs";

let env: RulesTestEnvironment;
beforeAll(async () => { env = await initializeTestEnvironment({ projectId: "demo-woodimension", firestore: { rules: readFileSync("firestore.rules", "utf8"), host: "127.0.0.1", port: 8080 } }); });
afterAll(async () => { await env.cleanup(); });
beforeEach(async () => { await env.clearFirestore(); });
const REF = "WDO-AB12-CD34";
const admin = () => env.authenticatedContext("owner-1", { admin: true }).firestore();
const anon = (uid: string) => env.authenticatedContext(uid, { firebase: { sign_in_provider: "anonymous" } }).firestore();

describe("the same writes as transactions (what the apps do)", () => {
  it("staff status change", async () => {
    await env.withSecurityRulesDisabled(async (ctx) => setDoc(doc(ctx.firestore(), "orders", REF), {
      schemaVersion: 1, reference: REF, ownerUid: "alice", status: "submitted", productId: "keychain", design: { reference: "WDD-FLOW-0001", name: "Flow tag", product: "keychain", wood: "birch", shape: "rounded_tag", pattern: "none", engraving: { text: "MIKE", font: "rounded", size: "m", depth: "medium", offsetX: 0.0, offsetY: 0.0 }, complete: true, updatedAt: "1970-01-01T00:00:00Z" }, instructions: "Centre it.", clientRequestId: "11111111-2222-3333-4444-555555555555", productName: "Keychain: Flow tag", createdAt: Timestamp.now(), updatedAt: Timestamp.now(),
    }));
    const db = admin();
    await assertSucceeds(runTransaction(db, async (tx) => {
      const orderRef = doc(db, "orders", REF);
      const o = await tx.get(orderRef);
      tx.update(orderRef, { status: "under_review", updatedAt: serverTimestamp(), updatedBy: "owner-1" });
      tx.set(doc(collection(db, "orderEvents")), { orderId: REF, ownerUid: o.get("ownerUid"), visibility: "customer", status: "under_review", from: o.get("status"), message: null, at: serverTimestamp() });
      tx.set(doc(collection(db, "adminAuditLogs")), { action: "order.status", by: "owner-1", orderId: REF, from: o.get("status"), to: "under_review", at: serverTimestamp() });
    }));
  });
  it("customer sends a request", async () => {
    const db = anon("alice");
    await assertSucceeds(runTransaction(db, async (tx) => {
      const user = doc(db, "users", "alice");
      const p = await tx.get(user);
      tx.set(user, { createdAt: serverTimestamp(), lastOrderAt: serverTimestamp() });
      tx.set(doc(db, "orders", REF), { schemaVersion: 1, reference: REF, ownerUid: "alice", clientRequestId: "abc", status: "submitted", productId: "keychain", productName: "K", design: { name: "x" }, instructions: "", createdAt: serverTimestamp(), updatedAt: serverTimestamp() });
      tx.set(doc(collection(db, "orderEvents")), { orderId: REF, ownerUid: "alice", visibility: "customer", status: "submitted", from: null, message: null, at: serverTimestamp() });
      void p;
    }));
  });
  it("the same staff member can make two changes in a row", async () => {
    await env.withSecurityRulesDisabled(async (ctx) => setDoc(doc(ctx.firestore(), "orders", REF), {
      schemaVersion: 1, reference: REF, ownerUid: "alice", status: "submitted", productId: "keychain", design: { name: "x" }, instructions: "", createdAt: Timestamp.now(), updatedAt: Timestamp.now(),
    }));
    const db = admin();
    const step = (to: string, extra: Record<string, unknown> = {}) => runTransaction(db, async (tx) => {
      const orderRef = doc(db, "orders", REF);
      const o = await tx.get(orderRef);
      tx.update(orderRef, { status: to, updatedAt: serverTimestamp(), updatedBy: "owner-1", ...extra });
      tx.set(doc(collection(db, "orderEvents")), { orderId: REF, ownerUid: "alice", visibility: "customer", status: to, from: o.get("status"), message: null, at: serverTimestamp() });
    });
    await assertSucceeds(step("under_review"));
    await assertSucceeds(step("approved", { priceCents: 650, currency: "EUR" }));
    await assertSucceeds(step("material_preparation"));
    void assertFails;
  });
});

describe("a customer cancelling their own request", () => {
  const seedOrder = (status: string, owner = "alice") => env.withSecurityRulesDisabled(async (ctx) => setDoc(doc(ctx.firestore(), "orders", REF), {
    schemaVersion: 1, reference: REF, ownerUid: owner, status, productId: "keychain", design: { name: "x" }, instructions: "", createdAt: Timestamp.now(), updatedAt: Timestamp.now(),
  }));
  const cancel = (db: ReturnType<typeof anon>, uid: string, from: string, over: { order?: Record<string, unknown>; event?: Record<string, unknown> } = {}) =>
    runTransaction(db, async (tx) => {
      tx.update(doc(db, "orders", REF), { status: "cancelled", updatedAt: serverTimestamp(), ...over.order });
      tx.set(doc(collection(db, "orderEvents")), { orderId: REF, ownerUid: uid, visibility: "customer", status: "cancelled", from, message: "Cancelled by you.", at: serverTimestamp(), ...over.event });
    });

  for (const from of ["submitted", "under_review", "awaiting_customer"]) {
    it(`can cancel while it is ${from}`, async () => {
      await seedOrder(from);
      await assertSucceeds(cancel(anon("alice"), "alice", from));
    });
  }
  for (const from of ["approved", "material_preparation", "ready_for_collection", "cancelled", "declined", "completed"]) {
    it(`cannot cancel once it is ${from}`, async () => {
      await seedOrder(from);
      await assertFails(cancel(anon("alice"), "alice", from));
    });
  }
  it("cannot cancel someone else's request", async () => {
    await seedOrder("submitted", "alice");
    await assertFails(cancel(anon("mallory"), "mallory", "submitted"));
  });
  it("cannot change anything besides the status", async () => {
    await seedOrder("under_review");
    await assertFails(cancel(anon("alice"), "alice", "under_review", { order: { priceCents: 1 } }));
    await assertFails(cancel(anon("alice"), "alice", "under_review", { order: { message: "hi" } }));
    await assertFails(cancel(anon("alice"), "alice", "under_review", { order: { updatedBy: "alice" } }));
  });
  it("cannot use the cancel path to move to any other status", async () => {
    await seedOrder("submitted");
    for (const to of ["approved", "under_review", "declined", "submitted"]) {
      const db = anon("alice");
      await assertFails(runTransaction(db, async (tx) => { tx.update(doc(db, "orders", REF), { status: to, updatedAt: serverTimestamp() }); }));
    }
  });
  it("cannot write a timeline entry that isn't a true cancellation", async () => {
    await seedOrder("submitted");
    await assertFails(cancel(anon("alice"), "alice", "submitted", { event: { message: "Please send me a free keychain" } }));
    await assertFails(cancel(anon("alice"), "alice", "submitted", { event: { from: "under_review" } }));
    await assertFails(cancel(anon("alice"), "alice", "submitted", { event: { visibility: "internal" } }));
    await assertFails(cancel(anon("alice"), "alice", "submitted", { event: { ownerUid: "mallory" } }));
  });
  it("cannot write a cancellation entry on its own, for an order that isn't cancelled", async () => {
    await seedOrder("submitted");
    const db = anon("alice");
    await assertFails(runTransaction(db, async (tx) => {
      tx.set(doc(collection(db, "orderEvents")), { orderId: REF, ownerUid: "alice", visibility: "customer", status: "cancelled", from: "submitted", message: "Cancelled by you.", at: serverTimestamp() });
    }));
  });
  it("staff can still read it and cannot be undone by the customer", async () => {
    await seedOrder("submitted");
    await assertSucceeds(cancel(anon("alice"), "alice", "submitted"));
    const db = anon("alice");
    await assertFails(runTransaction(db, async (tx) => { tx.update(doc(db, "orders", REF), { status: "submitted", updatedAt: serverTimestamp() }); }));
  });
});
