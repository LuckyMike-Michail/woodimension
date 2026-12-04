import { getApps } from "firebase-admin/app";
import { FieldValue, getFirestore, Timestamp } from "firebase-admin/firestore";
import { getMessaging } from "firebase-admin/messaging";
import { onDocumentCreated, onDocumentWritten } from "firebase-functions/v2/firestore";
import { HttpsError, onCall } from "firebase-functions/v2/https";
import { onSchedule } from "firebase-functions/v2/scheduler";
import { orderPush } from "./pushText.js";
import {
  categoryOfCode, generateCode, hashCode, isWellFormedCode, MAX_CODES_PER_BATCH, MAX_REDEEM_ATTEMPTS_PER_HOUR,
  normaliseCode, CODE_PREFIXES, formatSerial, serialCounterId,
} from "./codes.js";

import { customerCallable, REGION, requireAdmin, staffCallable } from "./security.js";

const db = () => getFirestore(getApps()[0]);

const asString = (v: unknown): string | undefined => (typeof v === "string" ? v : undefined);

/** Reserves [count] serial numbers for one product type this year, in a transaction of its own. */
async function reserveSerials(categoryId: string, count: number): Promise<string[]> {
  const year = new Date().getUTCFullYear();
  const ref = db().collection("serialCounters").doc(serialCounterId(year, categoryId));
  const first = await db().runTransaction(async (tx) => {
    const last = ((await tx.get(ref)).get("last") as number | undefined) ?? 0;
    tx.set(ref, { last: last + count, updatedAt: FieldValue.serverTimestamp() }, { merge: true });
    return last + 1;
  });
  return Array.from({ length: count }, (_, i) => formatSerial(year, categoryId, first + i));
}

/**
 * Inside a transaction that hasn't written yet: reads the counter and returns the next serial plus the write that
 * claims it. Firestore transactions must do every read before any write, so the caller applies [claim] later.
 */
export async function nextSerialInTx(tx: FirebaseFirestore.Transaction, categoryId: string): Promise<{ serial: string; claim: () => void }> {
  const year = new Date().getUTCFullYear();
  const ref = db().collection("serialCounters").doc(serialCounterId(year, categoryId));
  const last = ((await tx.get(ref)).get("last") as number | undefined) ?? 0;
  return {
    serial: formatSerial(year, categoryId, last + 1),
    claim: () => tx.set(ref, { last: last + 1, updatedAt: FieldValue.serverTimestamp() }, { merge: true }),
  };
}

// ───────────────────────────── registration codes ─────────────────────────────

/**
 * Staff make a batch of certificate codes. The plain codes are returned ONCE (to print on certificates);
 * only their hashes are stored, so they can't be read back later.
 */
export const adminCreateCodes = onCall(staffCallable, async (request) => {
  const staffUid = requireAdmin(request.auth);
  const data = (request.data ?? {}) as Record<string, unknown>;
  const categoryId = asString(data.categoryId);
  if (!categoryId || !(categoryId in CODE_PREFIXES)) throw new HttpsError("invalid-argument", "Choose a product type.");
  const count = data.count;
  if (typeof count !== "number" || !Number.isInteger(count) || count < 1 || count > MAX_CODES_PER_BATCH) {
    throw new HttpsError("invalid-argument", `Make between 1 and ${MAX_CODES_PER_BATCH} codes at a time.`);
  }
  const productName = asString(data.productName);
  if (productName !== undefined && productName.length > 120) throw new HttpsError("invalid-argument", "The product name is too long.");
  const batch = asString(data.batch)?.slice(0, 60) ?? null;
  const woodId = asString(data.woodId);
  if (woodId !== undefined && !/^[a-z]{2,20}$/.test(woodId)) throw new HttpsError("invalid-argument", "Choose a wood from the list.");

  const codes: string[] = [];
  const serials = await reserveSerials(categoryId, count);
  const seen = new Set<string>();
  while (codes.length < count) {
    const code = generateCode(categoryId);
    if (seen.has(code)) continue;
    seen.add(code);
    const ref = db().collection("redemptionCodes").doc(hashCode(code));
    try {
      await ref.create({
        categoryId, productName: productName ?? null, woodId: woodId ?? null, batch, createdAt: FieldValue.serverTimestamp(), createdBy: staffUid,
        redeemedBy: null, redeemedAt: null, serial: serials[codes.length],
      });
      codes.push(code);
    } catch (e) {
      if ((e as { code?: number }).code === 6) continue; // ALREADY_EXISTS: a clash with an older code, try another
      throw e;
    }
  }
  await db().collection("adminAuditLogs").add({ action: "codes.create", by: staffUid, categoryId, count, batch, at: FieldValue.serverTimestamp() });
  // serials[i] belongs to codes[i]: print both on the certificate (the serial is the public one).
  return { codes, serials };
});

/** Counts an attempt and refuses once a customer has tried too many codes in an hour (stops guessing). */
export async function countRedeemAttempt(uid: string): Promise<void> {
  const ref = db().collection("redeemAttempts").doc(uid);
  await db().runTransaction(async (tx) => {
    const snap = await tx.get(ref);
    const now = Date.now();
    const start = (snap.get("windowStart") as Timestamp | undefined)?.toMillis() ?? 0;
    const fresh = now - start > 3_600_000;
    const used = fresh ? 0 : ((snap.get("count") as number | undefined) ?? 0);
    if (used >= MAX_REDEEM_ATTEMPTS_PER_HOUR) throw new HttpsError("resource-exhausted", "Too many attempts. Please try again in an hour.");
    tx.set(ref, { windowStart: fresh ? Timestamp.fromMillis(now) : Timestamp.fromMillis(start), count: used + 1 });
  });
}

/**
 * A customer registers a product by its certificate code. The code is checked and claimed in one
 * transaction, so it can only ever belong to one customer. Asking again with the same code from the
 * same customer just returns the same answer.
 */
export const redeemCode = onCall(customerCallable, async (request) => {
  if (!request.auth) throw new HttpsError("unauthenticated", "Sign in first.");
  const uid = request.auth.uid;
  const raw = asString((request.data ?? {}).code);
  if (!raw || raw.length > 40) throw new HttpsError("invalid-argument", "Enter the code from your certificate.");
  const code = normaliseCode(raw);
  await countRedeemAttempt(uid);
  if (!isWellFormedCode(code) || !categoryOfCode(code)) return { status: "unknown" };

  const hash = hashCode(code);
  return db().runTransaction(async (tx) => {
    const ref = db().collection("redemptionCodes").doc(hash);
    const snap = await tx.get(ref);
    if (!snap.exists) return { status: "unknown" };
    const owner = snap.get("redeemedBy") as string | null;
    const madeAt = (snap.get("createdAt") as Timestamp | undefined)?.toDate();
    if (owner !== null && owner !== uid) return { status: "claimed_elsewhere" };
    const categoryId = snap.get("categoryId") as string;
    // Codes made before serial numbers existed get one now (the first time they're registered or asked about).
    const existing = (snap.get("serial") as string | undefined) ?? null;
    const fresh = existing ? null : await nextSerialInTx(tx, categoryId);
    const record = {
      categoryId, productName: (snap.get("productName") as string | null) ?? null,
      woodId: (snap.get("woodId") as string | null) ?? null, madeOn: madeAt ? madeAt.toISOString().slice(0, 10) : null,
      serial: existing ?? fresh!.serial,
    };
    if (fresh) { fresh.claim(); tx.update(ref, { serial: fresh.serial }); }
    if (owner === uid) return { status: "valid", ...record, alreadyYours: true };
    tx.update(ref, { redeemedBy: uid, redeemedAt: FieldValue.serverTimestamp() });
    tx.create(db().collection("collections").doc(hash.slice(0, 24)), {
      ownerUid: uid, ...record, redeemedAt: FieldValue.serverTimestamp(),
    });
    return { status: "valid", ...record, alreadyYours: false };
  });
});

// ─────────────────────────────────── polls ───────────────────────────────────

/**
 * Tallies each vote as it is cast. Votes are created by customers under rules (one per customer, only
 * while the poll is open) but nobody can read the tallies except staff until results are published.
 */
export const onPollVote = onDocumentCreated({ document: "pollVotes/{voteId}", region: REGION }, async (event) => {
  const vote = event.data?.data();
  if (!vote) return;
  const pollId = String(vote.pollId);
  const option = String(vote.option);
  // The rules can't check that the option exists on the poll, so a made-up option is simply not counted.
  const poll = await db().collection("polls").doc(pollId).get();
  const valid = ((poll.get("options") as { id: string }[] | undefined) ?? []).some((o) => o.id === option);
  if (!valid) return;
  await db().collection("pollTallies").doc(pollId).set(
    { counts: { [option]: FieldValue.increment(1) }, total: FieldValue.increment(1), updatedAt: FieldValue.serverTimestamp() },
    { merge: true },
  );
});

/** Staff publish the final counts onto the poll itself, which is the only way customers see results. */
export const adminPublishPollResults = onCall(staffCallable, async (request) => {
  const staffUid = requireAdmin(request.auth);
  const pollId = asString((request.data ?? {}).pollId);
  if (!pollId) throw new HttpsError("invalid-argument", "Choose a poll.");
  const pollRef = db().collection("polls").doc(pollId);
  await db().runTransaction(async (tx) => {
    const poll = await tx.get(pollRef);
    if (!poll.exists) throw new HttpsError("not-found", "No such poll.");
    const tally = await tx.get(db().collection("pollTallies").doc(pollId));
    const counts = (tally.get("counts") as Record<string, number> | undefined) ?? {};
    const options = ((poll.get("options") as { id: string }[] | undefined) ?? []).map((o) => ({ ...o, votes: counts[o.id] ?? 0 }));
    tx.update(pollRef, { options, resultsPublished: true, resultsPublishedAt: FieldValue.serverTimestamp() });
    tx.create(db().collection("adminAuditLogs").doc(), { action: "poll.publishResults", by: staffUid, pollId, at: FieldValue.serverTimestamp() });
  });
  return { ok: true };
});

// ─────────────────────────────────── push ───────────────────────────────────
// Push is opt-in per category. The phone subscribes to the "news" / "polls" topics only if the customer
// switched that category on, and registers a token (pushTokens/{uid}) so order updates can reach them.
// A push never contains private details: an order push says only that the status changed.

type PushKind = "news" | "polls" | "orders";

async function sendToTopic(topic: PushKind, title: string, body: string, data: Record<string, string>) {
  // Data-only: the app builds the notification itself, so the customer's own switches and the lock-screen privacy apply.
  await getMessaging().send({
    topic, data: { type: topic, category: topic, title, body, ...data },
    android: { priority: "normal" },
  });
}

/** Sends a push for each published, not-yet-announced item whose time has come. */
async function pushDueAnnouncements(onlyId?: string) {
  const col = db().collection("announcements");
  const due = onlyId
    ? [await col.doc(onlyId).get()].filter((d) => d.exists)
    : (await col.where("status", "==", "published").where("pushed", "==", false).limit(20).get()).docs;
  for (const doc of due) {
    const d = doc.data()!;
    const publishAt = (d.publishAt as Timestamp | undefined)?.toMillis() ?? Infinity;
    if (d.status !== "published" || d.sendPush !== true || d.pushed !== false || publishAt > Date.now()) continue;
    // Claim it first, so two overlapping runs never send twice.
    const claimed = await db().runTransaction(async (tx) => {
      const fresh = await tx.get(doc.ref);
      if (fresh.get("pushed") !== false) return false;
      tx.update(doc.ref, { pushed: true, pushedAt: FieldValue.serverTimestamp() });
      return true;
    });
    if (!claimed) continue;
    await sendToTopic("news", String(d.title ?? "Woodimension"), String(d.body ?? "").slice(0, 140), { id: doc.id });
  }
}

export const onAnnouncementWritten = onDocumentWritten({ document: "announcements/{id}", region: REGION }, async (event) => {
  if (!event.data?.after.exists) return;
  await pushDueAnnouncements(event.params.id);
});

/** Catches announcements that were scheduled for later. */
export const pushScheduledNews = onSchedule({ schedule: "every 15 minutes", region: REGION }, async () => {
  await pushDueAnnouncements();
});

export const onPollCreated = onDocumentCreated({ document: "polls/{pollId}", region: REGION }, async (event) => {
  const poll = event.data?.data();
  if (!poll || poll.sendPush !== true) return;
  await sendToTopic("polls", "New poll", String(poll.title ?? "Have your say").slice(0, 100), { id: event.params.pollId });
});

/** A customer-visible order update reaches that one customer, if they've allowed order notifications. */
export const onOrderEvent = onDocumentCreated({ document: "orderEvents/{eventId}", region: REGION }, async (event) => {
  const e = event.data?.data();
  if (!e || e.visibility !== "customer" || e.from === null || e.from === undefined) return; // the first "submitted" entry isn't news
  const push = orderPush(String(e.status));
  if (!push) return;
  const token = (await db().collection("pushTokens").doc(String(e.ownerUid)).get()).get("token");
  if (typeof token !== "string") return;
  try {
    await getMessaging().send({
      token, data: { type: "orders", category: push.category, title: push.title, body: push.body, orderId: String(e.orderId) },
      android: { priority: "high" },
    });
  } catch (err) {
    // An uninstalled app leaves a dead token behind: forget it.
    if ((err as { code?: string }).code === "messaging/registration-token-not-registered") {
      await db().collection("pushTokens").doc(String(e.ownerUid)).delete();
    } else throw err;
  }
});
