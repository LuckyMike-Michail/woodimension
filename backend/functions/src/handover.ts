import { randomInt, timingSafeEqual } from "node:crypto";
import { FieldValue, getFirestore } from "firebase-admin/firestore";
import { HttpsError, onCall } from "firebase-functions/v2/https";
import { requireAdmin, staffCallable } from "./security.js";

/*
 * Pickup confirmation. When an order becomes "ready_for_collection" it gets a one-time pickup secret
 * (`orders/<ref>.pickupSecret`), readable only by the customer (and staff). The customer's app and watch show it in
 * the pickup QR code as `WDO-AB12-CD34/K7P2M9QX` (shared/.../PickupCode.kt). Studio scans it, staff check the piece
 * with the customer, and this function hands it over: only for a ready order, only once, and only if the secret
 * matches. A code without the secret (older apps, or typed by hand) needs `withoutCode: true`, which is recorded.
 */

/** Letters and digits that can't be mistaken for each other (no I, O, 0 or 1). */
export const SECRET_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
export const SECRET_RE = /^[ABCDEFGHJKLMNPQRSTUVWXYZ23456789]{8}$/;
const REFERENCE_RE = /^WDO-[A-Z0-9]{4}-[A-Z0-9]{4}$/;

export function newPickupSecret(): string {
  return Array.from({ length: 8 }, () => SECRET_ALPHABET[randomInt(SECRET_ALPHABET.length)]).join("");
}

export function secretsMatch(given: string, stored: unknown): boolean {
  if (typeof stored !== "string" || given.length !== stored.length) return false;
  return timingSafeEqual(Buffer.from(given), Buffer.from(stored));
}

export const adminConfirmHandover = onCall(staffCallable, async (request) => {
  const staffUid = requireAdmin(request.auth);
  const data = (request.data ?? {}) as Record<string, unknown>;
  const orderId = typeof data.orderId === "string" ? data.orderId : "";
  const secret = typeof data.secret === "string" && data.secret.length > 0 ? data.secret : null;
  const withoutCode = data.withoutCode === true;
  if (!REFERENCE_RE.test(orderId)) throw new HttpsError("invalid-argument", "An order reference is required.");
  if (secret !== null && !SECRET_RE.test(secret)) throw new HttpsError("invalid-argument", "That isn't a Woodimension pickup code.");
  if (secret === null && !withoutCode) throw new HttpsError("invalid-argument", "Scan the customer's pickup code, or confirm a handover without it.");

  const db = getFirestore();
  await db.runTransaction(async (tx) => {
    const orderRef = db.collection("orders").doc(orderId);
    const snap = await tx.get(orderRef);
    if (!snap.exists) throw new HttpsError("not-found", "No order has this reference.");
    const order = snap.data() as { status: string; ownerUid: string; pickupSecret?: string };
    if (order.status === "collected") throw new HttpsError("failed-precondition", "This order was already handed over.");
    if (order.status !== "ready_for_collection") throw new HttpsError("failed-precondition", `This order isn't ready to collect (it's ${order.status.replace(/_/g, " ")}).`);
    if (secret !== null && !secretsMatch(secret, order.pickupSecret)) {
      throw new HttpsError("permission-denied", "This pickup code doesn't match the order. Don't hand it over; check with the customer.");
    }
    const method = secret !== null ? "code" : "checked_without_code";
    tx.update(orderRef, {
      status: "collected", updatedAt: FieldValue.serverTimestamp(), updatedBy: staffUid,
      collectedAt: FieldValue.serverTimestamp(), handover: method, pickupSecret: FieldValue.delete(),
    });
    tx.create(db.collection("orderEvents").doc(), {
      orderId, ownerUid: order.ownerUid, visibility: "customer", status: "collected", from: "ready_for_collection",
      message: null, at: FieldValue.serverTimestamp(),
    });
    tx.create(db.collection("adminAuditLogs").doc(), {
      action: "order.handover", by: staffUid, orderId, from: "ready_for_collection", to: "collected", method, at: FieldValue.serverTimestamp(),
    });
  });
  return { ok: true };
});
