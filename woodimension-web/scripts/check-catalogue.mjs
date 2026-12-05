// Compares src/data/catalogue.json with the Android catalogue so the two can't drift apart silently.
import { readFileSync } from 'node:fs'
import { fileURLToPath } from 'node:url'

const root = new URL('../../app/src/main/java/com/woodimension/app/', import.meta.url)
const read = (path) => readFileSync(fileURLToPath(new URL(path, root)), 'utf8')
const web = JSON.parse(readFileSync(fileURLToPath(new URL('../src/data/catalogue.json', import.meta.url)), 'utf8'))
const unescape = (s) => s.replace(/\\"/g, '"').replace(/\\\$/g, '$')

const problems = []
// Product categories and woods live in the shared design module (designkit) since the engraving files came along.
const designCatalogKt = readFileSync(fileURLToPath(new URL('../../designkit/src/main/java/com/woodimension/app/data/model/DesignCatalog.kt', import.meta.url)), 'utf8')
const catalogKt = read('data/model/Catalog.kt') + designCatalogKt
const androidCategories = [...catalogKt.matchAll(/^\s+\w+\("([a-z_]+)", "([A-Z]{2})", "[^"]*", "([^"]*)", (\d+), (\d+)(?:, priceSuffix = "([^"]*)")?\)/gm)]
  .map(([, id, codePrefix, shortName, min, max, suffix]) => ({ id, codePrefix, shortName, minPrice: +min, maxPrice: +max, priceSuffix: suffix ?? '' }))
if (androidCategories.length === 0) problems.push('Could not read any categories from Catalog.kt or DesignCatalog.kt; the parser needs updating.')
for (const a of androidCategories) {
  const w = web.categories.find((c) => c.id === a.id)
  if (!w) { problems.push(`Category ${a.id} is missing on the web.`); continue }
  for (const key of ['codePrefix', 'shortName', 'minPrice', 'maxPrice', 'priceSuffix']) {
    if ((w[key] ?? '') !== a[key]) problems.push(`Category ${a.id}: ${key} is "${w[key] ?? ''}" on the web but "${a[key]}" on Android.`)
  }
}
for (const w of web.categories) if (!androidCategories.some((a) => a.id === w.id)) problems.push(`Category ${w.id} exists on the web but not on Android.`)

const sampleKt = read('data/content/SampleCatalog.kt')
const productsBlock = sampleKt.slice(sampleKt.indexOf('val products'), sampleKt.indexOf('val announcements'))
const androidProducts = [...productsBlock.matchAll(/CatalogProduct\(([\s\S]*?)\n\s{8}\),/g)].map(([, body]) => {
  const field = (name) => { const m = body.match(new RegExp(`${name} = "((?:[^"\\\\]|\\\\.)*)"`)); return m ? unescape(m[1]) : undefined }
  const enumName = body.match(/category = ProductCategory\.(\w+)/)?.[1]
  return { id: field('id'), name: field('name'), tagline: field('tagline'), description: field('description'), enumName }
})
if (androidProducts.length === 0) problems.push('Could not read any products from SampleCatalog.kt; the parser needs updating.')
for (const a of androidProducts) {
  const w = web.products.find((p) => p.id === a.id)
  if (!w) { problems.push(`Product ${a.id} (${a.name}) is missing on the web.`); continue }
  for (const key of ['name', 'tagline', 'description']) if (w[key] !== a[key]) problems.push(`Product ${a.id}: ${key} differs from Android.`)
}
for (const w of web.products) if (!androidProducts.some((a) => a.id === w.id)) problems.push(`Product ${w.id} exists on the web but not on Android.`)

if (problems.length) { console.error(`Catalogue differs from Android:\n- ${problems.join('\n- ')}`); process.exit(1) }
console.log(`Catalogue matches Android: ${androidCategories.length} categories, ${androidProducts.length} products.`)
