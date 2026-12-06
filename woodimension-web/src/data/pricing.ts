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
