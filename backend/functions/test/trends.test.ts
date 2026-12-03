import { describe, expect, it } from "vitest";
import { computeTrends, humanise, weekStart, type OrderFacts } from "../src/trends.js";

const NOW = new Date("2026-12-03T12:00:00Z"); // a Thursday
const at = (iso: string) => new Date(iso);
const order = (created: string, status: string, updated = created, productId = "keychain"): OrderFacts =>
  ({ createdAt: at(created), updatedAt: at(updated), status, productId });

describe("trends from Woodimension's own orders", () => {
  it("weeks start on Monday", () => {
    expect(weekStart(NOW).toISOString()).toBe("2026-11-30T00:00:00.000Z");
    expect(weekStart(at("2026-11-30T00:00:00Z")).toISOString()).toBe("2026-11-30T00:00:00.000Z");
    expect(weekStart(at("2026-12-06T23:59:00Z")).toISOString()).toBe("2026-11-30T00:00:00.000Z");
  });
  it("keeps empty weeks and months as zero, oldest first", () => {
    const t = computeTrends([], NOW);
    expect(t.weeks).toHaveLength(12);
    expect(t.months).toHaveLength(12);
    expect(t.weeks[11]).toEqual({ start: "2026-11-30", requests: 0, finished: 0 });
    expect(t.months[0].start).toBe("2026-01");
    expect(t.months[11].start).toBe("2026-12");
    expect(t.daysToFinish).toEqual({ count: 0, average: null, median: null });
    expect(t.topProducts).toEqual([]);
  });
  it("counts requests by when they came in and finished orders by when they finished", () => {
    const t = computeTrends([
      order("2026-11-20T10:00:00Z", "collected", "2026-12-01T10:00:00Z"), // 11 days
      order("2026-12-01T10:00:00Z", "submitted"),
      order("2026-12-02T10:00:00Z", "completed", "2026-12-03T10:00:00Z"), // 1 day
      order("2026-12-02T11:00:00Z", "cancelled"),
      order("2026-12-02T12:00:00Z", "declined"),
      order("2025-01-01T12:00:00Z", "completed", "2025-01-04T12:00:00Z"), // 3 days, outside the window
    ], NOW);
    expect(t.weeks[11]).toEqual({ start: "2026-11-30", requests: 4, finished: 2 });
    expect(t.weeks[10]).toEqual({ start: "2026-11-23", requests: 0, finished: 0 });
    expect(t.weeks[9]).toEqual({ start: "2026-11-16", requests: 1, finished: 0 });
    expect(t.months[11]).toEqual({ start: "2026-12", requests: 4, finished: 2 });
    expect(t.months[10]).toEqual({ start: "2026-11", requests: 1, finished: 0 });
    expect(t.outcomes).toEqual({ finished: 3, declined: 1, cancelled: 1, open: 1 });
    expect(t.daysToFinish).toEqual({ count: 3, average: 5, median: 3 });
  });
  it("ranks products by requests and names them from the catalogue, or in words", () => {
    const t = computeTrends([
      order("2026-12-01T10:00:00Z", "submitted", undefined, "p1"),
      order("2026-12-01T10:00:00Z", "submitted", undefined, "p1"),
      order("2026-12-01T10:00:00Z", "submitted", undefined, "christmas_ornament"),
    ], NOW, { p1: "Oak coaster" });
    expect(t.topProducts).toEqual([
      { productId: "p1", name: "Oak coaster", count: 2 },
      { productId: "christmas_ornament", name: "Christmas ornament", count: 1 },
    ]);
    expect(humanise("")).toBe("Unknown");
  });
});
