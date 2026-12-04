import { getApps } from "firebase-admin/app";
import { FieldValue, getFirestore, Timestamp } from "firebase-admin/firestore";
import { HttpsError, onCall } from "firebase-functions/v2/https";
import { randomInt } from "node:crypto";
import { categoryOfCode, generateCode, hashCode, isWellFormedCode, normaliseCode } from "./codes.js";
import { countRedeemAttempt, nextSerialInTx } from "./community.js";
import { customerCallable } from "./security.js";

/**
 * Giving a registered piece to someone else.
 *
 * The giver proves the piece is theirs by sending its private certificate code once (as when they registered it);
 * only its hash is used and nothing new about them is stored. The server makes a one-time gift code that lasts
 * GIFT_DAYS. When someone else enters it, they get a NEW certificate code, the giver's code stops working, and the
 * piece moves from the giver's collection to theirs. Gift documents can't be read or written by any app directly.
 */

const db = () => getFirestore(getApps()[0]);
const asString = (v: unknown): string | undefined => (typeof v === "string" ? v : undefined);

export const GIFT_DAYS = 14;
const GIFT_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
const GIFT_PATTERN = /^WDG-[A-HJ-NP-Z2-9]{4}-[A-HJ-NP-Z2-9]{4}$/;

export function generateGiftCode(): string {
  const chars = Array.from({ length: 8 }, () => GIFT_ALPHABET[randomInt(GIFT_ALPHABET.length)]).join("");
  return `WDG-${chars.slice(0, 4)}-${chars.slice(4)}`;
}

export function normaliseGiftCode(raw: string): string {
  const compact = raw.toUpperCase().replace(/[^A-Z0-9]/g, "").replace(/^WDG/, "");
  return compact.length === 8 ? `WDG-${compact.slice(0, 4)}-${compact.slice(4)}` : raw.trim().toUpperCase();
}

const isGiftCode = (code: string): boolean => GIFT_PATTERN.test(code);

type GiftStatus = "waiting" | "accepted" | "cancelled" | "expired";

function statusOf(gift: FirebaseFirestore.DocumentSnapshot): GiftStatus {
  const status = gift.get("status") as GiftStatus;
  const expires = (gift.get("expiresAt") as Timestamp).toMillis();
  return status === "waiting" && expires <= Date.now() ? "expired" : status;
}

function signedIn(request: { auth?: { uid: string } }): string {
  if (!request.auth) throw new HttpsError("unauthenticated", "Sign in first.");
  return request.auth.uid;
}

/** The giver asks for a gift code for one of their pieces. An open code for the same piece is returned again. */
export const offerGift = onCall(customerCallable, async (request) => {
  const uid = signedIn(request);
  const raw = asString((request.data ?? {}).code);
  if (!raw || raw.length > 40) throw new HttpsError("invalid-argument", "Missing the piece's code.");
  const code = normaliseCode(raw);
  if (!isWellFormedCode(code)) throw new HttpsError("invalid-argument", "That isn't a certificate code.");
  const hash = hashCode(code);
  const piece = await db().collection("redemptionCodes").doc(hash).get();
  // Not saying whether a code exists unless it's yours.
  if (!piece.exists || piece.get("redeemedBy") !== uid) throw new HttpsError("permission-denied", "Only the owner of a piece can give it away.");

  const open = await db().collection("gifts").where("codeHash", "==", hash).where("status", "==", "waiting").get();
  const live = open.docs.find((d) => statusOf(d) === "waiting");
  if (live) return { giftCode: live.id, expiresAt: (live.get("expiresAt") as Timestamp).toDate().toISOString() };

  const expiresAt = Timestamp.fromMillis(Date.now() + GIFT_DAYS * 86_400_000);
  for (let attempt = 0; attempt < 5; attempt++) {
    const giftCode = generateGiftCode();
    try {
      await db().collection("gifts").doc(giftCode).create({
        codeHash: hash, fromUid: uid, status: "waiting", createdAt: FieldValue.serverTimestamp(), expiresAt,
      });
      return { giftCode, expiresAt: expiresAt.toDate().toISOString() };
    } catch (e) {
      if ((e as { code?: number }).code === 6) continue; // ALREADY_EXISTS: a (very unlikely) clash, try another
      throw e;
    }
  }
  throw new HttpsError("internal", "Couldn't make a gift code. Please try again.");
});

async function ownGift(uid: string, raw: unknown): Promise<FirebaseFirestore.DocumentSnapshot> {
  const giftCode = normaliseGiftCode(asString(raw) ?? "");
  if (!isGiftCode(giftCode)) throw new HttpsError("invalid-argument", "That isn't a gift code.");
  const gift = await db().collection("gifts").doc(giftCode).get();
  if (!gift.exists || gift.get("fromUid") !== uid) throw new HttpsError("not-found", "No such gift code.");
  return gift;
}

/** The giver checks whether their gift has been received. */
export const giftStatus = onCall(customerCallable, async (request) => {
  const gift = await ownGift(signedIn(request), (request.data ?? {}).giftCode);
  return { status: statusOf(gift) };
});

/** The giver cancels a gift that hasn't been received yet; the piece stays theirs. */
export const cancelGift = onCall(customerCallable, async (request) => {
  const gift = await ownGift(signedIn(request), (request.data ?? {}).giftCode);
  if (statusOf(gift) === "waiting") await gift.ref.update({ status: "cancelled", cancelledAt: FieldValue.serverTimestamp() });
  return { status: statusOf(await gift.ref.get()) };
});

/**
 * Someone enters a gift code. In one transaction: the gift is used up, the giver's certificate code stops working,
 * a new certificate code is made for the new owner, and the collection entry moves. Wrong guesses count towards the
 * same hourly limit as registration codes.
 */
export const receiveGift = onCall(customerCallable, async (request) => {
  const uid = signedIn(request);
  const giftCode = normaliseGiftCode(asString((request.data ?? {}).giftCode) ?? "");
  await countRedeemAttempt(uid);
  if (!isGiftCode(giftCode)) return { status: "unknown" };

  return db().runTransaction(async (tx) => {
    const giftRef = db().collection("gifts").doc(giftCode);
    const gift = await tx.get(giftRef);
    if (!gift.exists) return { status: "unknown" };
    if (gift.get("fromUid") === uid) return { status: "own_gift" };
    const status = statusOf(gift);
    if (status !== "waiting") return { status };

    const oldHash = gift.get("codeHash") as string;
    const oldRef = db().collection("redemptionCodes").doc(oldHash);
    const old = await tx.get(oldRef);
    if (!old.exists || old.get("redeemedBy") !== gift.get("fromUid")) return { status: "unknown" };
    const categoryId = old.get("categoryId") as string;
    // The piece keeps its public serial when it changes hands (one is made now for codes from before serials).
    const oldSerial = (old.get("serial") as string | undefined) ?? null;
    const freshSerial = oldSerial ? null : await nextSerialInTx(tx, categoryId);
    const serial = oldSerial ?? freshSerial!.serial;

    // A fresh certificate code for the new owner (checked not to exist already).
    let newCode = "";
    let newHash = "";
    for (let attempt = 0; attempt < 10 && !newCode; attempt++) {
      const candidate = generateCode(categoryId);
      const hash = hashCode(candidate);
      if (!(await tx.get(db().collection("redemptionCodes").doc(hash))).exists) { newCode = candidate; newHash = hash; }
    }
    if (!newCode || categoryOfCode(newCode) !== categoryId) throw new HttpsError("internal", "Couldn't make a new code. Please try again.");

    const madeAt = (old.get("createdAt") as Timestamp | undefined) ?? null;
    freshSerial?.claim();
    const record = {
      categoryId, serial, productName: (old.get("productName") as string | null) ?? null,
      woodId: (old.get("woodId") as string | null) ?? null, madeOn: madeAt ? madeAt.toDate().toISOString().slice(0, 10) : null,
    };
    tx.create(db().collection("redemptionCodes").doc(newHash), {
      categoryId, serial, productName: record.productName, woodId: record.woodId, batch: old.get("batch") ?? null,
      createdAt: madeAt ?? FieldValue.serverTimestamp(), redeemedBy: uid, redeemedAt: FieldValue.serverTimestamp(), giftedFrom: oldHash,
    });
    // The giver's code no longer belongs to anyone and can't be registered again.
    tx.update(oldRef, { redeemedBy: "gifted", giftedTo: newHash, giftedAt: FieldValue.serverTimestamp() });
    tx.delete(db().collection("collections").doc(oldHash.slice(0, 24)));
    tx.create(db().collection("collections").doc(newHash.slice(0, 24)), { ownerUid: uid, ...record, redeemedAt: FieldValue.serverTimestamp() });
    tx.update(giftRef, { status: "accepted", toUid: uid, acceptedAt: FieldValue.serverTimestamp() });
    return { status: "valid", code: newCode, ...record };
  });
});
