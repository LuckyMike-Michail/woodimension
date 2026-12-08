/** The Shop's filter (ShopFilter.kt in the app): product types, price bands, woods, availability, Creative Studio and order. */
export const PRICE_BANDS = [
  { id: 'under5', label: 'Under €5', min: 0, max: 4 },
  { id: '5to10', label: '€5 to €10', min: 5, max: 10 },
  { id: '11to20', label: '€11 to €20', min: 11, max: 20 },
  { id: 'over20', label: 'Over €20', min: 21, max: Infinity },
] as const
export type PriceBandId = (typeof PRICE_BANDS)[number]['id']

export const SHOP_WOODS = [{ id: 'birch', label: 'Birch' }, { id: 'spruce', label: 'Spruce (coming soon)' }] as const
export type ShopWood = (typeof SHOP_WOODS)[number]['id']

export const AVAILABILITY = [{ id: 'now', label: 'Available now' }, { id: 'soldout', label: 'Sold out' }] as const
export type AvailabilityId = (typeof AVAILABILITY)[number]['id']

export const SORTS = [
  { id: 'featured', label: 'Featured first' },
  { id: 'priceLow', label: 'Price: low to high' },
  { id: 'priceHigh', label: 'Price: high to low' },
  { id: 'name', label: 'Name: A to Z' },
] as const
export type SortId = (typeof SORTS)[number]['id']

/** What the filter needs to know about a product. */
export interface ShopItem { id: string; name: string; category: string; featured?: boolean; soldOut?: boolean; startingPriceLabel?: string; woods?: string[] }

export interface ShopFilter { categories: string[]; prices: PriceBandId[]; woods: ShopWood[]; availability: AvailabilityId[]; studioOnly: boolean; sort: SortId }
export const EMPTY_FILTER: ShopFilter = { categories: [], prices: [], woods: [], availability: [], studioOnly: false, sort: 'featured' }

/** How many choices narrow the list (the Filter button's count). Sorting doesn't count. */
export const activeCount = (f: ShopFilter) => f.categories.length + f.prices.length + f.woods.length + f.availability.length + (f.studioOnly ? 1 : 0)

/** A product's starting price in euro: Woodimension's own when it has one, otherwise its category's. */
export function startingPrice(p: ShopItem, categoryMin: (categoryId: string) => number) {
  const own = p.startingPriceLabel?.match(/\d+/)?.[0]
  return own ? Number(own) : categoryMin(p.category)
}

/** Every product is birch now, and spruce is on its way for all of them (the app's default). */
const woodsOf = (p: ShopItem) => p.woods ?? ['birch', 'spruce']

/** Within one kind (two woods, say) a product needs one of them; across kinds it needs all. */
export function applyFilter<T extends ShopItem>(items: T[], f: ShopFilter, categoryMin: (categoryId: string) => number, studioReady: (p: T) => boolean): T[] {
  const price = (p: T) => startingPrice(p, categoryMin)
  const shown = items.filter((p) =>
    (f.categories.length === 0 || f.categories.includes(p.category)) &&
    (f.prices.length === 0 || f.prices.some((id) => { const b = PRICE_BANDS.find((x) => x.id === id)!; return price(p) >= b.min && price(p) <= b.max })) &&
    (f.woods.length === 0 || woodsOf(p).some((w) => (f.woods as string[]).includes(w))) &&
    (f.availability.length === 0 || f.availability.includes(p.soldOut ? 'soldout' : 'now')) &&
    (!f.studioOnly || studioReady(p)))
  const byName = (a: T, b: T) => a.name.localeCompare(b.name)
  switch (f.sort) {
    case 'priceLow': return [...shown].sort((a, b) => price(a) - price(b))
    case 'priceHigh': return [...shown].sort((a, b) => price(b) - price(a))
    case 'name': return [...shown].sort(byName)
    default: return [...shown].sort((a, b) => Number(!!b.featured) - Number(!!a.featured) || Number(!!a.soldOut) - Number(!!b.soldOut))
  }
}

export const toggle = <T,>(list: T[], item: T) => (list.includes(item) ? list.filter((x) => x !== item) : [...list, item])
