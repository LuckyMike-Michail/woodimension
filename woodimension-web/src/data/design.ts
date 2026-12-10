import { PIECE_SIZES, type PieceSizeId } from './pricing'

export const LOGO_SIDES = [
  { id: 'left', label: 'Left' }, { id: 'top', label: 'Top' }, { id: 'right', label: 'Right' }, { id: 'bottom', label: 'Bottom' },
] as const
export type LogoSideId = (typeof LOGO_SIDES)[number]['id']
/** A plain back: just the small logo badge. */
const PLAIN_BACK = { backCustom: false, backLogoSide: 'left', backContent: 'text', backText: '', backFont: 'rounded', backTextSize: 'm', backPicture: 'heart', backPhoto: '' } as const
import { categoryById, isStudioCategory, type StudioCategory } from './catalogue'

/** Option lists mirror app/src/main/java/com/woodimension/app/data/model/Design.kt. */
export const SHAPES = [
  { id: 'tag', label: 'Rounded tag', categories: ['keychain'] },
  { id: 'circle', label: 'Circle', categories: ['keychain', 'coaster'] },
  { id: 'hexagon', label: 'Hexagon', categories: ['keychain', 'coaster'] },
  { id: 'shield', label: 'Shield', categories: ['keychain'] },
  { id: 'heart', label: 'Heart', categories: ['keychain'] },
  { id: 'flower', label: 'Flower', categories: ['keychain', 'coaster'] },
  { id: 'square', label: 'Soft square', categories: ['coaster'] },
  { id: 'bookmark', label: 'Classic', categories: ['bookmark'] },
  { id: 'arch_bookmark', label: 'Arched', categories: ['bookmark'] },
  { id: 'controller', label: 'Controller', categories: ['gaming_decor'] },
  { id: 'pixel_heart', label: 'Pixel heart', categories: ['gaming_decor'] },
  { id: 'mountains', label: 'Mountains', categories: ['wall_art'] },
  { id: 'skyline', label: 'City skyline', categories: ['wall_art'] },
  { id: 'plaque', label: 'Classic', categories: ['name_stand'] },
  { id: 'arch_plaque', label: 'Arched top', categories: ['name_stand'] },
  { id: 'bauble', label: 'Bauble', categories: ['christmas_ornament'] },
  { id: 'star', label: 'Star', categories: ['christmas_ornament'] },
  { id: 'tree', label: 'Tree', categories: ['christmas_ornament'] },
  { id: 'phone_panel', label: 'Classic', categories: ['phone_stand'] },
  { id: 'hanging_sign', label: 'Hanging', categories: ['mini_sign'] },
  { id: 'standing_sign', label: 'Standing', categories: ['mini_sign'] },
  { id: 'frame_landscape', label: 'Landscape', categories: ['photo_frame'] },
  { id: 'frame_portrait', label: 'Portrait', categories: ['photo_frame'] },
  { id: 'organiser', label: 'Classic', categories: ['desk_organiser'] },
] as const
export type ShapeId = (typeof SHAPES)[number]['id']

/** width: rough average character width in em, used to shrink long engravings so they stay on the piece. */
export const FONTS = [
  { id: 'rounded', label: 'Rounded', stack: "ui-rounded, 'SF Pro Rounded', 'Arial Rounded MT Bold', 'Varela Round', 'DM Sans Variable', sans-serif", weight: 700, width: 0.64 },
  { id: 'classic', label: 'Classic serif', stack: "'Fraunces Variable', Georgia, 'Times New Roman', serif", weight: 600, width: 0.66 },
  { id: 'modern', label: 'Modern sans', stack: "'DM Sans Variable', 'Helvetica Neue', Arial, sans-serif", weight: 500, width: 0.6 },
  { id: 'typewriter', label: 'Typewriter', stack: "'Courier New', Courier, ui-monospace, monospace", weight: 700, width: 0.62 },
  { id: 'script', label: 'Script', stack: "'Segoe Script', 'Brush Script MT', 'Snell Roundhand', 'Apple Chancery', cursive", weight: 400, width: 0.68 },
] as const
export type FontId = (typeof FONTS)[number]['id']

export const PATTERNS = [
  { id: 'none', label: 'None' }, { id: 'border', label: 'Border' }, { id: 'stars', label: 'Stars' },
  { id: 'leaves', label: 'Leaves' }, { id: 'waves', label: 'Waves' }, { id: 'dots', label: 'Dots' },
] as const
export type PatternId = (typeof PATTERNS)[number]['id']

export const SIZES = [
  { id: 's', label: 'S', scale: 0.72 }, { id: 'm', label: 'M', scale: 1 }, { id: 'l', label: 'L', scale: 1.3 }, { id: 'xl', label: 'XL', scale: 1.6 },
] as const
export type SizeId = (typeof SIZES)[number]['id']

export const DEPTHS = [
  { id: 'light', label: 'Light', alpha: 0.55, glow: 0 }, { id: 'medium', label: 'Medium', alpha: 0.78, glow: 1 }, { id: 'deep', label: 'Deep', alpha: 0.95, glow: 2.2 },
] as const
export type DepthId = (typeof DEPTHS)[number]['id']

export const WOODS = [
  { id: 'birch', label: 'Birch', available: true },
  { id: 'spruce', label: 'Spruce', available: false },
] as const

export const MAX_TEXT = 18

/** How much of the text's space the customer's photo covers (PhotoSize in the app). */
export const PHOTO_SIZES = [
  { id: 's', label: 'S', fraction: 0.5 }, { id: 'm', label: 'M', fraction: 0.75 }, { id: 'l', label: 'L', fraction: 1 },
] as const
export type PhotoSizeId = (typeof PHOTO_SIZES)[number]['id']
/** How a photo is cropped into its space (PhotoCrop in the app): the photo point in the middle, and zoom (1 fills the space). */
export interface PhotoCrop { x: number; y: number; zoom: number }
export const CENTRED: PhotoCrop = { x: 0.5, y: 0.5, zoom: 1 }
export const MAX_ZOOM = 4
function readCrop(v: unknown): PhotoCrop {
  if (!v || typeof v !== 'object') return CENTRED
  const c = v as Record<string, unknown>
  const n = (x: unknown, lo: number, hi: number, d: number) => (typeof x === 'number' && isFinite(x) ? Math.min(hi, Math.max(lo, x)) : d)
  return { x: n(c.x, 0, 1, 0.5), y: n(c.y, 0, 1, 0.5), zoom: n(c.zoom, 0.05, MAX_ZOOM, 1) }
}
/** Stands in for a photo in a design read back from Woodimension: the customer sends the photo itself separately. */
export const PHOTO_SENT_SEPARATELY = 'sent-by-customer'

export interface Design {
  id: string
  reference: string
  name: string
  category: StudioCategory
  wood: 'birch'
  shape: ShapeId
  text: string
  font: FontId
  pattern: PatternId
  size: SizeId
  /** Keychains: Small, Medium or Large (designs from before sizes are Small). */
  pieceSize: PieceSizeId
  /** Keychains: a personalised back (+€2): the logo on one side, a divider, and text or a picture opposite. */
  backCustom: boolean
  backLogoSide: LogoSideId
  backContent: 'text' | 'picture' | 'photo'
  backText: string
  backFont: FontId
  backTextSize: SizeId
  backPicture: string
  /** The customer's photo on the back (backContent photo): the id of a photo kept only in this browser. */
  backPhoto: string
  /** The customer's own photo on the front: the id of a photo kept only in this browser (data/photos.ts), never uploaded. Empty for none. */
  photo: string
  photoSize: PhotoSizeId
  photoCrop: PhotoCrop
  backPhotoCrop: PhotoCrop
  depth: DepthId
  /** ISO timestamp of the last save. */
  updated: string
}

export const shapesFor = (category: StudioCategory) => SHAPES.filter((s) => (s.categories as readonly string[]).includes(category))
export const defaultShape = (category: StudioCategory): ShapeId => shapesFor(category)[0].id

export function newDesign(category: StudioCategory = 'keychain'): Design {
  const label = (categoryById(category)?.shortName ?? category).toLowerCase()
  return { id: '', reference: '', name: `My ${label}`, category, wood: 'birch', shape: defaultShape(category), text: '', font: 'rounded', pattern: 'none', size: 'm', pieceSize: 'medium', depth: 'medium', updated: '', photo: '', photoSize: 'm', photoCrop: CENTRED, backPhotoCrop: CENTRED, ...PLAIN_BACK }
}

function randomPart(length: number) {
  const alphabet = 'ABCDEFGHJKLMNPQRSTUVWXYZ23456789'
  const bytes = crypto.getRandomValues(new Uint8Array(length))
  return Array.from(bytes, (b) => alphabet[b % alphabet.length]).join('')
}
export const newId = () => (crypto.randomUUID ? crypto.randomUUID() : `${Date.now()}-${randomPart(8)}`)
export const newReference = () => `WDD-${randomPart(4)}-${randomPart(4)}`
export const newOrderReference = () => `WDO-${randomPart(4)}-${randomPart(4)}`

/** Case-insensitive lookup by id or label, so files from web 0.1.0 (which stored labels) still load. */
function pick<T extends { id: string; label: string }>(list: readonly T[], value: unknown, aliases: Record<string, T['id']> = {}): T['id'] | undefined {
  if (typeof value !== 'string') return undefined
  const v = value.trim().toLowerCase()
  if (aliases[v]) return aliases[v]
  return list.find((x) => x.id === v || x.label.toLowerCase() === v)?.id
}

/** Turns anything that looks like a saved or exported design into a valid Design, or null. */
export function normalizeDesign(raw: unknown): Design | null {
  if (!raw || typeof raw !== 'object') return null
  const r = raw as Record<string, unknown>
  const rawCategory = String(r.category ?? r.product ?? '').trim().toLowerCase()
  const category: StudioCategory = isStudioCategory(rawCategory) ? rawCategory : 'keychain'
  const allowed = shapesFor(category)
  const shape = pick(allowed, r.shape, { tag: 'tag', 'arched bookmark': 'arch_bookmark', bookmark: 'bookmark' } as Record<string, ShapeId>)
  const updated = typeof r.updated === 'string' && r.updated ? (isNaN(Date.parse(r.updated)) ? '' : new Date(r.updated).toISOString()) : ''
  const reference = typeof r.reference === 'string' && /^WDD-[A-Z0-9]{4}-[A-Z0-9]{4}$/.test(r.reference) ? r.reference : newReference()
  return {
    id: typeof r.id === 'string' && r.id ? r.id : newId(),
    reference,
    name: typeof r.name === 'string' && r.name.trim() ? r.name.slice(0, 40) : newDesign(category).name,
    category,
    wood: 'birch',
    shape: shape && allowed.some((s) => s.id === shape) ? shape : defaultShape(category),
    text: typeof r.text === 'string' ? r.text.slice(0, MAX_TEXT) : '',
    font: pick(FONTS, r.font, { 'classic serif': 'classic', 'modern sans': 'modern' } as Record<string, FontId>) ?? 'rounded',
    pattern: pick(PATTERNS, r.pattern) ?? 'none',
    size: pick(SIZES, r.size) ?? 'm',
    pieceSize: pick(PIECE_SIZES, r.pieceSize) ?? 'small',
    backCustom: r.backCustom === true,
    backLogoSide: pick(LOGO_SIDES, r.backLogoSide) ?? 'left',
    backContent: r.backContent === 'picture' ? 'picture' : r.backContent === 'photo' ? 'photo' : 'text',
    backText: typeof r.backText === 'string' ? r.backText.slice(0, MAX_TEXT) : '',
    backFont: pick(FONTS, r.backFont) ?? 'rounded',
    backTextSize: pick(SIZES, r.backTextSize) ?? 'm',
    backPicture: typeof r.backPicture === 'string' && r.backPicture ? r.backPicture : 'heart',
    backPhoto: typeof r.backPhoto === 'string' ? r.backPhoto.slice(0, 64) : '',
    photo: typeof r.photo === 'string' ? r.photo.slice(0, 64) : '',
    photoSize: pick(PHOTO_SIZES, r.photoSize) ?? 'm',
    photoCrop: readCrop(r.photoCrop),
    backPhotoCrop: readCrop(r.backPhotoCrop),
    depth: pick(DEPTHS, r.depth) ?? 'medium',
    updated,
  }
}

export function formatUpdated(iso: string) {
  if (!iso) return 'Not saved yet'
  const d = new Date(iso)
  return isNaN(d.getTime()) ? iso : d.toLocaleString(undefined, { dateStyle: 'medium', timeStyle: 'short' })
}

/** A photo is engraved on the front. */
export const hasPhoto = (d: Pick<Design, 'photo'>) => !!d.photo
/** A photo is engraved on the keychain's personalised back. */
export const hasBackPhoto = (d: Pick<Design, 'category' | 'backCustom' | 'backContent' | 'backPhoto'>) =>
  d.category === 'keychain' && d.backCustom && d.backContent === 'photo' && !!d.backPhoto
