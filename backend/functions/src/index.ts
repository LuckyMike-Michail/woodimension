import { randomInt } from "node:crypto";
import { initializeApp } from "firebase-admin/app";
import { FieldValue, getFirestore, Timestamp } from "firebase-admin/firestore";
import { HttpsError, onCall } from "firebase-functions/v2/https";
import { customerCanCancel, isStatus, validateTransition, type OrderStatus } from "./orderStatus.js";
import { customerCallable, requireAdmin, staffCallable } from "./security.js";
import { newPickupSecret } from "./handover.js";

initializeApp();
const db = getFirestore();


const asString = (v: unknown): string | undefined => (typeof v === "string" ? v : undefined);

/**
 * Staff move an order to a new status. Everything is checked here, on the server: the caller's
 * admin claim, the transition (backend/spec/order-status.json), the details it needs (price to
 * approve, a message to decline, a tracking reference to ship), and the order's real current
 * status. Writes the order, a customer-visible timeline entry, an optional private internal
 * note and an audit log entry in one transaction.
 */
export const adminSetOrderStatus = onCall(staffCallable, async (request) => {
  const staffUid = requireAdmin(request.auth);
  const data = (request.data ?? {}) as Record<string, unknown>;
  const orderId = asString(data.orderId);
  const to = data.to;
  if (!orderId || !/^WDO-[A-Z0-9]{4}-[A-Z0-9]{4}$/.test(orderId) || !isStatus(to)) {
    throw new HttpsError("invalid-argument", "An order reference and a status are required.");
  }
  const input = {
    priceCents: data.priceCents, currency: data.currency, customerMessage: data.customerMessage,
    trackingReference: data.trackingReference, estimatedDate: data.estimatedDate, internalNote: data.internalNote,
  };

  await db.runTransaction(async (tx) => {
    const orderRef = db.collection("orders").doc(orderId);
    const snap = await tx.get(orderRef);
    if (!snap.exists) throw new HttpsError("not-found", "No such order.");
    const order = snap.data() as { status: string; ownerUid: string };
    const check = validateTransition(order.status, to, input);
    if (!check.ok) throw new HttpsError(check.code, check.message);
    // A piece collected in person is handed over only after scanning the customer's pickup code (adminConfirmHandover).
    if (order.status === "ready_for_collection" && to === "collected") {
      throw new HttpsError("failed-precondition", "Hand it over in Studio › Handovers, after scanning the customer's pickup code.");
    }

    const update: Record<string, unknown> = { status: to, updatedAt: FieldValue.serverTimestamp(), updatedBy: staffUid };
    if (to === "approved") { update.priceCents = input.priceCents; update.currency = "EUR"; }
    if (input.estimatedDate !== undefined) update.estimatedCollection = input.estimatedDate;
    if (input.trackingReference !== undefined) update.trackingReference = input.trackingReference;
    // The one-time code the customer shows at pickup (only they and staff can read it).
    if (to === "ready_for_collection") update.pickupSecret = newPickupSecret();
    tx.update(orderRef, update);

    tx.create(db.collection("orderEvents").doc(), {
      orderId, ownerUid: order.ownerUid, visibility: "customer", status: to, from: order.status,
      message: input.customerMessage ?? null, at: FieldValue.serverTimestamp(),
    });
    if (input.internalNote !== undefined) {
      tx.create(db.collection("orderNotes").doc(), { orderId, text: input.internalNote, by: staffUid, at: FieldValue.serverTimestamp() });
    }
    tx.create(db.collection("adminAuditLogs").doc(), {
      action: "order.status", by: staffUid, orderId, from: order.status, to, at: FieldValue.serverTimestamp(),
    });
  });
  return { ok: true };
});

/** A customer withdraws their own request, only while it hasn't been approved yet. */
export const customerCancelOrder = onCall(customerCallable, async (request) => {
  if (!request.auth) throw new HttpsError("unauthenticated", "Sign in first.");
  const orderId = asString((request.data ?? {}).orderId);
  if (!orderId || !/^WDO-[A-Z0-9]{4}-[A-Z0-9]{4}$/.test(orderId)) throw new HttpsError("invalid-argument", "An order reference is required.");
  const uid = request.auth.uid;

  await db.runTransaction(async (tx) => {
    const orderRef = db.collection("orders").doc(orderId);
    const snap = await tx.get(orderRef);
    // A wrong reference and someone else's reference look the same, so existence can't be probed.
    if (!snap.exists || snap.get("ownerUid") !== uid) throw new HttpsError("not-found", "No such order.");
    const status = snap.get("status") as OrderStatus;
    if (!customerCanCancel(status)) throw new HttpsError("failed-precondition", "This order can't be cancelled any more.");
    tx.update(orderRef, { status: "cancelled", updatedAt: FieldValue.serverTimestamp() });
    tx.create(db.collection("orderEvents").doc(), {
      orderId, ownerUid: uid, visibility: "customer", status: "cancelled", from: status, message: "Cancelled by you.", at: FieldValue.serverTimestamp(),
    });
  });
  return { ok: true };
});

const REFERENCE_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"; // 32 characters, no 0/O/1/I
const randomPart = () => Array.from({ length: 4 }, () => REFERENCE_ALPHABET[randomInt(REFERENCE_ALPHABET.length)]).join("");
const MAX_REQUESTS_PER_HOUR = 5;

/**
 * A customer sends a manufacturing request. Orders can't be created from a client at all (the rules
 * refuse it), so the server is the one place that:
 *  - issues the order reference (8 random characters, not guessable),
 *  - validates the request,
 *  - limits how many a customer can send per hour,
 *  - makes a retried send harmless: the same `clientRequestId` returns the order already made
 *    instead of a duplicate.
 */
const MAX_PIECES = 10;
const MAX_QUANTITY = 20;

/** A design needs personalised text, or the customer's own photo (front, or opposite the logo on a keychain's back). */
function checkDesignContent(design: Record<string, unknown>) {
  const engraving = design.engraving as Record<string, unknown> | undefined;
  const back = design.back as Record<string, unknown> | undefined;
  const hasText = !!engraving && typeof engraving.text === "string" && engraving.text.trim().length > 0;
  const hasPhoto = (!!engraving && typeof engraving.photo === "string") || back?.content === "photo";
  if (!engraving || (!hasText && !hasPhoto)) {
    throw new HttpsError("invalid-argument", "Add your personalised text or a photo before sending the design.");
  }
}

export const submitOrder = onCall(customerCallable, async (request) => {
  if (!request.auth) throw new HttpsError("unauthenticated", "Sign in first.");
  const uid = request.auth.uid;
  const data = (request.data ?? {}) as Record<string, unknown>;

  const clientRequestId = asString(data.clientRequestId);
  if (!clientRequestId || !/^[A-Za-z0-9-]{16,64}$/.test(clientRequestId)) throw new HttpsError("invalid-argument", "A request id is required.");
  const productId = asString(data.productId);
  if (!productId || productId.length > 64) throw new HttpsError("invalid-argument", "A product is required.");
  const productName = asString(data.productName);
  if (productName !== undefined && productName.length > 120) throw new HttpsError("invalid-argument", "The product name is too long.");
  const instructions = asString(data.instructions) ?? "";
  if (instructions.length > 300) throw new HttpsError("invalid-argument", "Instructions can be at most 300 characters.");
  const design = data.design;
  if (typeof design !== "object" || design === null || Array.isArray(design) || JSON.stringify(design).length > 4000) {
    throw new HttpsError("invalid-argument", "The design is missing or too large.");
  }
  const designName = asString((design as Record<string, unknown>).name);
  if (!designName || designName.length > 60) throw new HttpsError("invalid-argument", "The design needs a name of up to 60 characters.");
  checkDesignContent(design as Record<string, unknown>);

  // A basket: several pieces in one request (one price, one collection). The first is also the order's design, so
  // older apps and Studio versions still see it.
  let items: Record<string, unknown>[] | undefined;
  if (data.items !== undefined) {
    if (!Array.isArray(data.items) || data.items.length < 1 || data.items.length > MAX_PIECES) {
      throw new HttpsError("invalid-argument", `A request can have 1 to ${MAX_PIECES} designs.`);
    }
    items = data.items.map((raw) => {
      if (typeof raw !== "object" || raw === null || Array.isArray(raw)) throw new HttpsError("invalid-argument", "A piece is malformed.");
      const p = raw as Record<string, unknown>;
      const extra = Object.keys(p).filter((k) => !["productId", "productName", "design", "quantity"].includes(k));
      if (extra.length) throw new HttpsError("invalid-argument", "A piece has unknown fields.");
      const pid = asString(p.productId);
      if (!pid || pid.length > 64) throw new HttpsError("invalid-argument", "Each piece needs a product.");
      const pname = asString(p.productName);
      if (pname !== undefined && pname.length > 120) throw new HttpsError("invalid-argument", "A product name is too long.");
      if (!Number.isInteger(p.quantity) || (p.quantity as number) < 1 || (p.quantity as number) > MAX_QUANTITY) {
        throw new HttpsError("invalid-argument", `Each piece can be ordered 1 to ${MAX_QUANTITY} times.`);
      }
      const d = p.design;
      if (typeof d !== "object" || d === null || Array.isArray(d) || JSON.stringify(d).length > 4000) {
        throw new HttpsError("invalid-argument", "A design is missing or too large.");
      }
      const dName = asString((d as Record<string, unknown>).name);
      if (!dName || dName.length > 60) throw new HttpsError("invalid-argument", "Each design needs a name of up to 60 characters.");
      checkDesignContent(d as Record<string, unknown>);
      return { productId: pid, productName: pname ?? null, design: d, quantity: p.quantity };
    });
  }

  const orders = db.collection("orders");
  // A retry of the same send: return what was already made.
  const existing = await orders.where("ownerUid", "==", uid).where("clientRequestId", "==", clientRequestId).limit(1).get();
  if (!existing.empty) return { reference: existing.docs[0].id, alreadyReceived: true };

  // At most a few new requests an hour per customer.
  const since = Timestamp.fromMillis(Date.now() - 3_600_000);
  const recent = await orders.where("ownerUid", "==", uid).where("createdAt", ">=", since).count().get();
  if (recent.data().count >= MAX_REQUESTS_PER_HOUR) {
    throw new HttpsError("resource-exhausted", "You've sent several requests in the last hour. Please try again later.");
  }

  for (let attempt = 0; attempt < 5; attempt++) {
    const reference = `WDO-${randomPart()}-${randomPart()}`;
    try {
      await db.runTransaction(async (tx) => {
        const ref = orders.doc(reference);
        if ((await tx.get(ref)).exists) throw new HttpsError("already-exists", "Reference taken.");
        tx.create(ref, {
          schemaVersion: 1, reference, ownerUid: uid, clientRequestId, status: "submitted",
          productId, productName: productName ?? null, design, instructions,
          ...(items ? { items } : {}),
          createdAt: FieldValue.serverTimestamp(), updatedAt: FieldValue.serverTimestamp(),
        });
        tx.create(db.collection("orderEvents").doc(), {
          orderId: reference, ownerUid: uid, visibility: "customer", status: "submitted", from: null,
          message: null, at: FieldValue.serverTimestamp(),
        });
      });
      return { reference, alreadyReceived: false };
    } catch (e) {
      if (e instanceof HttpsError && e.code === "already-exists") continue; // a (very unlikely) clash: try another reference
      throw e;
    }
  }
  throw new HttpsError("internal", "Couldn't issue an order reference. Please try again.");
});

export {
  adminCreateCodes, redeemCode, onPollVote, adminPublishPollResults, onAnnouncementWritten, pushScheduledNews, onPollCreated, onOrderEvent,
} from "./community.js";
export { sendSupportMessage, deleteSupportTicket, onSupportMessage, cleanupSupport } from "./support.js";
export { collectStats, adminRefreshStats, adminListStaff } from "./ops.js";
export { offerGift, giftStatus, cancelGift, receiveGift } from "./gifts.js";
export { adminConfirmHandover } from "./handover.js";
