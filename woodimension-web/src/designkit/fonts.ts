/**
 * The engraving fonts, the very files the Android app, Studio and the watch use (designkit/assets/fonts/engraving),
 * served from this site (no font service sees visitors). One fixed font per style, so text looks and breaks exactly as
 * it will be engraved.
 */
import type { FontId } from '../data/design'

const FILES: Record<FontId, string> = {
  rounded: 'Rounded', classic: 'Classic', modern: 'Modern', typewriter: 'Typewriter', script: 'Script',
}

/** The CSS font-family name each style is registered under. */
export const engravingFamily = (font: FontId) => `WD Engrave ${FILES[font]}`

const loading = new Map<FontId, Promise<void>>()

/** Loads one engraving font (once); resolves when it's ready to measure and draw. */
export function loadEngravingFont(font: FontId): Promise<void> {
  let p = loading.get(font)
  if (!p) {
    const face = new FontFace(engravingFamily(font), `url(${import.meta.env.BASE_URL}fonts/engraving/${FILES[font]}.woff2) format('woff2')`, { weight: '600', display: 'block' })
    p = face.load().then((f) => { document.fonts.add(f) }).catch(() => undefined)
    loading.set(font, p)
  }
  return p
}

let ctx: CanvasRenderingContext2D | null = null

/** A text width measurer for [font] at [size] px (the browser's own text shaping, with kerning, like Android's). */
export function measurerFor(font: FontId, size: number): (text: string) => number {
  ctx ??= document.createElement('canvas').getContext('2d')
  const c = ctx
  return (text) => {
    if (!c) return text.length * size * 0.6
    c.font = `600 ${size}px "${engravingFamily(font)}"`
    return c.measureText(text).width
  }
}
