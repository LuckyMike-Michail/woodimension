import { describe, expect, it } from "vitest";
import spec from "../src/order-status.json" with { type: "json" };
import { canTransition, customerCanCancel, isEnded, isStatus, validateTransition } from "../src/orderStatus";

describe("order status machine", () => {
  it("knows the brief's statuses plus the end states", () => {
    for (const id of ["submitted", "under_review", "awaiting_customer", "approved", "material_preparation", "engraving",
      "finishing", "quality_inspection", "ready_for_collection", "shipped", "collected", "completed", "declined", "cancelled"]) {
      expect(isStatus(id), id).toBe(true);
    }
    expect(isStatus("approve")).toBe(false);
    expect(isStatus(7)).toBe(false);
  });
  it("only allows documented moves", () => {
    expect(canTransition("submitted", "under_review")).toBe(true);
    expect(canTransition("submitted", "approved")).toBe(false); // can't skip review
    expect(canTransition("under_review", "approved")).toBe(true);
    expect(canTransition("approved", "engraving")).toBe(false); // materials come first
    expect(canTransition("finishing", "engraving")).toBe(true); // a documented step back
    expect(canTransition("ready_for_collection", "shipped")).toBe(true);
    expect(canTransition("shipped", "completed")).toBe(true);
    expect(canTransition("shipped", "collected")).toBe(false);
  });
  it("ends orders for good", () => {
    for (const end of ["collected", "completed", "declined", "cancelled"] as const) {
      expect(isEnded(end)).toBe(true);
      for (const s of spec.statuses) expect(canTransition(end, s.id as never), `${end} -> ${s.id}`).toBe(false);
    }
  });
  it("lets every status be reached from submitted, and every spec target exists", () => {
    const ids = new Set(spec.statuses.map((s) => s.id));
    for (const [from, tos] of Object.entries(spec.transitions)) {
      expect(ids.has(from), from).toBe(true);
      for (const to of tos) expect(ids.has(to), `${from} -> ${to}`).toBe(true);
    }
    const seen = new Set<string>(["submitted"]);
    const queue = ["submitted"];
    while (queue.length) for (const t of (spec.transitions as Record<string, string[]>)[queue.shift()!]) if (!seen.has(t)) { seen.add(t); queue.push(t); }
    expect([...ids].filter((i) => !seen.has(i))).toEqual([]);
  });
  it("lets a customer cancel only before approval", () => {
    expect(customerCanCancel("submitted")).toBe(true);
    expect(customerCanCancel("awaiting_customer")).toBe(true);
    expect(customerCanCancel("approved")).toBe(false);
    expect(customerCanCancel("engraving")).toBe(false);
  });
});

describe("transition details", () => {
  it("needs a whole-cent price in euro to approve", () => {
    expect(validateTransition("under_review", "approved", {}).ok).toBe(false);
    expect(validateTransition("under_review", "approved", { priceCents: 5.5, currency: "EUR" }).ok).toBe(false);
    expect(validateTransition("under_review", "approved", { priceCents: 500, currency: "USD" }).ok).toBe(false);
    expect(validateTransition("under_review", "approved", { priceCents: -1, currency: "EUR" }).ok).toBe(false);
    expect(validateTransition("under_review", "approved", { priceCents: 500, currency: "EUR" }).ok).toBe(true);
  });
  it("needs a message to decline, cancel or ask the customer", () => {
    expect(validateTransition("under_review", "declined", {}).ok).toBe(false);
    expect(validateTransition("under_review", "declined", { customerMessage: "Too detailed to engrave." }).ok).toBe(true);
    expect(validateTransition("under_review", "awaiting_customer", { customerMessage: " " }).ok).toBe(false);
    expect(validateTransition("under_review", "awaiting_customer", { customerMessage: "Which size do you want?" }).ok).toBe(true);
  });
  it("needs a tracking reference to ship", () => {
    expect(validateTransition("ready_for_collection", "shipped", {}).ok).toBe(false);
    expect(validateTransition("ready_for_collection", "shipped", { trackingReference: "AN123456789IE" }).ok).toBe(true);
  });
  it("only accepts a price when approving, and sane dates and lengths", () => {
    expect(validateTransition("approved", "material_preparation", { priceCents: 100 }).ok).toBe(false);
    expect(validateTransition("approved", "material_preparation", { estimatedDate: "2026-12-01" }).ok).toBe(true);
    expect(validateTransition("approved", "material_preparation", { estimatedDate: "next week" }).ok).toBe(false);
    expect(validateTransition("approved", "material_preparation", { estimatedDate: "2026-13-45" }).ok).toBe(false);
    expect(validateTransition("approved", "material_preparation", { internalNote: "x".repeat(1001) }).ok).toBe(false);
    expect(validateTransition("approved", "material_preparation", { customerMessage: "x".repeat(501) }).ok).toBe(false);
  });
  it("refuses unknown statuses and illegal moves with the right codes", () => {
    expect(validateTransition("nope", "approved", {})).toMatchObject({ ok: false, code: "invalid-argument" });
    expect(validateTransition("submitted", "completed", {})).toMatchObject({ ok: false, code: "failed-precondition" });
  });
});
