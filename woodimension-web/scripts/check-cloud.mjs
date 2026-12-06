// Checks the web's reading and writing of Woodimension's online data (src/cloud/mapping.ts) without any network:
// every backend status is understood, a request is written exactly as the Android app writes it, orders and published
// products are read correctly, and anything unreadable is skipped rather than guessed.
// Run with `npm run check:cloud` (needs Node 22.18+ or 24, which can run TypeScript directly).
import assert from 'node:assert/strict'
import { readFileSync } from 'node:fs'
import { test } from 'node:test'
import { fileURLToPath } from 'node:url'
import { CANCELLABLE, canCancelStatus, checkSupport, designToWire, euros, eventFromWire, giftProblem, labsFromWire, newsFromWire, normaliseGiftCode, noticesFromFlags, orderFromWire, pickupCodeText, pollFromWire, productFromWire, registrationProblem, shown } from '../src/cloud/mapping.ts'

const spec = JSON.parse(readFileSync(fileURLToPath(new URL('../../backend/spec/order-status.json', import.meta.url)), 'utf8'))
const statuses = Object.keys(spec.transitions)
const at = new Date('2026-12-01T10:00:00Z')
const toDate = (v) => (v instanceof Date ? v : undefined)
// A stand-in for the web's normalizeDesign: passes a readable design through.
const normalize = (raw) => (raw && raw.name ? { id: raw.id, reference: raw.reference ?? '', name: raw.name, category: raw.category, wood: 'birch', shape: raw.shape, text: raw.text ?? '', font: raw.font, pattern: raw.pattern, size: raw.size, depth: raw.depth, updated: raw.updated ?? '' } : null)
const design = { id: 'd1', reference: 'WDD-AAAA-BBBB', name: 'My tag', category: 'keychain', wood: 'birch', shape: 'tag', text: 'MIKE', font: 'classic', pattern: 'none', size: 'm', depth: 'medium', updated: '2026-12-01T09:00:00Z', pieceSize: 'medium' }
const wireDesign = designToWire(design)
const data = (status, extra = {}) => ({ reference: 'WDO-AB12-CD34', status, productName: 'Keychain: My tag', design: wireDesign, instructions: 'Centre it.', createdAt: at, updatedAt: new Date(at.getTime() + 60_000), ...extra })

test('every status the backend knows is understood by the web', () => {
  for (const s of statuses) assert.ok(shown(s), `no mapping for ${s}`)
  assert.equal(shown('teleporting'), null)
  assert.equal(shown(undefined), null)
})

test('a request is written the way the Android app writes it', () => {
  assert.deepEqual(wireDesign, {
    reference: 'WDD-AAAA-BBBB', name: 'My tag', product: 'keychain', wood: 'birch', shape: 'tag', pieceSize: 'medium', pattern: 'none',
    engraving: { text: 'MIKE', font: 'classic', size: 'm', depth: 'medium', offsetX: 0, offsetY: 0 },
    complete: true, updatedAt: '2026-12-01T09:00:00Z',
  })
  assert.equal(designToWire({ ...design, text: '  ' }).complete, false)
})

test('cancelling is offered only until approval (the rules enforce the same)', () => {
  assert.deepEqual([...CANCELLABLE], ['submitted', 'under_review', 'awaiting_customer'])
  for (const s of statuses) assert.equal(orderFromWire('x', data(s), [], toDate, normalize)?.canCancel, canCancelStatus(s), s)
  for (const s of ['approved', 'engraving', 'ready_for_collection', 'cancelled', 'declined', 'completed']) assert.equal(canCancelStatus(s), false, s)
})

test('an approved order shows its price, date and the stage', () => {
  const o = orderFromWire('x', data('approved', { priceCents: 650, estimatedCollection: '2026-12-12' }), [], toDate, normalize)
  assert.equal(o.stage, 2)
  assert.equal(o.priceCents, 650)
  assert.equal(o.estimatedCollection.getFullYear(), 2026)
  assert.equal(o.estimatedCollection.getMonth(), 11)
  assert.equal(o.estimatedCollection.getDate(), 12)
  assert.equal(o.online, true)
  assert.equal(o.sample, false)
  assert.equal(o.design.text, 'MIKE')
})

test('waiting for the customer is "changes requested", under review', () => {
  const o = orderFromWire('x', data('awaiting_customer'), [], toDate, normalize)
  assert.equal(o.stage, 1)
  assert.equal(o.issue, 'changes_requested')
})

test('a cancelled order keeps the stage it had reached; your own cancel note stays on the timeline, not as a message from Woodimension', () => {
  const events = [
    eventFromWire({ status: 'submitted', at }, toDate),
    eventFromWire({ status: 'under_review', at }, toDate),
    eventFromWire({ status: 'cancelled', message: 'Cancelled by you.', at }, toDate),
  ]
  const o = orderFromWire('x', data('cancelled'), events, toDate, normalize)
  assert.equal(o.issue, 'cancelled')
  assert.equal(o.stage, 1)
  assert.equal(o.message, undefined)
  assert.equal(events[2].message, 'Cancelled by you.')
  assert.equal(o.canCancel, false)
  // A real message from Woodimension before the cancel is still shown.
  const withNote = [events[0], eventFromWire({ status: 'under_review', message: 'We are checking the grain.', at }, toDate), events[2]]
  assert.equal(orderFromWire('x', data('cancelled'), withNote, toDate, normalize).message, 'We are checking the grain.')
})

test('a shipped order says it is on its way, with its tracking reference', () => {
  const o = orderFromWire('x', data('shipped', { trackingReference: 'AB123' }), [], toDate, normalize)
  assert.equal(o.stage, 7)
  assert.match(o.message, /on its way/)
  assert.match(o.message, /AB123/)
})

test('unreadable orders are skipped, not guessed', () => {
  assert.equal(orderFromWire('x', data('teleporting'), [], toDate, normalize), null)
  assert.equal(orderFromWire('x', { ...data('submitted'), createdAt: undefined }, [], toDate, normalize), null)
  assert.equal(orderFromWire('x', { ...data('submitted'), design: 'nope' }, [], toDate, normalize), null)
  assert.equal(eventFromWire({ status: 'teleporting', at }, toDate), null)
})

const categories = [{ id: 'coaster', codePrefix: 'CO', shortName: 'Coaster', minPrice: 4, maxPrice: 8, priceSuffix: ' each' }, { id: 'keychain', codePrefix: 'KC', shortName: 'Keychain', minPrice: 3, maxPrice: 8 }]
const product = { status: 'published', name: 'Walnut Coaster', categoryId: 'coaster', summary: 'A solid coaster.', description: 'Cut from one piece.', priceFromCents: 450, priceToCents: 600, customisations: ['Name', ' '], dimensions: '9 x 9 cm', availability: 'limited_edition' }

test('a published product keeps its own price, and the category suffix', () => {
  const p = productFromWire('p1', product, categories)
  assert.equal(p.name, 'Walnut Coaster')
  assert.equal(p.priceLabel, '€4.50 – €6 each')
  assert.equal(p.startingPriceLabel, 'From €4.50 each')
  assert.deepEqual(p.options, ['Name'])
  assert.equal(p.dimensions, '9 x 9 cm')
  assert.equal(p.limited, true)
  assert.equal(p.soldOut, false)
  assert.equal(productFromWire('p', { ...product, priceFromCents: 300, priceToCents: 300, categoryId: 'keychain' }, categories).priceLabel, '€3')
  assert.equal(euros(450), '€4.50')
  assert.equal(euros(600), '€6')
})

test('products the web cannot understand are skipped', () => {
  for (const bad of [{ status: 'draft' }, { categoryId: 'spaceship' }, { name: '  ' }, { priceFromCents: undefined }, { priceFromCents: 900 }, { priceFromCents: 0 }]) {
    assert.equal(productFromWire('p', { ...product, ...bad }, categories), null, JSON.stringify(bad))
  }
})

const now = new Date('2026-12-01T12:00:00Z')
const day = 86_400_000
const poll = (extra = {}) => ({ title: 'Next wood?', closesAt: new Date(now.getTime() + day), resultsPublished: false, options: [{ id: 'oak', label: 'Oak', votes: 4 }, { id: 'walnut', label: 'Walnut', votes: 1 }], ...extra })

test('a published news post is read, drafts and empty posts are skipped', () => {
  const post = { status: 'published', title: 'New range', tag: 'Update', summary: 'Hi', body: 'Long text', featured: true }
  assert.deepEqual(newsFromWire('n1', post), { id: 'n1', title: 'New range', tag: 'Update', summary: 'Hi', body: 'Long text', featured: true })
  assert.equal(newsFromWire('n', { ...post, status: 'draft' }), null)
  assert.equal(newsFromWire('n', { ...post, title: ' ' }), null)
  assert.equal(newsFromWire('n', { ...post, body: '' }), null)
  assert.equal(newsFromWire('n', { ...post, summary: '', body: 'First line\nSecond' }).summary, 'First line')
})

test('poll counts stay hidden until staff publish results', () => {
  const open = pollFromWire('p1', poll(), undefined, now, toDate)
  assert.equal(open.open, true)
  assert.equal(open.options[0].votes, undefined)
  const shownCounts = pollFromWire('p1', poll({ resultsPublished: true }), 'oak', now, toDate)
  assert.equal(shownCounts.options[0].votes, 4)
  assert.equal(shownCounts.myVote, 'oak')
})

test('a closed poll without results, a broken poll and an unknown vote are handled', () => {
  const closed = poll({ closesAt: new Date(now.getTime() - day) })
  assert.equal(pollFromWire('p', closed, undefined, now, toDate), null)
  assert.ok(pollFromWire('p', { ...closed, resultsPublished: true }, undefined, now, toDate))
  assert.equal(pollFromWire('p', poll({ options: [{ id: 'a', label: 'A' }] }), undefined, now, toDate), null)
  assert.equal(pollFromWire('p', poll({ title: '' }), undefined, now, toDate), null)
  assert.equal(pollFromWire('p', poll(), 'ghost', now, toDate).myVote, undefined)
})

test('notices appear only when staff switch them on, and stay bounded', () => {
  assert.deepEqual(noticesFromFlags({}), [])
  assert.deepEqual(noticesFromFlags({ notice: { enabled: false, text: 'Hi' }, maintenanceMode: { enabled: false } }), [])
  const cards = noticesFromFlags({ maintenanceMode: { enabled: true }, notice: { enabled: true, text: 'x'.repeat(500) } })
  assert.deepEqual(cards.map((c) => c.key), ['maintenance', 'notice'])
  assert.equal(cards[1].text.length, 300)
  assert.ok(cards[0].text.length > 10, 'maintenance has a default sentence')
  assert.deepEqual(noticesFromFlags({ notice: { enabled: true, text: '   ' } }), [], 'a notice with no words is not shown')
})

test('a published Labs project is read and bad ones are skipped', () => {
  const ok = { published: true, title: 'Walnut', status: 'Testing', summary: 'S', details: 'D' }
  assert.deepEqual(labsFromWire('p1', ok), { id: 'cloud-p1', title: 'Walnut', status: 'Testing', summary: 'S', details: 'D' })
  assert.equal(labsFromWire('p', { ...ok, published: false }), null)
  assert.equal(labsFromWire('p', { ...ok, status: 'Done' }), null)
  assert.equal(labsFromWire('p', { ...ok, title: ' ' }), null)
})

test('support messages are checked the way the server checks them', () => {
  assert.equal(checkSupport('About my order', 'Hello'), null)
  assert.equal(checkSupport(null, 'Thanks!'), null, 'a reply needs no subject')
  assert.ok(checkSupport('Hi there', '   '))
  assert.ok(checkSupport('Hi there', 'x'.repeat(2001)))
  assert.ok(checkSupport('x', 'Hello'))
  assert.ok(checkSupport('s'.repeat(141), 'Hello'))
})

test('an order ready to collect carries its pickup code (reference and secret), others none', () => {
  assert.equal(orderFromWire('x', data('ready_for_collection', { pickupSecret: 'K7P2M9QX' }), [], toDate, normalize).pickupCode, 'WDO-AB12-CD34/K7P2M9QX')
  assert.equal(orderFromWire('x', data('ready_for_collection'), [], toDate, normalize).pickupCode, 'WDO-AB12-CD34')
  assert.equal(orderFromWire('x', data('engraving', { pickupSecret: 'K7P2M9QX' }), [], toDate, normalize).pickupCode, undefined)
  assert.equal(pickupCodeText('WDO-AB12-CD34', 'K7P2M9Q0'), 'WDO-AB12-CD34') // 0 is never used in a secret
})

test('registration and gift answers are explained, and gift codes are read forgivingly', () => {
  assert.match(registrationProblem('claimed_elsewhere'), /someone else/)
  assert.match(registrationProblem('unknown'), /doesn’t recognise/)
  assert.match(giftProblem('expired'), /expired/)
  assert.match(giftProblem('own_gift'), /your own/)
  assert.equal(normaliseGiftCode(' wdg ab12 cd34 '), 'WDG-AB12-CD34')
  assert.equal(normaliseGiftCode('WD-BK-RBAF'), null)
})

