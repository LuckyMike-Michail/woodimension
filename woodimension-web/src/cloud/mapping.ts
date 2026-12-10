/*
 * Turns what Woodimension's online backend stores (backend/firestore.rules, backend/spec/order-status.json)
 * into the web app's own models, and the other way round. Pure (no Firebase imports, and only type imports from the
 * rest of the app), so it is checked on its own by `npm run check:cloud`.
 *
 * It mirrors the Android app (CloudOrderMapper.kt, WireFormat.kt, CloudProductMapper.kt) so a request sent from the
 * web looks exactly like one sent from the app, and an order reads the same on both.
 */
import type { Design } from '../data/design'

// Kept here, not imported, because scripts/check-cloud.mjs runs this file in Node on its own (types only from other files).
const PHOTO_SENT_SEPARATELY = 'sent-by-customer'
const hasPhoto = (d: Design) => !!d.photo
const hasBackPhoto = (d: Design) => d.category === 'keychain' && d.backCustom && d.backContent === 'photo' && !!d.backPhoto
import type { IssueId, OrderEvent, OrderView } from '../data/orders'
import type { Category, Product } from '../data/catalogue'

/** What a customer's own cancel writes on the timeline (app, website and server all use these words). */
export const CUSTOMER_CANCEL_NOTE = 'Cancelled by you.'

/** Letters and digits that can't be mistaken for each other (shared/.../PickupCode.kt). */
const PICKUP_SECRET = /^[ABCDEFGHJKLMNPQRSTUVWXYZ23456789]{8}$/

/** The pickup QR code's text: `WDO-AB12-CD34/K7P2M9QX` (or just the reference if there's no valid secret yet). */
export function pickupCodeText(reference: string, secret: unknown): string {
  return reference.trim() + (typeof secret === 'string' && PICKUP_SECRET.test(secret) ? `/${secret}` : '')
}

/** A backend status as the web shows it: an index into STAGES, and sometimes an issue on top of it. */
export interface Shown { stage?: number; issue?: IssueId }

/** Index into STAGES (data/orders.ts). */
const STAGE = { submitted: 0, under_review: 1, approved: 2, material_preparation: 3, engraving: 4, finishing: 5, quality_inspection: 6, ready_for_collection: 7, collected: 8 } as const

export function shown(status: unknown): Shown | null {
  switch (status) {
    case 'submitted': return { stage: STAGE.submitted }
    case 'under_review': return { stage: STAGE.under_review }
    // Woodimension asked the customer something: still under review, with a "changes requested" note.
    case 'awaiting_customer': return { stage: STAGE.under_review, issue: 'changes_requested' }
    case 'approved': return { stage: STAGE.approved }
    case 'material_preparation': return { stage: STAGE.material_preparation }
    case 'engraving': return { stage: STAGE.engraving }
    case 'finishing': return { stage: STAGE.finishing }
    case 'quality_inspection': return { stage: STAGE.quality_inspection }
    case 'ready_for_collection': return { stage: STAGE.ready_for_collection }
    // There is no "shipped" stage in the tracker yet: it's the ready stage, and the message says it's on its way.
    case 'shipped': return { stage: STAGE.ready_for_collection }
    case 'collected': case 'completed': return { stage: STAGE.collected }
    // These end the order; the stage it ended at comes from its history.
    case 'declined': return { issue: 'declined' }
    case 'cancelled': return { issue: 'cancelled' }
    default: return null
  }
}

/** The statuses a customer can cancel from (the Firestore rules enforce the same). */
export const CANCELLABLE = ['submitted', 'under_review', 'awaiting_customer'] as const
export const canCancelStatus = (status: unknown) => (CANCELLABLE as readonly unknown[]).includes(status)

/** The design the way the backend (and the Android app) stores it. */
export function designToWire(d: Design): Record<string, unknown> {
  return {
    reference: d.reference,
    name: d.name,
    product: d.category,
    wood: d.wood,
    shape: d.shape,
    ...(d.category === 'keychain' ? { pieceSize: d.pieceSize } : {}),
    ...(d.category === 'keychain' && d.backCustom
      ? { back: { logoSide: d.backLogoSide, content: d.backContent === 'photo' && !hasBackPhoto(d) ? 'text' : d.backContent, text: d.backText, font: d.backFont, size: d.backTextSize, picture: d.backPicture } }
      : {}),
    pattern: d.pattern,
    // Only THAT there is a photo, and its size: the photo itself never leaves this browser.
    engraving: { text: d.text, font: d.font, size: d.size, depth: d.depth, offsetX: 0, offsetY: 0, ...(hasPhoto(d) ? { photo: d.photoSize } : {}) },
    complete: d.text.trim().length > 0 || hasPhoto(d),
    updatedAt: d.updated,
  }
}

type Fields = Record<string, unknown>
const isMap = (v: unknown): v is Fields => !!v && typeof v === 'object' && !Array.isArray(v)

/** A stored design as the raw object the web's `normalizeDesign` reads. Null if it isn't a design map. */
export function designFromWireRaw(wire: unknown, id: string): Fields | null {
  if (!isMap(wire)) return null
  const engraving = isMap(wire.engraving) ? wire.engraving : {}
  return {
    id, reference: wire.reference, name: wire.name, category: wire.product, wood: wire.wood, shape: wire.shape, pieceSize: wire.pieceSize,
    ...(isMap(wire.back) ? {
      backCustom: true, backLogoSide: wire.back.logoSide, backContent: wire.back.content, backText: wire.back.text,
      backFont: wire.back.font, backTextSize: wire.back.size, backPicture: wire.back.picture,
      backPhoto: wire.back.content === 'photo' ? PHOTO_SENT_SEPARATELY : '',
    } : {}),
    pattern: wire.pattern, text: engraving.text, font: engraving.font, size: engraving.size, depth: engraving.depth,
    photo: typeof engraving.photo === 'string' ? PHOTO_SENT_SEPARATELY : '', photoSize: engraving.photo,
    updated: wire.updatedAt,
  }
}

/** One customer-visible timeline entry. */
export function eventFromWire(data: Fields, toDate: (v: unknown) => Date | undefined): OrderEvent | null {
  const s = shown(data.status)
  if (!s) return null
  const message = typeof data.message === 'string' && data.message.trim() ? data.message : undefined
  return { stage: s.stage, issue: s.issue, at: toDate(data.at) ?? new Date(0), message }
}

/**
 * @param events this order's customer-visible events, oldest first.
 * @param normalize the web's `normalizeDesign`, which fills in anything missing and drops what it can't read.
 */
export function orderFromWire(
  id: string, data: Fields, events: OrderEvent[], toDate: (v: unknown) => Date | undefined, normalize: (raw: unknown) => Design | null,
): OrderView | null {
  const s = shown(data.status)
  const submittedAt = toDate(data.createdAt)
  const design = normalize(designFromWireRaw(data.design, `online-${id}`))
  if (!s || !submittedAt || !design) return null
  // Declined or cancelled: the stage it had reached when it ended.
  const stage = s.stage ?? [...events].reverse().find((e) => e.stage !== undefined && !e.issue)?.stage ?? 0
  const tracking = typeof data.trackingReference === 'string' && data.trackingReference.trim() ? `Tracking reference: ${data.trackingReference}.` : ''
  // Only Woodimension's own words: the note a customer's cancel leaves on the timeline isn't a message from them.
  const latest = [...events].reverse().find((e) => e.message && e.message !== CUSTOMER_CANCEL_NOTE)?.message ?? (typeof data.message === 'string' ? data.message : '')
  const message = [latest, data.status === 'shipped' ? 'Your piece is on its way.' : '', tracking].filter(Boolean).join(' ')
  const estimated = typeof data.estimatedCollection === 'string' && /^\d{4}-\d{2}-\d{2}$/.test(data.estimatedCollection)
    ? new Date(`${data.estimatedCollection}T12:00:00`) : undefined
  const items = Array.isArray(data.items)
    ? data.items.flatMap((raw, i) => {
      if (!isMap(raw)) return []
      const d = normalize(designFromWireRaw(raw.design, `online-${id}-${i}`))
      return d ? [{ design: d, quantity: typeof raw.quantity === 'number' ? Math.max(1, Math.round(raw.quantity)) : 1 }] : []
    })
    : undefined
  return {
    reference: typeof data.reference === 'string' ? data.reference : id,
    design,
    ...(items && items.length ? { items } : {}),
    productName: typeof data.productName === 'string' && data.productName.trim() ? data.productName : design.name,
    stage,
    issue: s.issue,
    submittedAt,
    estimatedCollection: estimated && !Number.isNaN(estimated.getTime()) ? estimated : undefined,
    priceCents: typeof data.priceCents === 'number' ? data.priceCents : undefined,
    instructions: typeof data.instructions === 'string' ? data.instructions : '',
    message: message || undefined,
    events,
    updatedAt: toDate(data.updatedAt) ?? submittedAt,
    sample: false,
    online: true,
    canCancel: canCancelStatus(data.status),
    pickupCode: data.status === 'ready_for_collection' ? pickupCodeText(typeof data.reference === 'string' ? data.reference : id, data.pickupSecret) : undefined,
  }
}

/** What Woodimension says about a certificate code (redeemCode) or a gift code (receiveGift). */
export interface CertificateAnswer {
  status: string
  categoryId?: string
  productName?: string | null
  woodId?: string | null
  madeOn?: string | null
  serial?: string | null
  alreadyYours?: boolean
  /** Only from a gift: the new private code that's now yours. */
  code?: string
}

/** The words for a registration answer other than "valid". */
export function registrationProblem(status: string): string {
  switch (status) {
    case 'claimed_elsewhere': return 'This code is already registered to someone else. If it’s yours, ask Woodimension in Help & support.'
    case 'unknown': return 'Woodimension doesn’t recognise this code. Check it against the certificate.'
    default: return 'Woodimension couldn’t check this code just now. Try again in a moment.'
  }
}

/** The words for a gift answer other than "valid". */
export function giftProblem(status: string): string {
  switch (status) {
    case 'own_gift': return 'That’s your own gift code. Give it to the person receiving the piece.'
    case 'accepted': return 'This gift has already been received.'
    case 'cancelled': return 'The giver cancelled this gift.'
    case 'expired': return 'This gift code has expired. Ask the giver for a new one.'
    default: return 'Woodimension doesn’t recognise this gift code. Check it and try again.'
  }
}

/** Gift codes look like WDG-AB12-CD34 (typing is forgiving). */
export function normaliseGiftCode(input: string): string | null {
  const compact = input.toUpperCase().replace(/[^A-Z0-9]/g, '')
  return /^WDG[A-Z0-9]{8}$/.test(compact) ? `WDG-${compact.slice(3, 7)}-${compact.slice(7)}` : null
}

/** "€4.50 – €6" style price from whole cents (euros without cents when whole, like the app). */
export function euros(cents: number): string {
  return cents % 100 === 0 ? `€${cents / 100}` : `€${Math.floor(cents / 100)}.${String(cents % 100).padStart(2, '0')}`
}

/**
 * A product Woodimension published (Woodimension Studio), as the web's own product. Null for anything the web
 * can't understand (not published, unknown category, no name or sensible price): skipped, never guessed.
 */
export function productFromWire(id: string, data: Fields, categories: readonly Category[]): Product | null {
  if (data.status !== 'published') return null
  const category = categories.find((c) => c.id === data.categoryId)
  const name = typeof data.name === 'string' ? data.name.trim() : ''
  const from = data.priceFromCents
  const to = data.priceToCents
  if (!category || !name || typeof from !== 'number' || typeof to !== 'number' || from <= 0 || to < from) return null
  const summary = typeof data.summary === 'string' ? data.summary.trim() : ''
  const description = typeof data.description === 'string' ? data.description.trim() : ''
  const suffix = category.priceSuffix ?? ''
  const options = Array.isArray(data.customisations) ? data.customisations.filter((o): o is string => typeof o === 'string' && o.trim() !== '') : []
  return {
    id,
    category: category.id,
    name,
    tagline: summary || description.split('\n')[0] || '',
    description: description || summary,
    options,
    priceLabel: (from === to ? euros(from) : `${euros(from)} – ${euros(to)}`) + suffix,
    startingPriceLabel: `From ${euros(from)}${suffix}`,
    seasonal: false,
    limited: data.availability === 'limited_edition',
    soldOut: data.availability === 'sold_out',
    dimensions: typeof data.dimensions === 'string' && data.dimensions.trim() ? data.dimensions.trim() : undefined,
  }
}

// ───────────────────────── news and polls (Phase 3) ─────────────────────────

/** A news post Woodimension published, as the web shows it (mirrors CloudCommunityMapper.kt on Android). */
export interface NewsPost { id: string; title: string; tag: string; summary: string; body: string; featured: boolean }

const text = (v: unknown): string => (typeof v === 'string' ? v.trim() : '')

export function newsFromWire(id: string, data: Record<string, unknown>): NewsPost | null {
  if (data.status !== 'published') return null
  const title = text(data.title)
  const body = text(data.body)
  if (!title || !body) return null
  return { id, title, tag: text(data.tag) || 'News', summary: text(data.summary) || body.split('\n')[0].slice(0, 160), body, featured: data.featured === true }
}

export interface PollView { id: string; title: string; description: string; options: { id: string; label: string; votes?: number }[]; closesAt: Date; open: boolean; resultsPublished: boolean; myVote?: string }

/**
 * A poll as customers see it. Counts appear only once staff publish results; a poll that closed without published
 * results is left out; fewer than two options is skipped rather than guessed.
 */
export function pollFromWire(id: string, data: Record<string, unknown>, myVote: string | undefined, now: Date, toDate: (v: unknown) => Date | undefined): PollView | null {
  const title = text(data.title)
  const closesAt = toDate(data.closesAt)
  if (!title || !closesAt) return null
  const published = data.resultsPublished === true
  const open = now < closesAt
  if (!open && !published) return null
  const options = (Array.isArray(data.options) ? data.options : []).flatMap((raw): PollView['options'] => {
    const o = raw as Record<string, unknown> | null
    const optionId = o && typeof o.id === 'string' ? o.id : ''
    const label = o ? text(o.label) : ''
    if (!optionId || !label) return []
    return [{ id: optionId, label, ...(published ? { votes: typeof o!.votes === 'number' ? o!.votes : 0 } : {}) }]
  })
  if (options.length < 2) return null
  return { id, title, description: text(data.description), options, closesAt, open, resultsPublished: published, myVote: options.some((o) => o.id === myVote) ? myVote : undefined }
}

// ───────────────────── notices, Labs and support (Phase 4) ─────────────────────
// Everything here is only read, or written by the person pressing Send. Nothing about them is collected.

/** A card on Home because staff switched something on in Studio. Mirrors RemoteSettings.kt on Android (the web has no app-version card). */
export interface WebNotice { key: 'maintenance' | 'notice'; title: string; text: string }

export function noticesFromFlags(flags: Record<string, Record<string, unknown>>): WebNotice[] {
  const on = (id: string) => flags[id]?.enabled === true
  const text = (id: string) => (typeof flags[id]?.text === 'string' ? (flags[id].text as string).trim().slice(0, 300) : '')
  const cards: WebNotice[] = []
  if (on('maintenanceMode')) cards.push({ key: 'maintenance', title: 'Paused for a short while', text: text('maintenanceMode') || 'Woodimension’s online features are paused for a short while. Everything on this device still works.' })
  if (on('notice') && text('notice')) cards.push({ key: 'notice', title: 'From Woodimension', text: text('notice') })
  return cards
}

export interface OnlineLabsProject { id: string; title: string; status: 'Planned' | 'Exploring' | 'Prototype' | 'Testing'; summary: string; details: string }
const LAB_STATUSES = ['Planned', 'Exploring', 'Prototype', 'Testing'] as const

/** A Labs project staff published. Unknown stage, no title or not published: skipped, never guessed. */
export function labsFromWire(id: string, data: Record<string, unknown>): OnlineLabsProject | null {
  if (data.published !== true) return null
  const title = text(data.title)
  const status = LAB_STATUSES.find((s) => s === data.status)
  if (!title || !status) return null
  return { id: `cloud-${id}`, title, status, summary: text(data.summary), details: text(data.details) }
}

export const SUPPORT_KINDS = [['question', 'Question'], ['bug', 'Something’s wrong'], ['suggestion', 'Feature request'], ['order', 'My order'], ['other', 'Something else']] as const
export const SUPPORT_SUBJECT_MAX = 140
export const SUPPORT_TEXT_MAX = 2000

/** The same checks the server makes, so the page can say what's wrong before anything is sent. [subject] is null when replying. */
export function checkSupport(subject: string | null, body: string): string | null {
  if (!body.trim()) return 'Write your message first.'
  if (body.trim().length > SUPPORT_TEXT_MAX) return `Messages can be at most ${SUPPORT_TEXT_MAX} characters.`
  if (subject !== null && subject.trim().length < 2) return 'Give it a short subject, like “Question about my order”.'
  if (subject !== null && subject.trim().length > SUPPORT_SUBJECT_MAX) return `The subject can be at most ${SUPPORT_SUBJECT_MAX} characters.`
  return null
}

export interface SupportTicketView { id: string; kind: string; subject: string; open: boolean; updated?: Date }
export interface SupportMessageView { id: string; fromStaff: boolean; text: string; at?: Date }
