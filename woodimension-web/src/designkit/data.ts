import { useEffect, useState } from 'react'

/**
 * The design geometry, made by the Android app's own design code (designkit's WebDesignDataGenerator), so the website
 * draws every piece, hole and pattern exactly as the app does and as Studio's laser files engrave it. Millimetres on
 * the real piece, top-left corner at 0, 0. Loaded only when a page draws a design.
 */
export interface PatternParts {
  dots: [number, number, number][]
  fills: string[]
  lines: { d: string; width: number; round: boolean; dash: number[] | null }[]
}
export interface PieceData {
  /** Layered wall art: its front layers, back to front (mm). */
  layers?: string[]
  category: string
  shape: string
  /** Keychains: small, medium or large; null for products with one size. */
  size?: string | null
  widthMm: number
  heightMm: number
  thicknessMm: number
  outline: string
  holes: string[]
  text: { x: number; y: number; fontMm: number; maxWidthMm: number; rotate: boolean }
  patterns: Record<string, PatternParts>
  /**
   * Keychains: the back as seen turned over (mm). [hole] and circles are [cx, cy, r]; for each logo side of a
   * personalised back, the logo, the divider [x1, y1, x2, y2] and the space for the text or picture [l, t, r, b].
   */
  back?: {
    hole: [number, number, number] | null
    badge: [number, number, number]
    custom: Record<string, { logo: [number, number, number]; divider: [number, number, number, number] | null; content: [number, number, number, number] | null }>
  } | null
}
export interface DesignData {
  textSizes: Record<string, number>
  maxText: number
  pieces: PieceData[]
  fonts: Record<string, { lineHeight: number; baseline: number }>
  /** The Woodimension W (box [aspect] wide, 1 high) and the built-in back pictures (24 x 24). */
  logo: { path: string; aspect: number }
  pictures: { id: string; label: string; d: string }[]
  /** Ready-made designs (the app's DesignIdeas): text holds {name} and {year}. */
  ideas: { id: string; title: string; summary: string; occasions: string[]; nameLabel: string | null; sampleName: string; photoHint: boolean; design: Record<string, unknown> }[]
  occasions: { id: string; label: string; months: number[] }[]
}

let cached: DesignData | null = null
let loading: Promise<DesignData> | null = null

export function loadDesignData(): Promise<DesignData> {
  if (cached) return Promise.resolve(cached)
  loading ??= import('./designData.json').then((m) => (cached = m.default as unknown as DesignData))
  return loading
}

/** The design data once it has loaded (null until then). */
export function useDesignData(): DesignData | null {
  const [data, setData] = useState<DesignData | null>(cached)
  useEffect(() => { if (!data) loadDesignData().then(setData).catch(() => undefined) }, [data])
  return data
}

export const pieceFor = (data: DesignData, category: string, shape: string, size = 'medium') =>
  data.pieces.find((p) => p.category === category && p.shape === shape && (!p.size || p.size === size))
