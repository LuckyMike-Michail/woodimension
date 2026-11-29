import { categoryByPrefix } from './catalogue'

export interface Passport {
  /** The private registration code printed on the certificate. Never shown on shares. */
  code: string
  categoryId: string
  product: string
  addedAt: string
  status: 'Unverified local record'
  /** Public ID for the passport, e.g. WDP-LOCAL-7KQ2, safe to show and share. */
  localId: string
  favourite: boolean
}

const ALPHABET = 'ABCDEFGHJKLMNPQRSTUVWXYZ23456789'
export const newPassportId = () => `WDP-LOCAL-${Array.from(crypto.getRandomValues(new Uint8Array(4)), (b) => ALPHABET[b % ALPHABET.length]).join('')}`

/** Printed codes look like WD-BK-7X92: a known category prefix and four letters or digits. */
export function parsePassportCode(input: string): { code: string; categoryId: string; product: string } | { error: string } {
  const cleaned = input.trim().toUpperCase().replace(/\s+/g, '')
  const match = cleaned.match(/^WD-?([A-Z]{2})-?([A-Z0-9]{4})$/)
  if (!match) return { error: 'Codes look like WD-BK-7X92: “WD”, two letters, then four letters or numbers.' }
  const category = categoryByPrefix(match[1])
  if (!category) return { error: `“${match[1]}” isn’t a Woodimension product code. Check the letters after “WD-”.` }
  return { code: `WD-${match[1]}-${match[2]}`, categoryId: category.id, product: category.shortName }
}

/** Accepts records from web 0.1.0 as well as the current shape. */
export function normalizePassport(raw: unknown): Passport | null {
  if (!raw || typeof raw !== 'object') return null
  const r = raw as Record<string, unknown>
  if (typeof r.code !== 'string') return null
  const parsed = parsePassportCode(r.code)
  const addedAt = typeof r.addedAt === 'string' ? r.addedAt : new Date().toISOString()
  const localId = typeof r.localId === 'string' && /^WDP-LOCAL-[A-Z0-9]{4}$/.test(r.localId) ? r.localId : newPassportId()
  const favourite = r.favourite === true
  if ('error' in parsed) return { code: r.code.toUpperCase(), categoryId: '', product: 'Unrecognised code', addedAt, status: 'Unverified local record', localId, favourite }
  return { ...parsed, addedAt, status: 'Unverified local record', localId, favourite }
}
