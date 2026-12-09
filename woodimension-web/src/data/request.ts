import { products } from './catalogue'
import { DEPTHS, FONTS, hasBackPhoto, hasPhoto, normalizeDesign, PATTERNS, PHOTO_SIZES, SHAPES, SIZES, type Design } from './design'

/**
 * A manufacturing request, as in the Android app (ManufacturingRequest in data/model/Orders.kt).
 * Woodimension Web has no service to send it to, so a request is a clearly labelled sample kept
 * in this browser, like the app's demo build: it never reaches Woodimension and never moves on.
 */
export interface SampleRequest {
  id: string
  reference: string
  /** The design as it was when the request was made. */
  design: Design
  instructions: string
  /** ISO timestamp. */
  sentAt: string
}

/** Longest instructions allowed (ManufacturingRequest.MAX_INSTRUCTIONS). */
export const MAX_INSTRUCTIONS = 300

/** The catalogue product a design is for: the source of its name and price range. */
export const productFor = (design: Design) => products.find((p) => p.category === design.category)

/** What must be fixed before a design can be requested (DesignReviewUiState.problems). */
export function requestProblems(design: Design): string[] {
  const problems: string[] = []
  // With a photo, text is optional.
  if (!design.text.trim() && !hasPhoto(design) && !hasBackPhoto(design)) problems.push('Add personalised text or a photo.')
  if (design.category === 'keychain' && design.backCustom && design.backContent === 'photo' && !hasBackPhoto(design)) problems.push('Add a photo for the back, or choose text or a picture for it.')
  if (design.wood !== 'birch') problems.push('Choose a wood that’s available now.')
  return problems
}

const labelOf = (list: readonly { id: string; label: string }[], id: string) => list.find((o) => o.id === id)?.label ?? id

/** Every customisation, in the order the app lists them. */
export function customisationRows(design: Design): [string, string][] {
  return [
    ['Shape', labelOf(SHAPES, design.shape)],
    ['Text', design.text.trim() || 'None'],
    ['Font', labelOf(FONTS, design.font)],
    ['Pattern', labelOf(PATTERNS, design.pattern)],
    ['Text size', labelOf(SIZES, design.size)],
    ['Engraving depth', labelOf(DEPTHS, design.depth)],
    ...(hasPhoto(design) ? [['Photo', `Your photo, size ${labelOf(PHOTO_SIZES, design.photoSize)} (you send it to Woodimension yourself)`] as [string, string]] : []),
    ...(hasBackPhoto(design) ? [['Back', 'Your photo opposite the logo (you send it to Woodimension yourself)'] as [string, string]] : []),
  ]
}

export function normalizeRequest(raw: unknown): SampleRequest | null {
  if (!raw || typeof raw !== 'object') return null
  const r = raw as Record<string, unknown>
  const design = normalizeDesign(r.design)
  if (!design || typeof r.id !== 'string' || typeof r.reference !== 'string' || !/^WDO-[A-Z0-9]{4}-[A-Z0-9]{4}$/.test(r.reference)) return null
  return {
    id: r.id,
    reference: r.reference,
    design,
    instructions: typeof r.instructions === 'string' ? r.instructions.slice(0, MAX_INSTRUCTIONS) : '',
    sentAt: typeof r.sentAt === 'string' ? r.sentAt : '',
  }
}
