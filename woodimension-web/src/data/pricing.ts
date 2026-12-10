/**
 * Woodimension's real prices, from the same file the Android app and Studio read
 * (designkit/src/main/resources/pricing.json): change them there.
 */
import pricing from '../../../designkit/src/main/resources/pricing.json'

export type PieceSizeId = 'small' | 'medium' | 'large'

export const PIECE_SIZES: { id: PieceSizeId; label: string }[] = [
  { id: 'small', label: 'Small' }, { id: 'medium', label: 'Medium' }, { id: 'large', label: 'Large' },
]

const k = pricing.keychain as { sizes: Record<string, number>; shapeExtra: Record<string, number>; bothSidesExtra: number }

/** A keychain's price in euro: its size, plus extra for some shapes (and for engraving both sides). */
export function keychainPrice(size: PieceSizeId, shape: string, bothSides = false): number {
  return (k.sizes[size] ?? 0) + (k.shapeExtra[shape] ?? 0) + (bothSides ? k.bothSidesExtra : 0)
}

export const euros = (v: number) => (Number.isInteger(v) ? `€${v}` : `€${v.toFixed(2)}`)

/** Several pieces in one request (pricing.json multiPiece / readyDays, as the app's MultiPiece): every piece counts. */
const multi = ((pricing as { multiPiece?: { fromPieces: number; percentOff: number }[] }).multiPiece ?? [])
const ready = ((pricing as { readyDays?: { upToPieces: number; from: number; to: number }[] }).readyDays ?? []).slice().sort((a, b) => a.upToPieces - b.upToPieces)

export const percentOff = (pieces: number) => Math.min(90, Math.max(0, ...multi.filter((s) => pieces >= s.fromPieces).map((s) => s.percentOff)))
export const nextStep = (pieces: number) => multi.filter((s) => s.fromPieces > pieces).sort((a, b) => a.fromPieces - b.fromPieces)[0]
const slow = (pricing as { slow?: { categories: string[]; from: number; to: number } }).slow
export const isSlow = (category: string) => !!slow?.categories.includes(category)
const dayLabel = (a: number, b: number) => (a === b ? `Usually ready in ${a} ${a === 1 ? 'day' : 'days'}` : `Usually ready in ${a}–${b} days`)

/** How long [pieces] pieces usually take; longer if any of [categories] is a slow product (wall art, desk organisers). */
export function readyLabel(pieces: number, categories: string[] = []): string | undefined {
  const r = ready.find((s) => pieces <= s.upToPieces)
  let days = r ? [r.from, r.to] : undefined
  if (slow && categories.some(isSlow)) days = days ? [Math.max(days[0], slow.from), Math.max(days[1], slow.to)] : [slow.from, slow.to]
  return days && dayLabel(days[0], days[1])
}

/** For a request mixing slow products with others: they can be ready separately (as the app's MultiPiece.separateNote). */
export function separateNote(pieces: { category: string; quantity: number }[]): string | undefined {
  const quick = pieces.filter((p) => !isSlow(p.category))
  if (quick.length === pieces.length || quick.length === 0) return undefined
  const q = readyLabel(quick.reduce((n, p) => n + p.quantity, 0))
  return q && `Wall art and desk organisers take longer, so they can be ready separately: the rest is ${q.charAt(0).toLowerCase()}${q.slice(1)}.`
}

const products = ((pricing as { products?: Record<string, number> }).products ?? {})
const photoExtra = (pricing as { photoExtra?: number }).photoExtra ?? 0

/**
 * A design's real price in euro (keychains by size; every other product by shape, plus the photo extra when the
 * customer's photo is engraved on the front), or undefined if this shape has no price (coasters, bookmarks).
 */
export function designPrice(d: { category: string; shape: string; pieceSize: PieceSizeId; backCustom: boolean; photo: string }): number | undefined {
  if (d.category === 'keychain') return keychainPrice(d.pieceSize, d.shape, d.backCustom)
  const base = products[d.shape]
  if (base === undefined) return undefined
  return base + (d.photo ? photoExtra : 0)
}

/** [total] less the multi-piece discount for [pieces] pieces, rounded to 10 cents (as the app). */
export const discounted = (total: number, pieces: number) => Math.round(total * (100 - percentOff(pieces)) / 10) / 10
