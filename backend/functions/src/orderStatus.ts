import spec from "./order-status.json" with { type: "json" };

/** Every order status id, from the shared spec (backend/spec/order-status.json). */
export type OrderStatus = (typeof spec.statuses)[number]["id"];

export interface TransitionInput {
  priceCents?: unknown;
  currency?: unknown;
  customerMessage?: unknown;
  trackingReference?: unknown;
  estimatedDate?: unknown;
  internalNote?: unknown;
}

export type Validation = { ok: true } | { ok: false; code: "invalid-argument" | "failed-precondition"; message: string };

const ids = new Set<string>(spec.statuses.map((s) => s.id));
const transitions = spec.transitions as Record<string, string[]>;
const requirements = spec.requirements as Record<string, string[]>;

export function isStatus(value: unknown): value is OrderStatus {
  return typeof value === "string" && ids.has(value);
}

export function canTransition(from: OrderStatus, to: OrderStatus): boolean {
  return (transitions[from] ?? []).includes(to);
}

export function isEnded(status: OrderStatus): boolean {
  return (transitions[status] ?? []).length === 0;
}

export function customerCanCancel(status: OrderStatus): boolean {
  return spec.statuses.find((s) => s.id === status)?.customerCanCancel === true;
}

const text = (v: unknown, max: number) => typeof v === "string" && v.trim().length > 0 && v.length <= max;
const isoDate = (v: unknown) => typeof v === "string" && /^\d{4}-\d{2}-\d{2}$/.test(v) && !Number.isNaN(Date.parse(v + "T00:00:00Z"));

/** Checks a move between two statuses, and the details that move needs. Pure: no database. */
export function validateTransition(from: unknown, to: unknown, input: TransitionInput): Validation {
  if (!isStatus(from) || !isStatus(to)) return { ok: false, code: "invalid-argument", message: "Unknown status." };
  if (!canTransition(from, to)) {
    return { ok: false, code: "failed-precondition", message: `An order can't move from ${from} to ${to}.` };
  }
  for (const need of requirements[to] ?? []) {
    switch (need) {
      case "priceCents":
        if (!Number.isInteger(input.priceCents) || (input.priceCents as number) <= 0 || (input.priceCents as number) > 10_000_000) {
          return { ok: false, code: "invalid-argument", message: "A price in whole cents is required to approve." };
        }
        break;
      case "currency":
        if (input.currency !== "EUR") return { ok: false, code: "invalid-argument", message: "Currency must be EUR." };
        break;
      case "customerMessage":
        if (!text(input.customerMessage, 500)) return { ok: false, code: "invalid-argument", message: "A message for the customer is required." };
        break;
      case "trackingReference":
        if (!text(input.trackingReference, 80)) return { ok: false, code: "invalid-argument", message: "A delivery tracking reference is required." };
        break;
    }
  }
  if (input.customerMessage !== undefined && !text(input.customerMessage, 500)) {
    return { ok: false, code: "invalid-argument", message: "The customer message must be 1 to 500 characters." };
  }
  if (input.internalNote !== undefined && !text(input.internalNote, 1000)) {
    return { ok: false, code: "invalid-argument", message: "The internal note must be 1 to 1000 characters." };
  }
  if (input.estimatedDate !== undefined && !isoDate(input.estimatedDate)) {
    return { ok: false, code: "invalid-argument", message: "The estimated date must look like 2026-12-01." };
  }
  if (input.priceCents !== undefined && to !== "approved") {
    return { ok: false, code: "invalid-argument", message: "A price can only be set when approving." };
  }
  return { ok: true };
}
