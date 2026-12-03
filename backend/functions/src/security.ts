import { HttpsError } from "firebase-functions/v2/https";

export const REGION = "europe-west1";

/**
 * Customer calls (send a request, cancel, redeem a code, support): App Check is NOT enforced. The customer app is a
 * sideloaded APK, which can't pass Play Integrity, and the web would need reCAPTCHA, which sends details about the
 * visitor's browser to Google; that breaks Woodimension's no-customer-data promise. These calls are protected by
 * sign-in, server-side checks and per-customer limits instead.
 */
export const customerCallable = { region: REGION, enforceAppCheck: false } as const;

/**
 * Staff calls (Studio only). App Check is enforced once ENFORCE_STAFF_APP_CHECK=true is set for the project
 * (functions/.env.woodimension), which is done only after the owner's Studio phone has been registered
 * (see docs/BACKEND_ARCHITECTURE.md, "App Check for Studio"). Until then a staff call still needs the admin claim.
 */
export const staffAppCheckEnforced = (): boolean => process.env.ENFORCE_STAFF_APP_CHECK === "true";
export const staffCallable = { region: REGION, enforceAppCheck: staffAppCheckEnforced() } as const;

type CallAuth = { uid: string; token: unknown } | undefined;

/** The caller's uid if they carry the server-set admin claim; refused otherwise. */
export function requireAdmin(auth: CallAuth): string {
  if (!auth) throw new HttpsError("unauthenticated", "Sign in first.");
  if ((auth.token as Record<string, unknown>)["admin"] !== true) throw new HttpsError("permission-denied", "Staff only.");
  return auth.uid;
}
