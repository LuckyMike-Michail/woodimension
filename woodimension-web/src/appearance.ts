/**
 * Every Appearance option from the Android app (Profile › Appearance), kept in this browser only and applied through
 * the site's colour variables, fonts and motion settings. Colour themes are built the way the app builds them
 * (designsystem/theme/ColorThemes.kt): a main and an accent colour, turned into a full palette of Material tones.
 */
import { useSyncExternalStore } from 'react'
import { readPref, writePref } from './storage'

export type ColorThemeId = 'woodimension' | 'forest' | 'ocean' | 'lavender' | 'rose' | 'honey' | 'slate' | 'custom'
export type AppFontId = 'website' | 'rounded' | 'flex' | 'system' | 'serif'
export type TextSizeId = 'default' | 'large' | 'largest'
export type PillStyle = 'calm' | 'bouncy' | 'jelly' | 'liquid' | 'hop' | 'magnet'
export type PageTransitionId = 'slide' | 'fade' | 'zoom' | 'cardswipe' | 'depth' | 'expand' | 'living'

export interface Appearance {
  colorTheme: ColorThemeId
  customMain: string
  customAccent: string
  highContrast: boolean
  /** 0 (subtle) to 4 (strong): how much the main colour tints cards (not for Woodimension's own theme). */
  highlight: number
  borders: boolean
  /** 0 to 4: index into BORDER_WIDTHS. */
  borderWidth: number
  font: AppFontId
  bold: boolean
  textSize: TextSizeId
  unit: 'cm' | 'in'
  navLabels: boolean
  /** Swipe sideways on a tab to move to the next one, the page following the finger. */
  swipeTabs: boolean
  pill: PillStyle
  pageTransition: PageTransitionId
  /** 0 (softer) to 11 (rougher); 5 is the usual feel. */
  strength: number
  haptics: boolean
}

export const DEFAULT_APPEARANCE: Appearance = {
  colorTheme: 'woodimension', customMain: '#b5651d', customAccent: '#3d6b35',
  highContrast: false, highlight: 2, borders: false, borderWidth: 1,
  font: 'website', bold: false, textSize: 'default', unit: 'cm',
  navLabels: true, swipeTabs: false, pill: 'jelly', pageTransition: 'slide', strength: 5, haptics: true,
}

export const COLOR_THEMES: { id: ColorThemeId; label: string; seeds?: [string, string] }[] = [
  { id: 'woodimension', label: 'Woodimension' },
  { id: 'forest', label: 'Forest', seeds: ['#3d6b35', '#8a5a2b'] },
  { id: 'ocean', label: 'Ocean', seeds: ['#1f6a8a', '#3e8f7a'] },
  { id: 'lavender', label: 'Lavender', seeds: ['#7357a6', '#a65780'] },
  { id: 'rose', label: 'Rose', seeds: ['#a8465f', '#b07a3a'] },
  { id: 'honey', label: 'Honey', seeds: ['#a8741a', '#5e7d3a'] },
  { id: 'slate', label: 'Slate', seeds: ['#4e6170', '#8a6a50'] },
  { id: 'custom', label: 'Custom' },
]
export const BORDER_WIDTHS = [1, 1.5, 2, 3, 4]
export const TEXT_SIZES: { id: TextSizeId; label: string; scale: number }[] = [
  { id: 'default', label: 'Default', scale: 1 }, { id: 'large', label: 'Large', scale: 1.15 }, { id: 'largest', label: 'Largest', scale: 1.3 },
]
export const APP_FONTS: { id: AppFontId; label: string; note: string }[] = [
  { id: 'website', label: 'DM Sans', note: 'The website’s own look.' },
  { id: 'rounded', label: 'Google Sans Flex Rounded', note: 'Soft, round letter ends, like the app.' },
  { id: 'flex', label: 'Google Sans Flex', note: 'The same family with standard letter ends.' },
  { id: 'system', label: 'System font', note: 'Your device’s own font.' },
  { id: 'serif', label: 'Serif', note: 'A classic, bookish look.' },
]
export const PILL_STYLES: { id: PillStyle; label: string; description: string }[] = [
  { id: 'calm', label: 'Calm', description: 'The highlight glides to the new tab with no bounce.' },
  { id: 'bouncy', label: 'Bouncy', description: 'A small bounce as it arrives.' },
  { id: 'jelly', label: 'Jelly', description: 'It stretches as it moves and the icon pops.' },
  { id: 'liquid', label: 'Liquid', description: 'It flows like a drop: long and thin on the way, round when it settles.' },
  { id: 'hop', label: 'Hop', description: 'It hops to the new tab and lands with a squash.' },
  { id: 'magnet', label: 'Magnet', description: 'It glides, then a magnet snaps it into place.' },
]
export const PAGE_TRANSITIONS: { id: PageTransitionId; label: string; description: string; isNew?: boolean }[] = [
  { id: 'slide', label: 'Slide', description: 'The new page slides in while the old one drifts away.' },
  { id: 'fade', label: 'Fade', description: 'One page fades into the next, with no movement.' },
  { id: 'zoom', label: 'Zoom', description: 'The new page grows in from slightly smaller.' },
  { id: 'cardswipe', label: 'Card swipe', description: 'Pages are a deck of cards: changing tabs pulls the top card off to that side; deeper pages come in from the left.', isNew: true },
  { id: 'depth', label: 'Depth stack', description: 'The new page slides over while the one underneath sinks back.', isNew: true },
  { id: 'expand', label: 'Expand', description: 'The new page grows out of the spot you tapped.', isNew: true },
  { id: 'living', label: 'Living', description: 'Pages drop in with a bounce.', isNew: true },
]

// ---- store -------------------------------------------------------------------------------------------------------

let current: Appearance = { ...DEFAULT_APPEARANCE, ...readPref<Partial<Appearance>>('appearance', {}) }
const listeners = new Set<() => void>()

export function getAppearance(): Appearance { return current }

export function setAppearance(change: Partial<Appearance>) {
  current = { ...current, ...change }
  writePref('appearance', current)
  applyAppearance()
  listeners.forEach((l) => l())
}

export function useAppearance(): Appearance {
  return useSyncExternalStore((l) => { listeners.add(l); return () => listeners.delete(l) }, () => current)
}

// ---- colour ------------------------------------------------------------------------------------------------------

type Lab = [number, number, number]
const toLinear = (c: number) => (c <= 0.04045 ? c / 12.92 : ((c + 0.055) / 1.055) ** 2.4)
const fromLinear = (c: number) => (c <= 0.0031308 ? 12.92 * c : 1.055 * c ** (1 / 2.4) - 0.055)
function hexToLab(hex: string): Lab {
  const n = parseInt(hex.replace('#', ''), 16)
  const [r, g, b] = [(n >> 16) & 255, (n >> 8) & 255, n & 255].map((v) => toLinear(v / 255))
  const x = (0.4124 * r + 0.3576 * g + 0.1805 * b) / 0.95047
  const y = 0.2126 * r + 0.7152 * g + 0.0722 * b
  const z = (0.0193 * r + 0.1192 * g + 0.9505 * b) / 1.08883
  const f = (t: number) => (t > 216 / 24389 ? Math.cbrt(t) : (24389 / 27 * t + 16) / 116)
  return [116 * f(y) - 16, 500 * (f(x) - f(y)), 200 * (f(y) - f(z))]
}
function labToRgb([l, a, b]: Lab): [number, number, number] {
  const fy = (l + 16) / 116, fx = fy + a / 500, fz = fy - b / 200
  const inv = (t: number) => (t ** 3 > 216 / 24389 ? t ** 3 : (116 * t - 16) / (24389 / 27))
  const x = inv(fx) * 0.95047, y = inv(fy), z = inv(fz) * 1.08883
  return [
    3.2406 * x - 1.5372 * y - 0.4986 * z,
    -0.9689 * x + 1.8758 * y + 0.0415 * z,
    0.0557 * x - 0.204 * y + 1.057 * z,
  ].map(fromLinear) as [number, number, number]
}
const hex = (rgb: number[]) => '#' + rgb.map((v) => Math.round(Math.min(1, Math.max(0, v)) * 255).toString(16).padStart(2, '0')).join('')

/** The colour's hue at lightness [tone] (CIE L*), its colourfulness scaled by [chroma] and kept on screen. */
function atTone(seed: string, tone: number, chroma = 1): string {
  const [, a0, b0] = hexToLab(seed)
  let a = a0 * chroma, b = b0 * chroma
  for (let i = 0; i < 16; i++) {
    const rgb = labToRgb([tone, a, b])
    if (rgb.every((v) => v >= -0.002 && v <= 1.002)) return hex(rgb)
    a *= 0.85; b *= 0.85
  }
  return hex(labToRgb([tone, 0, 0]))
}

/** The palette the site's CSS uses (its colour variables), for one theme in light or dark. */
type Palette = Record<string, string>

const WOOD_LIGHT: Palette = {
  ink: '#30251e', muted: '#6f6357', green: '#355844', 'green-2': '#4f735a', cream: '#f8f3e8', terracotta: '#e39569',
  surface: '#fffaf1', 'surface-2': '#f0e7d7', line: '#dfd3c1', 'on-green': '#f8f3e8',
  'tag-forest-bg': '#dce9d8', 'tag-forest': '#31533e', 'tag-terra-bg': '#f6d1bf', 'tag-terra': '#78442d', 'tag-beige-bg': '#eee0b9', 'tag-beige': '#6f572b',
}
const WOOD_DARK: Palette = {
  ink: '#f4eadb', muted: '#c0b5a6', green: '#9ac39b', 'green-2': '#b7d7af', cream: '#241d18', terracotta: '#e99b72',
  surface: '#312720', 'surface-2': '#43352a', line: '#5d4a3b', 'on-green': '#1c2a1f',
  'tag-forest-bg': '#2f4634', 'tag-forest': '#cfe6cd', 'tag-terra-bg': '#5a3526', 'tag-terra': '#f8d4c2', 'tag-beige-bg': '#4d4026', 'tag-beige': '#f1e2b8',
}

function seededPalette(main: string, accent: string, dark: boolean): Palette {
  const p = (t: number) => atTone(main, t), s = (t: number) => atTone(main, t, 0.35), a = (t: number) => atTone(accent, t)
  const n = (t: number) => atTone(main, t, 0.06), nv = (t: number) => atTone(main, t, 0.12)
  return dark ? {
    ink: n(90), muted: nv(80), green: p(80), 'green-2': p(88), cream: n(6), terracotta: a(78),
    surface: n(12), 'surface-2': n(22), line: nv(30), 'on-green': p(20),
    'tag-forest-bg': p(30), 'tag-forest': p(90), 'tag-terra-bg': a(30), 'tag-terra': a(90), 'tag-beige-bg': s(30), 'tag-beige': s(90),
  } : {
    ink: n(10), muted: nv(30), green: p(40), 'green-2': p(50), cream: n(98), terracotta: a(60),
    surface: n(100), 'surface-2': n(92), line: nv(80), 'on-green': p(100),
    'tag-forest-bg': p(90), 'tag-forest': p(10), 'tag-terra-bg': a(90), 'tag-terra': a(10), 'tag-beige-bg': s(90), 'tag-beige': s(10),
  }
}

const LIGHT_HIGHLIGHT = [0.03, 0.05, 0.08, 0.12, 0.16]
const DARK_HIGHLIGHT = [0.06, 0.1, 0.14, 0.2, 0.28]

/** Mixes [base] towards [tint] by [amount] (0..1). */
function mix(base: string, tint: string, amount: number): string {
  const b = parseInt(base.slice(1), 16), t = parseInt(tint.slice(1), 16)
  const ch = (v: number, s: number) => (v >> s) & 255
  return '#' + [16, 8, 0].map((s) => Math.round(ch(b, s) + (ch(t, s) - ch(b, s)) * amount).toString(16).padStart(2, '0')).join('')
}

// ---- applying ----------------------------------------------------------------------------------------------------

const PALETTE_KEYS = Object.keys(WOOD_LIGHT)

function isDark(): boolean {
  const t = document.documentElement.dataset.theme
  return t === 'dark' || t === 'oled' || (t !== 'light' && matchMedia('(prefers-color-scheme: dark)').matches)
}

/** Applies the current appearance to the page (colours, fonts, sizes and motion). */
export function applyAppearance() {
  const a = current
  const root = document.documentElement
  const dark = isDark()
  const black = root.dataset.theme === 'oled'
  const theme = COLOR_THEMES.find((t) => t.id === a.colorTheme)
  const seeds: [string, string] | undefined = a.colorTheme === 'custom' ? [a.customMain, a.customAccent] : theme?.seeds
  const own = !seeds
  if (own && !a.highContrast && !black) {
    // Woodimension's own colours come straight from the stylesheet.
    PALETTE_KEYS.forEach((k) => root.style.removeProperty(`--${k}`))
  } else {
    const palette = { ...(seeds ? seededPalette(seeds[0], seeds[1], dark) : dark ? WOOD_DARK : WOOD_LIGHT) }
    if (black) Object.assign(palette, { cream: '#000000', surface: '#080808', 'surface-2': '#151515', line: '#333333' })
    if (!own || black) {
      // Highlight strength: the main colour tints cards and rows (the app does this for every theme but its own).
      const step = (dark ? DARK_HIGHLIGHT : LIGHT_HIGHLIGHT)[Math.min(4, Math.max(0, a.highlight))]
      palette.surface = mix(palette.surface, palette.green, step)
      palette['surface-2'] = mix(palette['surface-2'], palette.green, step + 0.03)
    }
    if (a.highContrast) Object.assign(palette, { muted: palette.ink, line: mix(palette.line, palette.ink, 0.5) })
    PALETTE_KEYS.forEach((k) => root.style.setProperty(`--${k}`, palette[k]))
  }
  root.classList.toggle('high-contrast', a.highContrast)
  root.classList.toggle('borders', a.borders)
  root.style.setProperty('--button-border', `${BORDER_WIDTHS[a.borderWidth] ?? 1.5}px`)
  root.dataset.font = a.font
  if (a.font === 'rounded' || a.font === 'flex') loadGoogleSansFlex()
  root.classList.toggle('bold-text', a.bold)
  root.style.fontSize = `${(TEXT_SIZES.find((t) => t.id === a.textSize)?.scale ?? 1) * 100}%`
  root.classList.toggle('nav-icons-only', !a.navLabels)
  root.classList.toggle('swipe-tabs', a.swipeTabs)
  root.dataset.pill = a.pill
  root.dataset.transition = a.pageTransition
  root.dataset.strength = a.strength <= 2 ? 'soft' : a.strength >= 8 ? 'rough' : 'usual'
  root.classList.toggle('haptics', a.haptics)
}

let flexLoading = false
/** Google Sans Flex for the app font choice: self-hosted, downloaded only when someone picks it. */
function loadGoogleSansFlex() {
  if (flexLoading) return
  flexLoading = true
  const face = new FontFace('Google Sans Flex', `url(${import.meta.env.BASE_URL}fonts/GoogleSansFlex.woff2) format('woff2')`, { weight: '1 1000', display: 'swap' })
  face.load().then((f) => document.fonts.add(f)).catch(() => { flexLoading = false })
}

/** Haptic feedback is possible here (Android browsers; iPhones don't let websites vibrate). */
export const canVibrate = typeof navigator !== 'undefined' && 'vibrate' in navigator

let started = false
/** Applies the appearance now and keeps it applied when the light or dark theme changes. */
export function startAppearance() {
  if (started) return
  started = true
  applyAppearance()
  new MutationObserver(applyAppearance).observe(document.documentElement, { attributes: true, attributeFilter: ['data-theme'] })
  matchMedia('(prefers-color-scheme: dark)').addEventListener('change', applyAppearance)
  // Haptics: a short tick on taps, where the browser can.
  document.addEventListener('pointerdown', (e) => {
    if (!current.haptics || !canVibrate) return
    if ((e.target as Element | null)?.closest('button, a, [role=switch], [role=radio]')) navigator.vibrate?.(8)
  }, { passive: true })
  // Expand: remember where the last tap was, so the next page grows from there.
  document.addEventListener('pointerdown', (e) => {
    document.documentElement.style.setProperty('--tap-x', `${Math.round(e.clientX)}px`)
    document.documentElement.style.setProperty('--tap-y', `${Math.round(e.clientY)}px`)
  }, { passive: true, capture: true })
}
