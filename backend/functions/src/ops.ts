import { getApps } from "firebase-admin/app";
import { FieldValue, getFirestore } from "firebase-admin/firestore";
import { HttpsError, onCall } from "firebase-functions/v2/https";
import { onSchedule } from "firebase-functions/v2/scheduler";

const REGION = "europe-west1";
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

async function writeStats(): Promise<Record<string, number>> {
  const counts = await computeStats();
  await db().collection("adminStats").doc("latest").set({ counts, at: FieldValue.serverTimestamp() });
  return counts;
}

/** Once a day, so Studio always has recent numbers without anything running on a customer's phone. */
export const collectStats = onSchedule({ schedule: "every 24 hours", region: REGION }, async () => { await writeStats(); });

/** "Update now" in Studio's Cloud monitor. Staff only. */
export const adminRefreshStats = onCall({ region: REGION, enforceAppCheck: false }, async (request) => {
  if (!request.auth) throw new HttpsError("unauthenticated", "Sign in first.");
  if ((request.auth.token as unknown as Record<string, unknown>)["admin"] !== true) throw new HttpsError("permission-denied", "Staff only.");
  return { counts: await writeStats() };
});
