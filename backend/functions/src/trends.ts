/**
 * Trends for Studio, worked out from Woodimension's own order records only: how many requests came in each week and
 * month, how many were finished, how long a finished order took, and which products are asked for most. Nothing here
 * comes from tracking what a customer does in the app, and the result names no one: only counts and product names.
 */

export interface OrderFacts {
  createdAt: Date;
  /** When the order last moved. For a finished order this is when it was collected or completed. */
  updatedAt: Date;
  status: string;
  productId: string;
}

export interface Period { start: string; requests: number; finished: number }
export interface Trends {
  weeks: Period[];
  months: Period[];
  daysToFinish: { count: number; average: number | null; median: number | null };
  outcomes: { finished: number; declined: number; cancelled: number; open: number };
  topProducts: { productId: string; name: string; count: number }[];
}

export const FINISHED = ["collected", "completed"];
const DAY = 86_400_000;

const isoDate = (d: Date) => d.toISOString().slice(0, 10);
/** Monday 00:00 UTC of the week containing [d]. */
export function weekStart(d: Date): Date {
  const midnight = Date.UTC(d.getUTCFullYear(), d.getUTCMonth(), d.getUTCDate());
  const sinceMonday = (new Date(midnight).getUTCDay() + 6) % 7;
  return new Date(midnight - sinceMonday * DAY);
}
const monthKey = (d: Date) => d.toISOString().slice(0, 7);

/** A product id as words when the catalogue has no name for it: "christmas_ornament" -> "Christmas ornament". */
export function humanise(id: string): string {
  const words = id.replace(/[_-]+/g, " ").trim();
  return words ? words[0].toUpperCase() + words.slice(1) : "Unknown";
}

export function computeTrends(orders: OrderFacts[], now: Date, productNames: Record<string, string> = {}, weeks = 12, months = 12): Trends {
  // Empty buckets first, so quiet weeks show as 0 rather than disappearing.
  const thisWeek = weekStart(now).getTime();
  const weekBuckets = new Map<string, Period>();
  for (let i = weeks - 1; i >= 0; i--) {
    const start = isoDate(new Date(thisWeek - i * 7 * DAY));
    weekBuckets.set(start, { start, requests: 0, finished: 0 });
  }
  const monthBuckets = new Map<string, Period>();
  for (let i = months - 1; i >= 0; i--) {
    const start = monthKey(new Date(Date.UTC(now.getUTCFullYear(), now.getUTCMonth() - i, 1)));
    monthBuckets.set(start, { start, requests: 0, finished: 0 });
  }

  const durations: number[] = [];
  const outcomes = { finished: 0, declined: 0, cancelled: 0, open: 0 };
  const perProduct = new Map<string, number>();

  for (const o of orders) {
    const finished = FINISHED.includes(o.status);
    const week = weekBuckets.get(isoDate(weekStart(o.createdAt)));
    if (week) week.requests++;
    const month = monthBuckets.get(monthKey(o.createdAt));
    if (month) month.requests++;
    if (finished) {
      outcomes.finished++;
      const w = weekBuckets.get(isoDate(weekStart(o.updatedAt)));
      if (w) w.finished++;
      const m = monthBuckets.get(monthKey(o.updatedAt));
      if (m) m.finished++;
      const days = (o.updatedAt.getTime() - o.createdAt.getTime()) / DAY;
      if (days >= 0) durations.push(days);
    } else if (o.status === "declined") outcomes.declined++;
    else if (o.status === "cancelled") outcomes.cancelled++;
    else outcomes.open++;
    perProduct.set(o.productId, (perProduct.get(o.productId) ?? 0) + 1);
  }

  durations.sort((a, b) => a - b);
  const round1 = (n: number) => Math.round(n * 10) / 10;
  const median = durations.length === 0 ? null
    : durations.length % 2 === 1 ? durations[(durations.length - 1) / 2]
    : (durations[durations.length / 2 - 1] + durations[durations.length / 2]) / 2;

  const topProducts = [...perProduct.entries()]
    .sort((a, b) => b[1] - a[1] || a[0].localeCompare(b[0]))
    .slice(0, 5)
    .map(([productId, count]) => ({ productId, name: productNames[productId] ?? humanise(productId), count }));

  return {
    weeks: [...weekBuckets.values()],
    months: [...monthBuckets.values()],
    daysToFinish: {
      count: durations.length,
      average: durations.length ? round1(durations.reduce((a, b) => a + b, 0) / durations.length) : null,
      median: median === null ? null : round1(median),
    },
    outcomes,
    topProducts,
  };
}
