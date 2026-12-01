import { describe, expect, it } from "vitest";
import { orderPush } from "../src/pushText.js";

const STATUSES = ["submitted", "under_review", "awaiting_customer", "approved", "material_preparation", "engraving", "finishing",
  "quality_inspection", "ready_for_collection", "shipped", "collected", "completed", "declined", "cancelled"];

describe("order push text", () => {
  it("maps statuses to the customer's own notification categories", () => {
    expect(orderPush("approved")?.category).toBe("design_approval");
    expect(orderPush("awaiting_customer")?.category).toBe("changes_requested");
    expect(orderPush("engraving")?.category).toBe("manufacturing");
    expect(orderPush("ready_for_collection")?.category).toBe("ready_for_collection");
  });
  it("stays quiet for statuses the customer caused or that aren't news", () => {
    for (const s of ["submitted", "under_review", "cancelled", "collected", "completed"]) expect(orderPush(s)).toBeUndefined();
  });
  it("never puts a price, product name or reference in a push", () => {
    for (const s of STATUSES) { const p = orderPush(s); if (p) expect(`${p.title} ${p.body}`).not.toMatch(/€|WDO-|\d{2,}/); }
  });
});
