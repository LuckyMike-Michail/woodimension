// Checks the Shop's filter (src/data/shopFilter.ts) and Home's seasons and layout (src/data/home.ts).
// Run with `npm run check:shop` (Node 22.18+ or 24 runs TypeScript directly).
import assert from 'node:assert/strict'
import { test } from 'node:test'
import { applyFilter, activeCount, EMPTY_FILTER, startingPrice } from '../src/data/shopFilter.ts'
import { clockText, parseLayout, seasonFor, DEFAULT_LAYOUT } from '../src/data/home.ts'

const mins = { keychain: 5, bookmark: 3, coaster: 4, wall_art: 15 }
const min = (c) => mins[c] ?? 8
const items = [
  { id: 'k', name: 'Keychain', category: 'keychain', featured: true },
  { id: 'b', name: 'Bookmark', category: 'bookmark' },
  { id: 'w', name: 'Wall art', category: 'wall_art', soldOut: true },
  { id: 'c', name: 'Coaster', category: 'coaster', startingPriceLabel: 'From €12' },
]
const studio = (p) => ['keychain', 'bookmark', 'coaster'].includes(p.category)

test('no filter shows everything, featured first and sold out last', () => {
  const list = applyFilter(items, EMPTY_FILTER, min, studio).map((p) => p.id)
  assert.equal(list.length, 4)
  assert.equal(list[0], 'k')
  assert.equal(list[3], 'w')
})

test('filters by type, price, availability and Creative Studio', () => {
  assert.deepEqual(applyFilter(items, { ...EMPTY_FILTER, categories: ['keychain', 'coaster'] }, min, studio).map((p) => p.id).sort(), ['c', 'k'])
  assert.deepEqual(applyFilter(items, { ...EMPTY_FILTER, prices: ['under5'] }, min, studio).map((p) => p.id), ['b'])
  // Woodimension's own price wins over the category's.
  assert.equal(startingPrice(items[3], min), 12)
  assert.deepEqual(applyFilter(items, { ...EMPTY_FILTER, prices: ['11to20'] }, min, studio).map((p) => p.id).sort(), ['c', 'w'])
  assert.deepEqual(applyFilter(items, { ...EMPTY_FILTER, availability: ['soldout'] }, min, studio).map((p) => p.id), ['w'])
  assert.equal(applyFilter(items, { ...EMPTY_FILTER, studioOnly: true }, min, studio).length, 3)
  assert.equal(activeCount({ ...EMPTY_FILTER, categories: ['keychain'], prices: ['under5'], studioOnly: true }), 3)
})

test('sorts by price', () => {
  const low = applyFilter(items, { ...EMPTY_FILTER, sort: 'priceLow' }, min, studio).map((p) => startingPrice(p, min))
  assert.deepEqual(low, [...low].sort((a, b) => a - b))
})

test('the banner changes with the seasons', () => {
  assert.equal(seasonFor(new Date(2026, 11, 7)).eyebrow, 'Christmas gifts')
  assert.equal(seasonFor(new Date(2026, 11, 25)).eyebrow, 'Happy Christmas')
  assert.equal(seasonFor(new Date(2026, 0, 10)).eyebrow, 'New year')
  assert.equal(seasonFor(new Date(2026, 8, 1)).eyebrow, 'Back to school')
  assert.equal(seasonFor(new Date(2026, 11, 7)).festive, true)
  assert.equal(clockText(16.75), '16:45')
})

test('Home layout: nothing saved is the standard Home; unknown ids are skipped', () => {
  assert.deepEqual(parseLayout(null), DEFAULT_LAYOUT)
  assert.deepEqual(parseLayout([]), [])
  assert.deepEqual(parseLayout(['news', 'nope', 'news', 'seasonal']), ['news', 'seasonal'])
})
