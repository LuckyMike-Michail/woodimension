/*
 * Woodimension's online service for the web: send a request, read your own orders, cancel one, read the published
 * catalogue. The Firebase library is loaded only when it's first needed, so the site still starts (and works offline)
 * without it. Mirrors the Android app (FirebaseOrderService.kt): each write is one transaction that needs a
 * connection, so nothing is ever queued and then shown as sent; the Firestore rules (backend/firestore.rules) check
 * every field again.
 */
import { categoryById } from '../data/catalogue'
import { newOrderReference, normalizeDesign, type Design } from '../data/design'
import type { OrderEvent, OrderView } from '../data/orders'
import { FIREBASE_WEB_CONFIG } from './firebaseConfig'
import { CANCELLABLE, designToWire, eventFromWire, labsFromWire, noticesFromFlags, orderFromWire, pollFromWire, type OnlineLabsProject, type PollView, type SupportMessageView, type SupportTicketView, type WebNotice } from './mapping'

/** On unless the site was built with VITE_ONLINE=0 (then it behaves as the offline sample-only web did). */
export const ONLINE = import.meta.env.VITE_ONLINE !== '0'
/** Local development against the Firebase emulators (backend/), never the real project. */
const EMULATOR = import.meta.env.VITE_USE_EMULATOR === '1'

export type Result<T> = { ok: true; value: T } | { ok: false; message: string }
const fail = <T = never>(message: string): Result<T> => ({ ok: false, message })

const TIMEOUT_MS = 20_000
const TOO_SOON_MS = 60_000
const OFFLINE = 'Couldn’t reach Woodimension. Check your connection and try again; nothing was sent.'

type Fs = typeof import('firebase/firestore/lite')
interface Context { fs: Fs; db: import('firebase/firestore/lite').Firestore; uid: string | null; auth: import('firebase/auth').Auth }

let signedOut: Promise<Context> | null = null
let signedIn: Promise<Context> | null = null

async function boot(withGuest: boolean): Promise<Context> {
  const [{ initializeApp, getApps }, authLib, fs] = await Promise.all([import('firebase/app'), import('firebase/auth'), import('firebase/firestore/lite')])
  const config = EMULATOR ? { ...FIREBASE_WEB_CONFIG, projectId: 'demo-woodimension' } : FIREBASE_WEB_CONFIG
  const fresh = getApps().length === 0
  const app = getApps()[0] ?? initializeApp(config)
  const db = fs.getFirestore(app)
  const auth = authLib.getAuth(app)
  if (EMULATOR && fresh) {
    authLib.connectAuthEmulator(auth, 'http://127.0.0.1:9099', { disableWarnings: true })
    fs.connectFirestoreEmulator(db, '127.0.0.1', 8080)
  }
  if (!withGuest) return { fs, db, uid: null, auth }
  // A random guest identity (no name, email or phone), kept in this browser: it's what makes the orders yours.
  await auth.authStateReady()
  if (!auth.currentUser) await authLib.signInAnonymously(auth)
  return { fs, db, uid: auth.currentUser!.uid, auth }
}

/** Reading the catalogue needs no identity, so it doesn't create a guest. */
const publicContext = () => (signedOut ??= boot(false).catch((e) => { signedOut = null; throw e }))
const guestContext = () => (signedIn ??= boot(true).catch((e) => { signedIn = null; throw e }))

const withTimeout = <T,>(p: Promise<T>) => Promise.race([p, new Promise<T>((_, reject) => setTimeout(() => reject(Object.assign(new Error('timeout'), { code: 'timeout' })), TIMEOUT_MS))])
const toDate = (v: unknown): Date | undefined => (v && typeof (v as { toDate?: unknown }).toDate === 'function' ? (v as { toDate: () => Date }).toDate() : undefined)

class TooSoon extends Error {}
class CantCancel extends Error {}

/** Words for the person, never a raw error code. */
function describe(e: unknown): string {
  if (e instanceof TooSoon) return 'You’ve just sent a request. Please wait a minute before sending another.'
  if (e instanceof CantCancel) return e.message
  const code = (e as { code?: string })?.code ?? ''
  if (code === 'permission-denied') return 'Woodimension couldn’t accept this. If you’ve just sent a request, please wait a minute and try again.'
  return OFFLINE
}

export async function submitRequest(design: Design, instructions: string): Promise<Result<string>> {
  // Text, or the customer's own photo (never sent: only that there is one).
  if (!design.text.trim() && !design.photo && !(design.backCustom && design.backContent === 'photo' && design.backPhoto)) return fail('Add personalised text or a photo before sending the design.')
  try {
    const { fs, db, uid } = await withTimeout(guestContext())
    if (!uid) return fail(OFFLINE)
    const reference = newOrderReference()
    const userRef = fs.doc(db, 'users', uid)
    const orderRef = fs.doc(db, 'orders', reference)
    const productName = `${categoryById(design.category)?.shortName ?? 'Design'}: ${design.name}`
    await withTimeout(fs.runTransaction(db, async (tx) => {
      const profile = await tx.get(userRef)
      const last = profile.exists() ? toDate(profile.get('lastOrderAt')) : undefined
      if (last && Date.now() - last.getTime() < TOO_SOON_MS) throw new TooSoon()
      if (profile.exists()) tx.update(userRef, { lastOrderAt: fs.serverTimestamp() })
      else tx.set(userRef, { createdAt: fs.serverTimestamp(), lastOrderAt: fs.serverTimestamp() })
      tx.set(orderRef, {
        schemaVersion: 1, reference, ownerUid: uid, clientRequestId: crypto.randomUUID(), status: 'submitted',
        productId: design.category, productName, design: designToWire(design), instructions,
        createdAt: fs.serverTimestamp(), updatedAt: fs.serverTimestamp(),
      })
      tx.set(fs.doc(fs.collection(db, 'orderEvents')), {
        orderId: reference, ownerUid: uid, visibility: 'customer', status: 'submitted', from: null, message: null, at: fs.serverTimestamp(),
      })
    }))
    return { ok: true, value: reference }
  } catch (e) {
    return fail(describe(e))
  }
}

/**
 * Sends a basket (several designs, each with a quantity) as one request, through Woodimension's submitOrder function,
 * which checks every piece. The first piece is also the order's design, for older apps and Studio.
 */
export async function submitBasket(pieces: { design: Design; quantity: number }[], instructions: string): Promise<Result<string>> {
  if (!pieces.length) return fail('The basket is empty.')
  const name = (d: Design) => `${categoryById(d.category)?.shortName ?? 'Design'}: ${d.name}`
  const count = pieces.reduce((n, p) => n + p.quantity, 0)
  const kinds = [...new Set(pieces.map((p) => categoryById(p.design.category)?.shortName ?? 'Design'))].join(', ')
  const first = pieces[0].design
  const r = await callFunction<{ reference: string }>('submitOrder', {
    clientRequestId: crypto.randomUUID(), productId: first.category, productName: `${count} pieces: ${kinds}`.slice(0, 120),
    design: designToWire(first), instructions,
    items: pieces.map((p) => ({ productId: p.design.category, productName: name(p.design).slice(0, 120), design: designToWire(p.design), quantity: p.quantity })),
  })
  return r.ok ? { ok: true, value: r.value.reference } : r
}

/** This guest's own orders, straight from the server (offline is an error, never a stale answer dressed up as fresh). */
export async function myOrders(): Promise<Result<OrderView[]>> {
  try {
    const { fs, db, uid } = await withTimeout(guestContext())
    if (!uid) return fail(OFFLINE)
    const [orders, events] = await withTimeout(Promise.all([
      fs.getDocs(fs.query(fs.collection(db, 'orders'), fs.where('ownerUid', '==', uid), fs.orderBy('updatedAt', 'desc'))),
      fs.getDocs(fs.query(fs.collection(db, 'orderEvents'), fs.where('ownerUid', '==', uid), fs.where('visibility', '==', 'customer'), fs.orderBy('at'))),
    ]))
    const byOrder = new Map<string, OrderEvent[]>()
    for (const d of events.docs) {
      const data = d.data()
      const event = eventFromWire(data, toDate)
      if (event && typeof data.orderId === 'string') byOrder.set(data.orderId, [...(byOrder.get(data.orderId) ?? []), event])
    }
    const list = orders.docs.map((d) => orderFromWire(d.id, d.data(), byOrder.get(d.id) ?? [], toDate, normalizeDesign)).filter((o): o is OrderView => !!o)
    return { ok: true, value: list }
  } catch (e) {
    return fail(describe(e))
  }
}

/** Withdraws a request that Woodimension hasn't approved yet. If it has moved on in the meantime, nothing changes. */
export async function cancelOrder(reference: string): Promise<Result<true>> {
  try {
    const { fs, db, uid } = await withTimeout(guestContext())
    if (!uid) return fail(OFFLINE)
    const orderRef = fs.doc(db, 'orders', reference)
    await withTimeout(fs.runTransaction(db, async (tx) => {
      const current = await tx.get(orderRef)
      const from = current.get('status')
      if (!current.exists() || current.get('ownerUid') !== uid) throw new CantCancel('This isn’t one of your requests.')
      if (!(CANCELLABLE as readonly unknown[]).includes(from)) throw new CantCancel('Woodimension has already started on this order, so it can’t be cancelled here.')
      tx.update(orderRef, { status: 'cancelled', updatedAt: fs.serverTimestamp() })
      tx.set(fs.doc(fs.collection(db, 'orderEvents')), {
        orderId: reference, ownerUid: uid, visibility: 'customer', status: 'cancelled', from, message: 'Cancelled by you.', at: fs.serverTimestamp(),
      })
    }))
    return { ok: true, value: true }
  } catch (e) {
    return fail(describe(e))
  }
}

/** The fields of a published product the apps use (the rest, like timestamps, isn't kept). */
export type ProductRow = { id: string; data: Record<string, unknown> }
const PRODUCT_FIELDS = ['status', 'categoryId', 'name', 'summary', 'description', 'priceFromCents', 'priceToCents', 'dimensions', 'customisations', 'availability'] as const

/** The products Woodimension has published (anyone may read those, and only those), as stored. */
export async function publishedProducts(): Promise<Result<ProductRow[]>> {
  try {
    const { fs, db } = await withTimeout(publicContext())
    const snap = await withTimeout(fs.getDocs(fs.query(fs.collection(db, 'products'), fs.where('status', '==', 'published'))))
    return { ok: true, value: snap.docs.map((d) => ({ id: d.id, data: Object.fromEntries(PRODUCT_FIELDS.filter((f) => f in d.data()).map((f) => [f, d.data()[f]])) })) }
  } catch (e) {
    return fail(describe(e))
  }
}

// ───────────────────────── news and polls (Phase 3) ─────────────────────────

/** The news posts Woodimension has published and whose time has come, as stored. */
export async function publishedNews(): Promise<Result<{ id: string; data: Record<string, unknown> }[]>> {
  try {
    const { fs, db } = await withTimeout(publicContext())
    // A minute early, so a browser whose clock runs a little fast isn't refused by the rule `publishAt <= request.time`.
    const notAfter = new Date(Date.now() - 60_000)
    const snap = await withTimeout(fs.getDocs(fs.query(fs.collection(db, 'announcements'), fs.where('status', '==', 'published'), fs.where('publishAt', '<=', notAfter))))
    const keep = ['status', 'title', 'tag', 'summary', 'body', 'featured']
    return { ok: true, value: snap.docs.map((d) => ({ id: d.id, data: Object.fromEntries(keep.filter((k) => k in d.data()).map((k) => [k, d.data()[k]])) })) }
  } catch (e) {
    return fail(describe(e))
  }
}

/** Open polls, and closed ones whose results were published, each with this browser's own vote (if any). */
export async function livePolls(): Promise<Result<PollView[]>> {
  try {
    const { fs, db, uid } = await withTimeout(guestContext())
    if (!uid) return fail(OFFLINE)
    const snap = await withTimeout(fs.getDocs(fs.query(fs.collection(db, 'polls'), fs.orderBy('closesAt', 'desc'), fs.limit(20))))
    const now = new Date()
    const polls = await Promise.all(snap.docs.map(async (d) => {
      const mine = await fs.getDoc(fs.doc(db, 'pollVotes', `${d.id}_${uid}`))
      return pollFromWire(d.id, d.data(), mine.exists() ? (mine.get('option') as string) : undefined, now, toDate)
    }))
    return { ok: true, value: polls.filter((p): p is PollView => !!p) }
  } catch (e) {
    return fail(describe(e))
  }
}

/** One vote each: the vote's id is `pollId_uid`, so a second vote is a refused re-create. */
export async function castVote(pollId: string, option: string): Promise<Result<true>> {
  try {
    const { fs, db, uid } = await withTimeout(guestContext())
    if (!uid) return fail(OFFLINE)
    await withTimeout(fs.setDoc(fs.doc(db, 'pollVotes', `${pollId}_${uid}`), { pollId, option, createdAt: fs.serverTimestamp() }))
    return { ok: true, value: true }
  } catch (e) {
    if ((e as { code?: string })?.code === 'permission-denied') return fail('You’ve already voted in this poll, or it has just closed.')
    return fail(describe(e))
  }
}


// ───────────────────── notices, Labs and support (Phase 4) ─────────────────────

/** The cards staff switched on in Studio (maintenance, a notice). A plain download; sends nothing about the person. */
export async function liveNotices(): Promise<Result<WebNotice[]>> {
  try {
    const { fs, db } = await withTimeout(publicContext())
    const snap = await withTimeout(fs.getDocs(fs.collection(db, 'featureFlags')))
    return { ok: true, value: noticesFromFlags(Object.fromEntries(snap.docs.map((d) => [d.id, d.data()]))) }
  } catch (e) {
    return fail(describe(e))
  }
}

/** The Labs projects staff published. */
export async function labsProjects(): Promise<Result<OnlineLabsProject[]>> {
  try {
    const { fs, db } = await withTimeout(publicContext())
    const snap = await withTimeout(fs.getDocs(fs.query(fs.collection(db, 'labsProjects'), fs.where('published', '==', true))))
    const rows = snap.docs.map((d) => ({ order: typeof d.get('sortOrder') === 'number' ? (d.get('sortOrder') as number) : 0, p: labsFromWire(d.id, d.data()) }))
    return { ok: true, value: rows.filter((r) => r.p).sort((a, b) => a.order - b.order).map((r) => r.p as OnlineLabsProject) }
  } catch (e) {
    return fail(describe(e))
  }
}

/** Looks for an existing guest identity WITHOUT creating one: opening Help & support must not make an account. */
async function peekUid(): Promise<string | null> {
  const [{ initializeApp, getApps }, authLib] = await Promise.all([import('firebase/app'), import('firebase/auth')])
  const config = EMULATOR ? { ...FIREBASE_WEB_CONFIG, projectId: 'demo-woodimension' } : FIREBASE_WEB_CONFIG
  const auth = authLib.getAuth(getApps()[0] ?? initializeApp(config))
  await auth.authStateReady()
  return auth.currentUser?.uid ?? null
}

/** This browser's conversations with Woodimension. With no guest identity yet there are none, and nothing is created. */
export async function supportTickets(): Promise<Result<SupportTicketView[]>> {
  try {
    const uid = await withTimeout(peekUid())
    if (!uid) return { ok: true, value: [] }
    const { fs, db } = await withTimeout(guestContext())
    const snap = await withTimeout(fs.getDocs(fs.query(fs.collection(db, 'supportTickets'), fs.where('ownerUid', '==', uid), fs.orderBy('updatedAt', 'desc'))))
    return { ok: true, value: snap.docs.map((d) => ({ id: d.id, kind: String(d.get('kind') ?? 'other'), subject: String(d.get('subject') ?? ''), open: d.get('status') !== 'closed', updated: toDate(d.get('updatedAt')) })) }
  } catch (e) {
    return fail((e as { code?: string })?.code === 'failed-precondition' ? 'Woodimension is still getting ready. Your earlier conversations will show in a few minutes; you can already write a new message.' : describe(e))
  }
}

export async function supportMessages(ticketId: string): Promise<Result<SupportMessageView[]>> {
  try {
    const { fs, db } = await withTimeout(guestContext())
    const snap = await withTimeout(fs.getDocs(fs.query(fs.collection(db, 'supportTickets', ticketId, 'messages'), fs.orderBy('at'))))
    return { ok: true, value: snap.docs.map((d) => ({ id: d.id, fromStaff: d.get('author') === 'staff', text: String(d.get('text') ?? ''), at: toDate(d.get('at')) })) }
  } catch (e) {
    return fail(describe(e))
  }
}

const FUNCTIONS_URL = EMULATOR ? 'http://127.0.0.1:5001/demo-woodimension/europe-west1' : 'https://europe-west1-woodimension.cloudfunctions.net'

/** Calls one of Woodimension's callable functions with plain HTTPS (the callable protocol), signed in as this browser's guest. */
async function callFunction<T>(name: string, data: Record<string, unknown>): Promise<Result<T>> {
  try {
    const { auth } = await withTimeout(guestContext())
    const token = await auth.currentUser?.getIdToken()
    if (!token) return fail(OFFLINE)
    const res = await withTimeout(fetch(`${FUNCTIONS_URL}/${name}`, { method: 'POST', headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${token}` }, body: JSON.stringify({ data }) }))
    const body = (await res.json().catch(() => ({}))) as { result?: T; error?: { status?: string; message?: string } }
    if (res.ok && body.result !== undefined) return { ok: true, value: body.result }
    const status = body.error?.status
    if (status === 'RESOURCE_EXHAUSTED' || status === 'INVALID_ARGUMENT') return fail(body.error?.message ?? 'Woodimension couldn’t take that.')
    if (status === 'PERMISSION_DENIED') return fail(body.error?.message ?? 'Only the owner of a piece can do that.')
    if (status === 'NOT_FOUND') return fail(name.includes('Gift') ? 'Woodimension has no record of that gift code.' : 'That conversation isn’t there any more.')
    return fail(OFFLINE)
  } catch {
    return fail(OFFLINE)
  }
}

/** Checks a certificate code with Woodimension and registers it to this browser's guest (like the app). */
export function redeemCode(code: string): Promise<Result<import('./mapping').CertificateAnswer>> {
  return callFunction('redeemCode', { code })
}

/** Receives a gift: the giver's piece becomes this browser's, with a new private code. */
export function receiveGift(giftCode: string): Promise<Result<import('./mapping').CertificateAnswer>> {
  return callFunction('receiveGift', { giftCode })
}

export type GiftState = 'waiting' | 'accepted' | 'cancelled' | 'expired'

/** Makes a one-time gift code for a piece this browser registered. The private code is sent once to prove it's yours. */
export function offerGift(code: string): Promise<Result<{ giftCode: string; expiresAt: string }>> {
  return callFunction('offerGift', { code })
}

/** Has the gift been received yet? */
export function giftStatus(giftCode: string): Promise<Result<{ status: GiftState }>> {
  return callFunction('giftStatus', { giftCode })
}

/** Cancels a gift that hasn't been received; the piece stays yours. */
export function cancelGift(giftCode: string): Promise<Result<{ status: GiftState }>> {
  return callFunction('cancelGift', { giftCode })
}

/** Starts a conversation (no [ticketId], with a subject) or adds to one. Only the typed text is sent. */
export function sendSupport(ticketId: string | null, kind: string, subject: string, text: string): Promise<Result<{ ticketId: string }>> {
  return callFunction('sendSupportMessage', ticketId ? { ticketId, text: text.trim() } : { kind, subject: subject.trim(), text: text.trim() })
}

/** Deletes a conversation and every message in it. */
export function deleteSupport(ticketId: string): Promise<Result<{ ok: boolean }>> {
  return callFunction('deleteSupportTicket', { ticketId })
}
