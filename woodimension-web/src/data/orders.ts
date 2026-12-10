import { categoryById } from './catalogue'
import { newDesign, type Design, type PatternId, type ShapeId } from './design'
import { productFor, type SampleRequest } from './request'

/*
 * Orders, as in the Android app (data/model/Orders.kt). Only Woodimension moves an order along;
 * the web never advances one by itself. With no Woodimension service, the web shows the app's
 * demo sample orders plus the sample requests made in this browser.
 */

/** The normal path from request to collection, in order (OrderStage). */
export const STAGES = [
  { id: 'submitted', label: 'Design submitted', description: 'Your request has been sent to Woodimension.' },
  { id: 'under_review', label: 'Design under review', description: 'Woodimension is checking the design and whether it can be made.' },
  { id: 'approved', label: 'Design approved', description: 'The design, how it’s made and the final price are confirmed.' },
  { id: 'material_preparation', label: 'Material preparation', description: 'The wood is being selected and cut to size.' },
  { id: 'engraving', label: 'Laser engraving or cutting', description: 'Your design is being laser engraved and cut.' },
  { id: 'finishing', label: 'Sanding and finishing', description: 'Edges are sanded and the surface finished by hand.' },
  { id: 'quality_inspection', label: 'Quality inspection', description: 'Every detail is checked before it’s ready.' },
  { id: 'ready_for_collection', label: 'Ready for collection', description: 'Your piece is ready to collect.' },
  { id: 'collected', label: 'Collected and completed', description: 'Collected. Enjoy your piece!' },
] as const
const APPROVED = 2
const READY = 7
const COLLECTED = 8

/** Something outside the normal path (OrderIssue). Declined and Cancelled end the order. */
export const ISSUES = {
  changes_requested: { label: 'Changes requested', ends: false },
  delayed: { label: 'Production delayed', ends: false },
  declined: { label: 'Request declined', ends: true },
  cancelled: { label: 'Order cancelled', ends: true },
} as const
export type IssueId = keyof typeof ISSUES

/** How My Orders groups orders (OrderCategory; Drafts are saved designs, in the collection). */
export const CATEGORIES = ['Awaiting approval', 'Active orders', 'Ready for collection', 'Completed', 'Cancelled or declined'] as const
export type OrderCategory = (typeof CATEGORIES)[number]

export interface OrderEvent { stage?: number; issue?: IssueId; at: Date; message?: string }

export interface OrderView {
  reference: string
  design: Design
  /** A basket's pieces (several designs in one request); absent for one design. */
  items?: { design: Design; quantity: number }[]
  productName: string
  /** Index into STAGES. */
  stage: number
  issue?: IssueId
  submittedAt: Date
  estimatedCollection?: Date
  priceCents?: number
  instructions: string
  message?: string
  events: OrderEvent[]
  updatedAt: Date
  /** From the app's demo samples (true) or a request made in this browser (false). */
  sample: boolean
  /** The browser request this came from, so it can be withdrawn. */
  requestId?: string
  /** Read from Woodimension's online service (a real request), not a sample. */
  online?: boolean
  /** The customer can still cancel it (until Woodimension approves it). */
  canCancel?: boolean
  /** What the pickup QR code holds, once it's ready to collect: the reference and its one-time pickup secret. */
  pickupCode?: string
}

export const categoryOf = (o: OrderView): OrderCategory =>
  o.issue && ISSUES[o.issue].ends ? 'Cancelled or declined'
    : o.stage === COLLECTED ? 'Completed'
    : o.stage === READY ? 'Ready for collection'
    : o.stage < APPROVED ? 'Awaiting approval'
    : 'Active orders'

export const statusLabel = (o: OrderView) => (o.issue ? ISSUES[o.issue].label : STAGES[o.stage].label)
export const isConfirmedOrder = (o: OrderView) => o.stage >= APPROVED && !(o.issue && ISSUES[o.issue].ends)
export const priceLabel = (cents?: number) => (cents === undefined ? undefined : `€${Math.floor(cents / 100)}.${String(cents % 100).padStart(2, '0')}`)

/** A request made in this browser, shown as an order waiting at "Design submitted". */
export function requestAsOrder(r: SampleRequest): OrderView {
  const at = new Date(r.sentAt || Date.now())
  const product = productFor(r.design)
  return {
    reference: r.reference, design: r.design, productName: `${categoryById(r.design.category)?.shortName ?? product?.name ?? 'Design'}: ${r.design.name}`,
    stage: 0, submittedAt: at, instructions: r.instructions, updatedAt: at, sample: false, requestId: r.id,
    message: 'Web preview: this request stays in this browser. A real one would now wait for Woodimension to review it.',
    events: [{ stage: 0, at }],
  }
}

const DAY = 86_400_000
function sampleDesign(name: string, category: Design['category'], shape: ShapeId, text: string, reference: string, pattern: PatternId = 'none'): Design {
  return { ...newDesign(category), id: `sample-${reference}`, name, shape, text, pattern, reference }
}

/** The six sample orders of the Android demo build (data/remote/DemoServices.kt), dated from now. */
export function sampleOrders(now = Date.now()): OrderView[] {
  const day = (n: number) => new Date(now - n * DAY)
  const date = (n: number) => new Date(now + n * DAY)
  const steps = (upTo: number, from: number) => STAGES.slice(0, upTo + 1).map((_, i) => ({ stage: i, at: day(from - i * 2) }))
  const orders: Omit<OrderView, 'updatedAt' | 'sample' | 'instructions'>[] = [
    {
      reference: 'WDO-SAMP-RVW2', design: sampleDesign('Reading bookmark', 'bookmark', 'arch_bookmark', 'READ MORE', 'WDD-SAMP-BK2A', 'leaves'),
      productName: 'Bookmark: Reading bookmark', stage: 1, issue: 'changes_requested', submittedAt: day(3),
      message: 'Sample message: could the text be one size larger? Small letters can blur on an arched bookmark.',
      events: [{ stage: 0, at: day(3) }, { stage: 1, at: day(2) }, { issue: 'changes_requested', at: new Date(day(2).getTime() + 3 * 3_600_000), message: 'Could the text be one size larger?' }],
    },
    {
      reference: 'WDO-SAMP-ENGR', design: sampleDesign('Initials keychain', 'keychain', 'hexagon', 'SM', 'WDD-SAMP-KC5B', 'stars'),
      productName: 'Keychain: Initials keychain', stage: 4, submittedAt: day(6), estimatedCollection: date(4), priceCents: 600,
      message: 'Sample message: your keychain is on the laser now.',
      events: [{ stage: 0, at: day(6) }, { stage: 1, at: day(5) }, { stage: 2, at: day(4), message: 'Design approved. Final price confirmed.' }, { stage: 3, at: day(2) }, { stage: 4, at: day(1) }],
    },
    {
      reference: 'WDO-SAMP-DLAY', design: sampleDesign('Kitchen coaster', 'coaster', 'circle', 'HOME', 'WDD-SAMP-CO3C', 'waves'),
      productName: 'Coaster: Kitchen coaster', stage: 5, issue: 'delayed', submittedAt: day(9), estimatedCollection: date(6), priceCents: 500,
      message: 'Sample message: finishing is taking a day longer so the surface dries evenly.',
      events: [{ stage: 0, at: day(9) }, { stage: 1, at: day(8) }, { stage: 2, at: day(7) }, { stage: 3, at: day(5) }, { stage: 4, at: day(4) }, { stage: 5, at: day(2) }, { issue: 'delayed', at: day(1), message: 'Finishing needs one more day.' }],
    },
    {
      reference: 'WDO-SAMP-RDY4', design: sampleDesign('Name tag', 'keychain', 'tag', 'AOIFE', 'WDD-SAMP-KC4D'),
      productName: 'Keychain: Name tag', stage: READY, submittedAt: day(14), estimatedCollection: date(0), priceCents: 500,
      message: 'Sample message: ready! Bring your order reference when you collect.', events: steps(READY, 14),
    },
    {
      reference: 'WDO-SAMP-DONE', design: sampleDesign('Gift coaster', 'coaster', 'hexagon', 'M & D', 'WDD-SAMP-CO5E', 'border'),
      productName: 'Coaster: Gift coaster', stage: COLLECTED, submittedAt: day(30), estimatedCollection: date(-12), priceCents: 400, events: steps(COLLECTED, 30),
    },
    {
      reference: 'WDO-SAMP-DCLN', design: sampleDesign('Long quote', 'bookmark', 'bookmark', 'NEVER STOP READING', 'WDD-SAMP-BK6F'),
      productName: 'Bookmark: Long quote', stage: 1, issue: 'declined', submittedAt: day(20),
      message: 'Sample message: this text is too long to engrave clearly across a bookmark. Try a shorter quote.',
      events: [{ stage: 0, at: day(20) }, { stage: 1, at: day(19) }, { issue: 'declined', at: day(18), message: 'Text too long to engrave clearly.' }],
    },
  ]
  return orders.map((o) => ({ ...o, instructions: '', sample: true, updatedAt: o.events.at(-1)?.at ?? o.submittedAt }))
}

export const formatDate = (d: Date) => d.toLocaleDateString(undefined, { day: 'numeric', month: 'short', year: 'numeric' })
export const formatDateTime = (d: Date) => d.toLocaleString(undefined, { dateStyle: 'medium', timeStyle: 'short' })
