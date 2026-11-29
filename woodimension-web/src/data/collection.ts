import { categoryById } from './catalogue'
import type { Passport } from './passport'

/** Official Woodimension collections (ProductCollections in the app). */
export const OFFICIAL_COLLECTIONS = [
  { id: 'everyday', name: 'Everyday Essentials', description: 'Small pieces that go everywhere with you.', categories: ['keychain', 'bookmark'] },
  { id: 'desk', name: 'Desk Set', description: 'Everything for a tidy, personal desk.', categories: ['phone_stand', 'desk_organiser', 'name_stand'] },
  { id: 'home', name: 'Home & Gifts', description: 'Pieces for the table, the wall and the tree.', categories: ['coaster', 'wall_art', 'christmas_ornament'] },
] as const

export const editionFor = (categoryId: string) => OFFICIAL_COLLECTIONS.find((c) => (c.categories as readonly string[]).includes(categoryId))?.name ?? 'Woodimension Original'

/** Progress towards each collection from the pieces registered in this browser. */
export function collectionProgress(passports: Passport[]) {
  const owned = new Set(passports.map((p) => p.categoryId))
  return OFFICIAL_COLLECTIONS.map((c) => ({
    ...c,
    items: c.categories.map((id) => ({ id, name: categoryById(id)?.shortName ?? id, owned: owned.has(id) })),
    done: c.categories.filter((id) => owned.has(id)).length,
    complete: c.categories.every((id) => owned.has(id)),
  }))
}

/** The virtual display shelf: three shelves of four spots, in birch or spruce. */
export const SHELF_SPOTS = 12
export const SHELF_WOODS = [{ id: 'birch', label: 'Birch' }, { id: 'spruce', label: 'Spruce' }] as const
export type ShelfWood = (typeof SHELF_WOODS)[number]['id']
