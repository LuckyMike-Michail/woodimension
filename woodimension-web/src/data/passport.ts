import { categoryByPrefix } from './catalogue'

export interface Passport {
  /** The private registration code printed on the certificate. Never shown on shares. */
  code: string
  categoryId: string
  product: string
  addedAt: string
  status: 'Unverified local record' | 'Verified by Woodimension'
  /** Public ID for the passport, e.g. WDP-LOCAL-7KQ2, safe to show and share. */
  localId: string
  favourite: boolean
  /** From Woodimension when the code was checked: the public serial, the wood and the day it was made. */
  serial?: string
  wood?: string
  madeOn?: string
}

export const VERIFIED = 'Verified by Woodimension' as const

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
  const extra = {
    ...(typeof r.serial === 'string' && r.serial ? { serial: r.serial } : {}),
    ...(typeof r.wood === 'string' && r.wood ? { wood: r.wood } : {}),
    ...(typeof r.madeOn === 'string' && r.madeOn ? { madeOn: r.madeOn } : {}),
  }
  const status = r.status === VERIFIED ? VERIFIED : 'Unverified local record'
  if ('error' in parsed) return { code: r.code.toUpperCase(), categoryId: '', product: 'Unrecognised code', addedAt, status, localId, favourite, ...extra }
  return { ...parsed, addedAt, status, localId, favourite, ...extra }
}
