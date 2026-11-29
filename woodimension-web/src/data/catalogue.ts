import catalogue from './catalogue.json'

export type CategoryId = (typeof catalogue.categories)[number]['id']
export interface Category { id: string; codePrefix: string; shortName: string; minPrice: number; maxPrice: number; priceSuffix?: string }
export interface Product { id: string; category: string; name: string; tagline: string; description: string; options: string[]; featured?: boolean; seasonal?: boolean }

export const categories: Category[] = catalogue.categories
export const products: Product[] = catalogue.products

export const categoryById = (id: string) => categories.find((c) => c.id === id)
export const categoryByPrefix = (prefix: string) => categories.find((c) => c.codePrefix === prefix)
export const priceLabel = (c: Category) => `€${c.minPrice} – €${c.maxPrice}${c.priceSuffix ?? ''}`

/** Products Creative Studio can design, matching the Android studio. */
export const STUDIO_CATEGORIES = ['keychain', 'bookmark', 'coaster'] as const
export type StudioCategory = (typeof STUDIO_CATEGORIES)[number]
export const isStudioCategory = (id: string): id is StudioCategory => (STUDIO_CATEGORIES as readonly string[]).includes(id)

export const productById = (id: string) => products.find((p) => p.id === id)
export const startingPriceLabel = (c: Category) => `From €${c.minPrice}${c.priceSuffix ?? ''}`

/** Every product is made in birch now; spruce is on the way (WoodType in the app). */
export const MATERIALS_LABEL = 'Birch (spruce coming soon)'
/** Real measurements aren't published yet, so the app says so instead of guessing. */
export const DIMENSIONS_LABEL = 'Not published yet'

export const availabilityOf = (p: Product) => p.seasonal
  ? { label: 'Seasonal', description: 'Made for a particular time of year.' }
  : { label: 'Made to order', description: 'Each piece is cut and engraved after it’s ordered.' }

/** How to look after a piece (CareContent.instructionsFor in the app, for birch). */
export function careFor(categoryId: string): string[] {
  const specific: Record<string, string> = {
    keychain: 'Dry it promptly if it gets wet in a pocket or bag.',
    coaster: 'Wipe dry after use. Avoid very hot pans.',
    wall_art: 'Dust the layers with a soft brush. Hang away from humid rooms.',
    model_kit: 'Handle joints gently. Store away from heavy objects.',
    christmas_ornament: 'Wrap in tissue paper when storing after the season.',
    phone_stand: 'Remove dust from the slot before inserting your phone.',
  }
  return [
    'Dust with a soft, dry cloth.',
    'Keep away from water, radiators and direct sunlight.',
    'Do not soak or put in the dishwasher.',
    specific[categoryId] ?? 'Clean engraved areas with a soft, dry brush.',
  ]
}
