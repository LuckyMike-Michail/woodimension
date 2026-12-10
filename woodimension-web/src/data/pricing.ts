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
export function readyLabel(pieces: number): string | undefined {
  const r = ready.find((s) => pieces <= s.upToPieces)
  if (!r) return undefined
  return r.from === r.to ? `Usually ready in ${r.from} ${r.from === 1 ? 'day' : 'days'}` : `Usually ready in ${r.from}–${r.to} days`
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
