// Turns the design data written by designkit's WebDesignDataGenerator (src/designkit/designData.raw.json) into the
// website's files: designData.json (what the site draws, numbers rounded to 0.01 mm) and designSamples.json (text
// layouts measured by the app, for the tests only). See src/designkit/README.md.
import { readFileSync, writeFileSync, unlinkSync } from 'node:fs'

const dir = new URL('../src/designkit/', import.meta.url)
const raw = JSON.parse(readFileSync(new URL('designData.raw.json', dir), 'utf8'))
const round = (v, places = 2) => Number(v.toFixed(places))
const shortPath = (d) => d.replace(/-?\d+\.\d+/g, (n) => String(round(Number(n))))

const { samples, ...data } = raw
for (const p of data.pieces) {
  p.outline = shortPath(p.outline)
  p.holes = p.holes.map(shortPath)
  for (const k of ['widthMm', 'heightMm']) p[k] = round(p[k], 3)
  for (const k of ['x', 'y', 'fontMm', 'maxWidthMm']) p.text[k] = round(p.text[k], 4)
  if (p.back) {
    const r = (a) => a && a.map((v) => round(v, 3))
    p.back.hole = r(p.back.hole)
    p.back.badge = r(p.back.badge)
    for (const side of Object.values(p.back.custom)) { side.logo = r(side.logo); side.divider = r(side.divider); side.content = r(side.content) }
  }
  for (const pattern of Object.values(p.patterns)) {
    pattern.dots = pattern.dots.map((c) => c.map((v) => round(v, 3)))
    pattern.fills = pattern.fills.map(shortPath)
    pattern.lines = pattern.lines.map((l) => ({ ...l, d: shortPath(l.d), width: round(l.width, 3), dash: l.dash && l.dash.map((v) => round(v, 3)) }))
  }
}
for (const k of Object.keys(data.textSizes)) data.textSizes[k] = round(data.textSizes[k], 4)
for (const f of Object.values(data.fonts)) for (const k of Object.keys(f)) f[k] = round(f[k], 5)

writeFileSync(new URL('designData.json', dir), JSON.stringify(data))
writeFileSync(new URL('designSamples.json', dir), JSON.stringify({ note: raw.note, samples }))
unlinkSync(new URL('designData.raw.json', dir))
console.log('designData.json', JSON.stringify(data).length, 'bytes;', samples.length, 'text samples')
