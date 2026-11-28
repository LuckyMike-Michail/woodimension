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
