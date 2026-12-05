/**
 * Engraving text laid out the way the Android app does it (designkit's EngravingText: simple line breaking, no font
 * padding, centred, at most two lines with "…"), from the text's measured widths. Pure, so it can be tested.
 */

export interface TextLine { text: string; width: number }
export interface TextLayout {
  lines: TextLine[]
  /** Height of the whole block, and each line's baseline from its top, in px at the given size. */
  height: number
  baselines: number[]
}

export interface FontMetrics { lineHeight: number; baseline: number }

/** Where a line may break: after a run of spaces, or after a hyphen. */
function tokens(text: string): string[] {
  return text.match(/[^\s-]*-|\S+\s*|\s+/g) ?? []
}

export function layoutText(text: string, maxWidth: number, size: number, metrics: FontMetrics, measure: (s: string) => number): TextLayout {
  // Android measures line ends to whole pixels at the size it lays out; this small allowance (2.5% of the letter size)
  // makes the website break lines in the same places (checked against the app's own layouts: npm run check:design).
  const fits = (s: string) => measure(s.trimEnd()) <= maxWidth + size * 0.025
  const lines: string[] = []
  let current = ''
  for (const token of tokens(text)) {
    if (fits(current + token)) { current += token; continue }
    if (current.trim()) { lines.push(current); current = '' }
    if (fits(token)) { current = token; continue }
    // A word too long for a line breaks between letters.
    // (without the allowance: Android is strict here)
    const fitsStrict = (t: string) => measure(t.trimEnd()) <= maxWidth
    for (const ch of Array.from(token)) {
      if (fitsStrict(current + ch) || !current) current += ch
      else { lines.push(current); current = ch }
    }
  }
  if (current.trim() || lines.length === 0) lines.push(current)

  let shown = lines.map((l) => l.trimEnd())
  if (shown.length > 2) {
    // Two lines at most: the second ends with "…" where the rest is cut off.
    let rest = lines.slice(1).join('').trimEnd()
    while (rest && !fits(rest + '…')) rest = Array.from(rest).slice(0, -1).join('').trimEnd()
    shown = [shown[0], rest + '…']
  }
  const lineHeight = metrics.lineHeight * size
  return {
    lines: shown.map((t) => ({ text: t, width: measure(t) })),
    height: shown.length * lineHeight,
    baselines: shown.map((_, i) => metrics.baseline * size + i * lineHeight),
  }
}
