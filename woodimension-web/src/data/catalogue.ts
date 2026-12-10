import catalogue from './catalogue.json'

export type CategoryId = (typeof catalogue.categories)[number]['id']
export interface Category { id: string; codePrefix: string; shortName: string; minPrice: number; maxPrice: number; priceSuffix?: string }
export interface Product {
  id: string; category: string; name: string; tagline: string; description: string; options: string[]; featured?: boolean; seasonal?: boolean
  /** Only for products Woodimension published online (Studio): their own price, instead of the category's range. */
  priceLabel?: string; startingPriceLabel?: string; limited?: boolean; soldOut?: boolean; dimensions?: string
}

export const categories: Category[] = catalogue.categories
const builtInProducts: Product[] = catalogue.products
/**
 * The catalogue. Built-in samples, until Woodimension publishes products online: then those replace them
 * (see cloud/catalogue.ts). A live binding, so screens that re-render pick up the change.
 */
export let products: Product[] = builtInProducts
export const setOnlineProducts = (list: Product[]) => { products = list.length ? list : builtInProducts }

export const categoryById = (id: string) => categories.find((c) => c.id === id)
export const categoryByPrefix = (prefix: string) => categories.find((c) => c.codePrefix === prefix)
export const priceLabel = (c: Category) => `€${c.minPrice} – €${c.maxPrice}${c.priceSuffix ?? ''}`

/** Products Creative Studio can design, matching the Android studio. */
/** Products Creative Studio can design (the app's Design.studioCategories; Model kit isn't one yet). */
export const STUDIO_CATEGORIES = ['keychain', 'bookmark', 'coaster', 'name_stand', 'gaming_decor', 'wall_art', 'christmas_ornament', 'phone_stand', 'mini_sign', 'photo_frame', 'desk_organiser'] as const
export type StudioCategory = (typeof STUDIO_CATEGORIES)[number]
export const isStudioCategory = (id: string): id is StudioCategory => (STUDIO_CATEGORIES as readonly string[]).includes(id)

export const productById = (id: string) => products.find((p) => p.id === id)
export const startingPriceLabel = (c: Category) => `From €${c.minPrice}${c.priceSuffix ?? ''}`
/** A product's own price when Woodimension published one, otherwise its category's range. */
export const productPriceLabel = (p: Product, c?: Category) => p.priceLabel ?? (c ? priceLabel(c) : undefined)
export const productStartingLabel = (p: Product, c?: Category) => p.startingPriceLabel ?? (c ? startingPriceLabel(c) : undefined)

/** Every product is made in birch now; spruce is on the way (WoodType in the app). */
export const MATERIALS_LABEL = 'Birch (spruce coming soon)'
/** Real measurements aren't published yet, so the app says so instead of guessing. */
export const DIMENSIONS_LABEL = 'Not published yet'

export const availabilityOf = (p: Product) => p.soldOut
  ? { label: 'Sold out', description: 'All of this edition has been made and sold.' }
  : p.limited
    ? { label: 'Limited edition', description: 'Only a limited number are made.' }
    : p.seasonal
      ? { label: 'Seasonal', description: 'Made for a particular time of year.' }
      : { label: 'Made to order', description: 'Each piece is cut and engraved after it’s ordered.' }

const KEYCHAIN_CARE = [
  'Keep it dry. If it gets wet in the rain or a wet pocket, pat it dry and let it air-dry before putting it back with your keys.',
  'Take it off before swimming, and never put it through the washing machine in a pocket.',
  'Keys and coins rub against the face: clip it on the outside of a bag, or keep it in a separate pocket from sharp keys.',
  'Use a split ring or clasp that fits loosely. A tight or heavy ring strains the thin wood around the hole.',
  'Don’t leave it in a hot car or on a sunny dashboard for long.',
  'Every few months, rub in a tiny amount of beeswax or wood balm to help it resist dirt and moisture.',
]
const BOOKMARK_CARE = [
  'Don’t bend it. Wooden bookmarks are rigid: bending it, or sitting on a book with it inside, can crack it.',
  'Before first use, wipe it with a dry cloth to remove dust from the engraving, so nothing rubs onto the paper.',
  'Store books flat or upright on a shelf, not stuffed into a full bag where the bookmark can be pressed or twisted.',
  'Keep it away from damp: not in a book in a damp room, a steamy bathroom or a bag that’s been in the rain.',
  'Avoid windowsills: long hours in direct sun fade the engraving and yellow the birch.',
  'Clean it with a soft brush and a dry cloth only. Bookmarks rarely need anything more.',
]
const COASTER_CARE = [
  'Dry it after use: wipe off any drips, then stand it on its edge so air reaches both sides.',
  'Don’t leave a wet glass on it for hours: constant moisture leads to rings, stains and warping.',
  'Hot drinks are fine; hot pans are not. Don’t use it as a trivet for pots, pans or dishes straight from the oven.',
  'Never soak it or put it in the dishwasher: hot water and detergent swell the layers and can split the plywood.',
  'Store coasters flat, in a stack or holder, in a dry place.',
  'If one warps slightly, let it dry fully, then leave it flat under a few heavy books for a day or two.',
  'Clean it with a barely damp cloth and dry it straight away. For sticky spills, add a drop of mild washing-up liquid.',
]

/**
 * How to look after a piece (CareContent.instructionsFor in the app, for birch): the quick care card from
 * Woodimension's Birch Wood Care Guide, then what matters most for this product.
 */
export function careFor(categoryId: string): string[] {
  const specific: Record<string, string[]> = {
    keychain: KEYCHAIN_CARE,
    bookmark: BOOKMARK_CARE,
    coaster: COASTER_CARE,
    wall_art: ['Dust the layers with a soft brush. Hang away from humid rooms.'],
    model_kit: ['Handle joints gently. Store away from heavy objects.'],
    christmas_ornament: ['Wrap in tissue paper when storing after the season.'],
    phone_stand: ['Remove dust from the slot before inserting your phone.'],
  }
  return [
    'Wipe with a soft, dry or barely damp cloth, and dry it straight away if it gets wet.',
    'Brush dust out of the engraving with a soft, dry brush.',
    'Keep it out of strong, direct sun and away from heat: no windowsills or hot car dashboards.',
    'Never soak it, rinse it under the tap or put it in the dishwasher.',
    'Don’t use bleach, alcohol, sprays or harsh cleaners.',
    ...(specific[categoryId] ?? []),
  ]
}
