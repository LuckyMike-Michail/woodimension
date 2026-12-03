import { getApps } from "firebase-admin/app";
import { getAuth } from "firebase-admin/auth";
import { FieldValue, getFirestore, Timestamp } from "firebase-admin/firestore";
import { onCall } from "firebase-functions/v2/https";
import { onSchedule } from "firebase-functions/v2/scheduler";
import { REGION, requireAdmin, staffCallable } from "./security.js";
import { computeTrends, type OrderFacts, type Trends } from "./trends.js";

const db = () => getFirestore(getApps()[0]);

/**
 * Business counts for Studio's Cloud monitor: how many orders, open conversations, products and so on. These are totals
 * about Woodimension's own records. Nothing here measures what a customer does in the app, and nothing identifies anyone.
 */
export async function computeStats(): Promise<Record<string, number>> {
  const count = async (q: FirebaseFirestore.Query) => (await q.count().get()).data().count;
  const orders = db().collection("orders");
  const [ordersTotal, ordersPending, ordersInProduction, ordersDone, supportOpen, productsPublished, newsPublished, polls, codesMade, codesRegistered] = await Promise.all([
    count(orders),
    count(orders.where("status", "in", ["submitted", "under_review", "awaiting_customer"])),
    count(orders.where("status", "in", ["approved", "material_preparation", "engraving", "finishing", "quality_inspection"])),
    count(orders.where("status", "in", ["collected", "completed"])),
    count(db().collection("supportTickets").where("status", "==", "open")),
    count(db().collection("products").where("status", "==", "published")),
    count(db().collection("announcements").where("status", "==", "published")),
    count(db().collection("polls")),
    count(db().collection("redemptionCodes")),
    count(db().collection("redemptionCodes").where("redeemedBy", "!=", null)),
  ]);
  return { ordersTotal, ordersPending, ordersInProduction, ordersDone, supportOpen, productsPublished, newsPublished, polls, codesMade, codesRegistered };
}

const asDate = (v: unknown): Date | null => (v instanceof Timestamp ? v.toDate() : null);

/** Trends from the orders' own dates, statuses and product ids (only those fields are read). */
export async function loadTrends(now = new Date()): Promise<Trends> {
  const [orders, products] = await Promise.all([
    db().collection("orders").select("createdAt", "updatedAt", "status", "productId").get(),
    db().collection("products").select("name").get(),
  ]);
  const facts: OrderFacts[] = [];
  for (const d of orders.docs) {
    const createdAt = asDate(d.get("createdAt"));
    if (!createdAt) continue;
    facts.push({ createdAt, updatedAt: asDate(d.get("updatedAt")) ?? createdAt, status: String(d.get("status") ?? ""), productId: String(d.get("productId") ?? "") });
  }
  const names: Record<string, string> = {};
  for (const p of products.docs) if (typeof p.get("name") === "string") names[p.id] = p.get("name");
  return computeTrends(facts, now, names);
}

async function writeStats(): Promise<Record<string, number>> {
  const [counts, trends] = await Promise.all([computeStats(), loadTrends()]);
  await Promise.all([
    db().collection("adminStats").doc("latest").set({ counts, at: FieldValue.serverTimestamp() }),
    db().collection("adminStats").doc("trends").set({ ...trends, at: FieldValue.serverTimestamp() }),
  ]);
  return counts;
}

/** Once a day, so Studio always has recent numbers without anything running on a customer's phone. */
export const collectStats = onSchedule({ schedule: "every 24 hours", region: REGION }, async () => { await writeStats(); });

/** "Update now" in Studio's Cloud monitor. Staff only. */
export const adminRefreshStats = onCall(staffCallable, async (request) => {
  requireAdmin(request.auth);
  return { counts: await writeStats() };
});

/**
 * Who has staff access: the accounts carrying the admin claim (set only with scripts/set-admin.mjs). Studio's Security
 * screen shows this list so an unexpected staff account stands out. Customer accounts are skipped and nothing about
 * them is returned or stored.
 */
export const adminListStaff = onCall(staffCallable, async (request) => {
  requireAdmin(request.auth);
  const staff: { uid: string; email: string | null; name: string | null; lastSignIn: string | null; created: string | null }[] = [];
  let pageToken: string | undefined;
  do {
    const page = await getAuth(getApps()[0]).listUsers(1000, pageToken);
    for (const u of page.users) {
      if (u.customClaims?.["admin"] !== true) continue;
      staff.push({
        uid: u.uid, email: u.email ?? null, name: u.displayName ?? null,
        lastSignIn: u.metadata.lastSignInTime ? new Date(u.metadata.lastSignInTime).toISOString() : null,
        created: u.metadata.creationTime ? new Date(u.metadata.creationTime).toISOString() : null,
      });
    }
    pageToken = page.pageToken;
  } while (pageToken);
  return { staff, appCheckEnforced: staffCallable.enforceAppCheck };
});
