/**
 * Lays out every text sample the Android app measured (designSamples.json, from designkit's WebDesignDataGenerator)
 * with the website's code and compares: the same line breaks, line positions and height within 2% of the font size,
 * and line widths within 4.5% (Android reports line ends rounded to whole pixels). Runs in a browser (npm run check:design); the result goes to window.__designCheck.
 */
import samplesFile from './designSamples.json'
import dataFile from './designData.json'
import { loadEngravingFont, measurerFor } from './fonts'
import { layoutText } from './textLayout'
import type { FontId } from '../data/design'

interface Sample {
  font: FontId; text: string; maxWidthEm: number; width: number; height: number
  lines: { start: number; end: number; left: number; right: number; baseline: number; ellipsized: boolean }[]
}

async function run() {
  const samples = (samplesFile as unknown as { samples: Sample[] }).samples
  const fonts = (dataFile as unknown as { fonts: Record<string, { lineHeight: number; baseline: number }> }).fonts
  const failures: string[] = []
  for (const s of samples) {
    await loadEngravingFont(s.font)
    const size = 100
    const m = measurerFor(s.font, size)
    const web = layoutText(s.text, s.maxWidthEm * size, size, fonts[s.font], m)
    const app = s.lines.map((l) => s.text.slice(l.start, l.end).trimEnd() + (l.ellipsized ? '…' : ''))
    const got = web.lines.map((l) => l.text)
    const where = `${s.font} "${s.text}" @${s.maxWidthEm}em`
    if (JSON.stringify(app) !== JSON.stringify(got)) { failures.push(`${where}: app ${JSON.stringify(app)} web ${JSON.stringify(got)}`); continue }
    if (Math.abs(web.height / size - s.height) > 0.02) failures.push(`${where}: height app ${s.height.toFixed(3)} web ${(web.height / size).toFixed(3)}`)
    s.lines.forEach((l, i) => {
      if (Math.abs(web.baselines[i] / size - l.baseline) > 0.02) failures.push(`${where}: line ${i} baseline app ${l.baseline.toFixed(3)} web ${(web.baselines[i] / size).toFixed(3)}`)
      const appWidth = l.right - l.left
      if (!l.ellipsized && Math.abs(web.lines[i].width / size - appWidth) > 0.045) failures.push(`${where}: line ${i} width app ${appWidth.toFixed(3)} web ${(web.lines[i].width / size).toFixed(3)}`)
    })
  }
  const result = { total: samples.length, failures }
  ;(window as unknown as { __designCheck: unknown }).__designCheck = result
  document.getElementById('out')!.textContent = JSON.stringify(result, null, 2)
}
run()
