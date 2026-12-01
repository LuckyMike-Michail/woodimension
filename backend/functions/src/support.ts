import { getApps } from "firebase-admin/app";
import { FieldValue, getFirestore, Timestamp } from "firebase-admin/firestore";
import { getMessaging } from "firebase-admin/messaging";
import { onDocumentCreated } from "firebase-functions/v2/firestore";
import { HttpsError, onCall } from "firebase-functions/v2/https";
import { onSchedule } from "firebase-functions/v2/scheduler";

const REGION = "europe-west1";
const callableOptions = { region: REGION, enforceAppCheck: false } as const;
const db = () => getFirestore(getApps()[0]);

export const SUPPORT_KINDS = ["question", "bug", "suggestion", "order", "other"] as const;
export const MAX_MESSAGES_PER_HOUR = 10;
export const MAX_OPEN_TICKETS = 5;
export const CLOSED_TICKET_DAYS = 90;
const asString = (v: unknown): string | undefined => (typeof v === "string" ? v : undefined);

/**
 * A customer writes to Woodimension. This is the only way a message can be stored, and it keeps to the policy of collecting
 * nothing from customers: it stores exactly what the customer typed and chose to send (a subject for a new conversation, and
 * the text), the anonymous account it belongs to, and the time. Nothing about the phone, no logs, no location. It limits how
 * many messages a customer can send in an hour and how many conversations they can have open.
 */
export const sendSupportMessage = onCall(callableOptions, async (request) => {
  if (!request.auth) throw new HttpsError("unauthenticated", "Sign in first.");
  const uid = request.auth.uid;
  const data = (request.data ?? {}) as Record<string, unknown>;
  const text = asString(data.text)?.trim();
  if (!text || text.length > 2000) throw new HttpsError("invalid-argument", "Write a message of up to 2000 characters.");
  const ticketId = asString(data.ticketId);
  const kind = asString(data.kind) ?? "question";
  if (!ticketId && !(SUPPORT_KINDS as readonly string[]).includes(kind)) throw new HttpsError("invalid-argument", "Choose what this is about.");
  const subject = asString(data.subject)?.trim() ?? "";
  if (!ticketId && (subject.length < 2 || subject.length > 140)) throw new HttpsError("invalid-argument", "Give the conversation a subject of up to 140 characters.");

  // At most a few messages an hour per customer.
  const limitRef = db().collection("supportLimits").doc(uid);
  await db().runTransaction(async (tx) => {
    const snap = await tx.get(limitRef);
    const now = Date.now();
    const start = (snap.get("windowStart") as Timestamp | undefined)?.toMillis() ?? 0;
    const fresh = now - start > 3_600_000;
    const used = fresh ? 0 : ((snap.get("count") as number | undefined) ?? 0);
    if (used >= MAX_MESSAGES_PER_HOUR) throw new HttpsError("resource-exhausted", "You've sent several messages in the last hour. Please try again later.");
    tx.set(limitRef, { windowStart: fresh ? Timestamp.fromMillis(now) : Timestamp.fromMillis(start), count: used + 1 });
  });

  const tickets = db().collection("supportTickets");
  if (ticketId) {
    const ref = tickets.doc(ticketId);
    await db().runTransaction(async (tx) => {
      const t = await tx.get(ref);
      // A wrong id and someone else's id look the same, so conversations can't be probed.
      if (!t.exists || t.get("ownerUid") !== uid) throw new HttpsError("not-found", "No such conversation.");
      tx.update(ref, { status: "open", closedAt: FieldValue.delete(), updatedAt: FieldValue.serverTimestamp() });
      tx.create(ref.collection("messages").doc(), { author: "customer", text, at: FieldValue.serverTimestamp() });
    });
    return { ticketId };
  }

  const open = await tickets.where("ownerUid", "==", uid).where("status", "==", "open").count().get();
  if (open.data().count >= MAX_OPEN_TICKETS) throw new HttpsError("resource-exhausted", "You have several conversations open already. Please wait for a reply or delete one.");
  const ref = tickets.doc();
  const batch = db().batch();
  batch.create(ref, { ownerUid: uid, kind, subject, status: "open", createdAt: FieldValue.serverTimestamp(), updatedAt: FieldValue.serverTimestamp() });
  batch.create(ref.collection("messages").doc(), { author: "customer", text, at: FieldValue.serverTimestamp() });
  await batch.commit();
  return { ticketId: ref.id };
});

/** A customer deletes their own conversation, and every message in it, whenever they like. */
export const deleteSupportTicket = onCall(callableOptions, async (request) => {
  if (!request.auth) throw new HttpsError("unauthenticated", "Sign in first.");
  const ticketId = asString((request.data ?? {}).ticketId);
  if (!ticketId) throw new HttpsError("invalid-argument", "Choose a conversation.");
  const ref = db().collection("supportTickets").doc(ticketId);
  const t = await ref.get();
  if (!t.exists || t.get("ownerUid") !== request.auth.uid) throw new HttpsError("not-found", "No such conversation.");
  await db().recursiveDelete(ref);
  return { ok: true };
});

/** A reply from staff reaches that one customer, if they've allowed support notifications. The text is generic. */
export const onSupportMessage = onDocumentCreated({ document: "supportTickets/{ticketId}/messages/{messageId}", region: REGION }, async (event) => {
  const m = event.data?.data();
  if (!m || m.author !== "staff") return;
  const ticket = await db().collection("supportTickets").doc(event.params.ticketId).get();
  const owner = ticket.get("ownerUid");
  if (typeof owner !== "string") return;
  const token = (await db().collection("pushTokens").doc(owner).get()).get("token");
  if (typeof token !== "string") return;
  try {
    await getMessaging().send({
      token, data: { type: "support", category: "support", title: "Woodimension replied", body: "You have a reply to your message. Open the app to read it.", ticketId: event.params.ticketId },
      android: { priority: "high" },
    });
  } catch (err) {
    if ((err as { code?: string }).code === "messaging/registration-token-not-registered") await db().collection("pushTokens").doc(owner).delete();
    else throw err;
  }
});

/** Every day: conversations that have been closed for 90 days are deleted, and so are old rate-limit counters. */
export const cleanupSupport = onSchedule({ schedule: "every 24 hours", region: REGION }, async () => {
  const cutoff = Timestamp.fromMillis(Date.now() - CLOSED_TICKET_DAYS * 86_400_000);
  const old = await db().collection("supportTickets").where("status", "==", "closed").where("closedAt", "<=", cutoff).limit(100).get();
  for (const doc of old.docs) await db().recursiveDelete(doc.ref);
  const staleLimits = await db().collection("supportLimits").where("windowStart", "<=", Timestamp.fromMillis(Date.now() - 86_400_000)).limit(200).get();
  await Promise.all(staleLimits.docs.map((d) => d.ref.delete()));
});
