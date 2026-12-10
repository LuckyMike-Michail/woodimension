import { useEffect, useId, useState } from 'react'
import { woodPhoto } from '../designkit/woodPhotos'
import { DEPTHS, FONTS, CENTRED, PHOTO_SENT_SEPARATELY, SIZES, type Design, type FontId, type ShapeId } from '../data/design'
import { usePhoto } from '../data/photos'
import { photoBox, placePhoto } from '../designkit/photoBox'
import { BurnFilter } from './PhotoControls'
import { pieceFor, useDesignData, type DesignData, type PieceData } from '../designkit/data'
import { engravingFamily, loadEngravingFont, measurerFor } from '../designkit/fonts'
import { layoutText } from '../designkit/textLayout'
import { useAppearance } from '../appearance'

/** "6.0 × 3.9 cm" or "2.4 × 1.5 in": the piece's approximate size (the app's own estimate). */
function pieceSizeText(piece: PieceData, unit: 'cm' | 'in'): string {
  const f = (mm: number) => (unit === 'in' ? (mm / 25.4).toFixed(1) : mm >= 100 ? (mm / 10).toFixed(0) : (mm / 10).toFixed(1))
  return `${f(piece.widthMm)} × ${f(piece.heightMm)} ${unit}`
}

/** Drawing area is 340 × 260; shapes are centred around (170, 125). */
const CX = 170
const CY = 125

interface ShapeGeometry {
  d: string
  /** Keyring or ribbon hole, if the product has one. */
  hole?: [number, number]
  /** Where the engraving sits and how wide it may get. */
  text: { x: number; y: number; maxWidth: number; base: number; vertical?: boolean }
}

function flowerPath(lobes: number, radius: number, bulge: number) {
  const points = Array.from({ length: lobes }, (_, i) => {
    const a = (Math.PI * 2 * i) / lobes - Math.PI / 2
    return [CX + radius * Math.cos(a), CY + radius * Math.sin(a)].map((n) => n.toFixed(1)).join(' ')
  })
  return `M${points[0]} ${points.map((_, i) => `A${bulge} ${bulge} 0 0 1 ${points[(i + 1) % lobes]}`).join(' ')}Z`
}

/** Hand-drawn fallbacks for the first products, used only until the design data has loaded. */
const GEOMETRY: Partial<Record<ShapeId, ShapeGeometry>> = {
  tag: { d: 'M104 60H236a34 34 0 0 1 34 34V156a34 34 0 0 1-34 34H104a34 34 0 0 1-34-34V94a34 34 0 0 1 34-34Z', hole: [98, 125], text: { x: 184, y: 125, maxWidth: 136, base: 26 } },
  circle: { d: 'M80 125a90 90 0 1 0 180 0a90 90 0 1 0-180 0Z', hole: [170, 55], text: { x: 170, y: 132, maxWidth: 150, base: 26 } },
  hexagon: { d: 'M170 33L250 79V171L170 217L90 171V79Z', hole: [170, 60], text: { x: 170, y: 132, maxWidth: 140, base: 24 } },
  shield: { d: 'M100 48H240V120C240 168 207 198 170 218C133 198 100 168 100 120Z', hole: [170, 72], text: { x: 170, y: 132, maxWidth: 120, base: 22 } },
  heart: { d: 'M170 212S70 152 86 88C95 52 140 44 170 78C200 44 245 52 254 88C270 152 170 212 170 212Z', hole: [124, 84], text: { x: 170, y: 132, maxWidth: 120, base: 22 } },
  flower: { d: flowerPath(8, 76, 32), hole: [170, 58], text: { x: 170, y: 132, maxWidth: 118, base: 22 } },
  square: { d: 'M116 35H224a36 36 0 0 1 36 36V179a36 36 0 0 1-36 36H116a36 36 0 0 1-36-36V71a36 36 0 0 1 36-36Z', text: { x: 170, y: 132, maxWidth: 150, base: 26 } },
  bookmark: { d: 'M148 22H192a10 10 0 0 1 10 10V222a10 10 0 0 1-10 10H148a10 10 0 0 1-10-10V32a10 10 0 0 1 10-10Z', hole: [170, 42], text: { x: 170, y: 140, maxWidth: 160, base: 24, vertical: true } },
  arch_bookmark: { d: 'M138 54A32 32 0 0 1 202 54V222a10 10 0 0 1-10 10H148a10 10 0 0 1-10-10Z', hole: [170, 48], text: { x: 170, y: 145, maxWidth: 150, base: 24, vertical: true } },
}

/** Simple illustrations for products that Creative Studio can't design yet. */
function Illustration({ category, grain }: { category: string; grain: string }) {
  const wood = { fill: `url(#${grain})`, stroke: '#7e593d', strokeWidth: 5, strokeLinejoin: 'round' as const }
  switch (category) {
    case 'phone_stand':
      return <g><path d="M120 214L150 52H198L176 214Z" {...wood} /><rect x="96" y="200" width="150" height="20" rx="8" {...wood} /><rect x="158" y="70" width="28" height="8" rx="4" fill="#7e593d" opacity=".35" /></g>
    case 'photo_frame':
      return <path d="M90 40H250V210H90ZM115 65V185H225V65Z" fillRule="evenodd" {...wood} />
    case 'wall_art':
      return <g><rect x="76" y="40" width="188" height="170" rx="14" {...wood} /><path d="M80 170L130 110L165 145L205 95L260 160V206H80Z" fill="#c8935e" opacity=".9" /><path d="M80 190L120 155L170 185L215 150L260 185V206H80Z" fill="#a7774d" /><circle cx="222" cy="72" r="14" fill="#efc88a" /></g>
    case 'christmas_ornament':
      return <g><path d="M170 20V44" stroke="#b35b3a" strokeWidth="4" /><rect x="156" y="42" width="28" height="18" rx="5" fill="#a7774d" /><circle cx="170" cy="138" r="80" {...wood} /><path d="M98 120C140 140 200 140 242 120M98 158C140 178 200 178 242 158" fill="none" stroke="#a7774d" strokeWidth="4" opacity=".6" /></g>
    case 'name_stand':
      return <g><rect x="62" y="80" width="216" height="104" rx="40" {...wood} /><rect x="96" y="184" width="148" height="26" rx="8" {...wood} /></g>
    case 'desk_organiser':
      return <g><path d="M80 90H260V210H80Z" {...wood} /><path d="M110 60H160V90H110ZM180 74H230V90H180Z" {...wood} /></g>
    case 'model_kit':
      return <g><rect x="78" y="44" width="184" height="164" rx="12" {...wood} /><path d="M108 74h46v40h-46zM176 74h56v26h-56zM108 136h80v44h-80zM206 120h26v60h-26z" fill="none" stroke="#7e593d" strokeWidth="3" strokeDasharray="6 5" opacity=".7" /></g>
    case 'gaming_decor':
      return <path d="M110 80H230C262 80 280 120 284 160C288 196 258 208 240 186L222 164H118L100 186C82 208 52 196 56 160C60 120 78 80 110 80Z" {...wood} />
    default:
      return <rect x="72" y="62" width="196" height="126" rx="22" {...wood} />
  }
}

const FALLBACK_SHAPE: Record<string, ShapeId> = { keychain: 'tag', bookmark: 'bookmark', coaster: 'circle' }

const ENGRAVE = '#5c402d'
/** Products whose text shrinks so the longest word fits on one line (the app's ProductPieces text spots). */
const WORD_FIT = new Set(['name_stand', 'gaming_decor', 'wall_art', 'christmas_ornament', 'phone_stand', 'mini_sign', 'photo_frame', 'desk_organiser'])

/**
 * A Creative Studio design drawn from the app's own geometry (designkit), in the engraving fonts: exactly what Studio's
 * laser file engraves. Millimetres, fitted into the preview's 340 × 260 box.
 */
function DesignArt({ piece, data, design, grain, clip }: { piece: PieceData; data: DesignData; design: Partial<Design>; grain: string; clip: string }) {
  const font: FontId = design.font ?? 'rounded'
  const [fontReady, setFontReady] = useState(false)
  useEffect(() => {
    let live = true
    setFontReady(false)
    loadEngravingFont(font).then(() => { if (live) setFontReady(true) })
    return () => { live = false }
  }, [font])
  const depth = DEPTHS.find((d) => d.id === design.depth) ?? DEPTHS[1]
  const photo = woodPhoto(design)
  const typed = (design.text ?? '').trim()
  // Like the app: a faint "Your text" until something is typed (but not over a photo, where text is optional).
  const text = typed || (design.photo ? '' : 'Your text')
  // The customer's photo (photoBox in DesignGeometry.kt): centred on the text's spot, as wide as the text may run.
  const userPhoto = usePhoto(design.photo && design.photo !== PHOTO_SENT_SEPARATELY ? design.photo : undefined)
  const box = design.photo ? photoBox(piece, design.photoSize ?? 'm') : null
  // As the customer cropped it (drawn inside the box only; zoomed out, plain wood around it).
  const placed = box && userPhoto ? placePhoto(design.photoCrop ?? CENTRED, userPhoto.w, userPhoto.h, box) : null
  // The newer products shrink a long word to stay on one line, as the app does (DesignGeometry's text spot).
  const longest = Math.max(4, ...text.split(/s+/).map((w) => w.length))
  const fitWord = WORD_FIT.has(design.category ?? '') ? (piece.text.maxWidthMm / (0.64 * longest)) : Infinity
  const fontMm = Math.min(piece.text.fontMm, fitWord) * (data.textSizes[design.size ?? 'm'] ?? 1)
  const measure100 = measurerFor(font, 100)
  const layout = layoutText(text, piece.text.maxWidthMm, fontMm, data.fonts[font], (t) => (measure100(t) * fontMm) / 100)
  const top = piece.text.y - layout.height / 2
  const parts = design.pattern && design.pattern !== 'none' ? piece.patterns[design.pattern] : undefined
  const fit = Math.min(300 / piece.widthMm, 205 / piece.heightMm)
  const ox = 170 - (piece.widthMm * fit) / 2
  const oy = 120 - (piece.heightMm * fit) / 2
  return (
    <g transform={`translate(${ox} ${oy}) scale(${fit})`}>
      <defs><clipPath id={clip}><path d={piece.outline} /></clipPath></defs>
      <path d={piece.outline} fill={`url(#${grain})`} stroke="#7e593d" strokeWidth={1.6 / fit} strokeLinejoin="round" />
      {/* The real wood, where this piece has been photographed; its burnt edge is drawn again on top. */}
      {photo && <>
        <image href={photo} x={0} y={0} width={piece.widthMm} height={piece.heightMm} preserveAspectRatio="none" clipPath={`url(#${clip})`} />
        <path d={piece.outline} fill="none" stroke="#7e593d" strokeWidth={1.6 / fit} strokeLinejoin="round" />
      </>}
      {/* Layered wall art: each layer glued on top, with a shadow, a little darker the further back it is. */}
      {piece.layers?.map((d, i) => (
        <g key={`layer${i}`}>
          <path d={d} fill="#000" opacity={0.25} transform={`translate(${0.6 / fit * 2} ${1.2 / fit * 2})`} />
          <path d={d} fill={`url(#${grain})`} stroke="#7e593d" strokeWidth={1.2 / fit} strokeLinejoin="round" />
          <path d={d} fill="#000" opacity={0.12 - i * 0.05} />
        </g>
      ))}
      {box && (userPhoto && placed ? (
        <g clipPath={`url(#${clip})`}>
          <defs><BurnFilter id={`${clip}-burn`} strength={depth.alpha} /></defs>
          <svg x={box.x} y={box.y} width={box.w} height={box.h} overflow="hidden">
            <image href={userPhoto.url} x={placed.x - box.x} y={placed.y - box.y} width={placed.w} height={placed.h} preserveAspectRatio="none"
              filter={`url(#${clip}-burn)`} style={{ mixBlendMode: 'multiply' }} />
          </svg>
        </g>
      ) : design.photo === PHOTO_SENT_SEPARATELY ? <rect x={box.x} y={box.y} width={box.w} height={box.h} fill={ENGRAVE} opacity={0.18} /> : null)}
      <g clipPath={`url(#${clip})`} opacity={depth.alpha * 0.55} fill={ENGRAVE}>
        {parts?.dots.map(([cx, cy, r], i) => <circle key={`d${i}`} cx={cx} cy={cy} r={r} />)}
        {parts?.fills.map((d, i) => <path key={`f${i}`} d={d} />)}
        {parts?.lines.map((l, i) => (
          <path key={`l${i}`} d={l.d} fill="none" stroke={ENGRAVE} strokeWidth={l.width} strokeLinecap={l.round ? 'round' : 'butt'} strokeDasharray={l.dash?.join(' ')} />
        ))}
      </g>
      {fontReady && (
        // The clip on the outer layer, the rotation (bookmarks) on the inner one, so the outline isn't turned too.
        <g clipPath={`url(#${clip})`}><g transform={piece.text.rotate ? `rotate(-90 ${piece.text.x} ${piece.text.y})` : undefined}
          fontFamily={`"${engravingFamily(font)}"`} fontWeight={600} fontSize={fontMm} textAnchor="middle" fill={ENGRAVE}>
          {layout.lines.map((line, i) => (
            <g key={i}>
              {typed && depth.glow > 0 && <text x={piece.text.x} y={top + layout.baselines[i] + 0.12} fill="#f8e2b8" opacity=".75">{line.text}</text>}
              <text x={piece.text.x} y={top + layout.baselines[i]} opacity={typed ? depth.alpha : 0.25}>{line.text}</text>
            </g>
          ))}
        </g></g>
      )}
      {piece.holes.map((d, i) => <path key={`h${i}`} d={d} fill="#6d4c35" opacity=".8" />)}
    </g>
  )
}

export function ProductPreview({ design, category, large = false, caption = true }: { design?: Partial<Design>; category?: string; large?: boolean; caption?: boolean }) {
  const uid = useId().replace(/:/g, '')
  const grain = `grain-${uid}`
  const clip = `clip-${uid}`
  const pat = `pattern-${uid}`
  const cat = design?.category ?? category ?? 'keychain'
  const shapeId = design?.shape ?? FALLBACK_SHAPE[cat]
  const geometry = shapeId ? GEOMETRY[shapeId] : undefined
  const font = FONTS.find((f) => f.id === design?.font) ?? FONTS[0]
  const size = SIZES.find((s) => s.id === design?.size) ?? SIZES[1]
  const depth = DEPTHS.find((d) => d.id === design?.depth) ?? DEPTHS[1]
  const pattern = design?.pattern ?? 'none'
  const text = (design?.text ?? '').trim() || (design ? 'YOUR IDEA' : '')
  const data = useDesignData()
  const unit = useAppearance().unit
  const piece = data && shapeId ? pieceFor(data, cat, shapeId, design?.pieceSize ?? 'medium') : undefined

  let fontSize = 0
  if (geometry && text) {
    // Shrink long text so it stays on the piece.
    fontSize = Math.min(geometry.text.base * size.scale, geometry.text.maxWidth / (font.width * text.length))
  }
  const t = geometry?.text
  const textTransform = t?.vertical ? `rotate(-90 ${t.x} ${t.y})` : undefined
  const engrave = '#5c402d'

  return (
    <div className={`preview ${large ? 'preview-large' : ''}`}>
      <svg viewBox="0 0 340 260" role="img" aria-label={`${cat.replace('_', ' ')} illustration, not a photograph`}>
        <defs>
          <linearGradient id={grain} x1="0" x2="1" y1="0" y2=".35">
            <stop stopColor="#d8ad70" /><stop offset=".5" stopColor="#efc88a" /><stop offset="1" stopColor="#c8935e" />
          </linearGradient>
          {geometry && <clipPath id={clip}><path d={geometry.d} /></clipPath>}
          {pattern === 'stars' && <pattern id={pat} width="34" height="34" patternUnits="userSpaceOnUse"><path d="M17 7l2.6 7.4L27 17l-7.4 2.6L17 27l-2.6-7.4L7 17l7.4-2.6Z" fill={engrave} /></pattern>}
          {pattern === 'dots' && <pattern id={pat} width="18" height="18" patternUnits="userSpaceOnUse"><circle cx="9" cy="9" r="2.6" fill={engrave} /></pattern>}
          {pattern === 'leaves' && <pattern id={pat} width="40" height="34" patternUnits="userSpaceOnUse"><path d="M8 26C8 14 18 8 30 8C30 20 20 26 8 26ZM8 26L24 13" fill="none" stroke={engrave} strokeWidth="2.2" strokeLinecap="round" /></pattern>}
          {pattern === 'waves' && <pattern id={pat} width="40" height="16" patternUnits="userSpaceOnUse"><path d="M0 8C10 0 10 0 20 8S30 16 40 8" fill="none" stroke={engrave} strokeWidth="2.4" /></pattern>}
        </defs>
        <ellipse cx="170" cy="234" rx="112" ry="14" fill="#9b6d49" opacity=".22" />
        {piece && data ? (
          <DesignArt piece={piece} data={data} design={{ ...design, category: cat as Design['category'], shape: shapeId }} grain={grain} clip={`${clip}-art`} />
        ) : geometry ? (
          <g>
            <path d={geometry.d} fill={`url(#${grain})`} stroke="#7e593d" strokeWidth="5" strokeLinejoin="round" />
            <g clipPath={`url(#${clip})`}>
              <path d="M60 100c50-30 90 30 220-6M60 150c45-22 95 30 220-8M60 200c55-20 100 24 220-4" fill="none" stroke="#a7774d" opacity=".22" strokeWidth="4" />
              {pattern !== 'none' && pattern !== 'border' && <rect width="340" height="260" fill={`url(#${pat})`} opacity={0.3 * depth.alpha} />}
            </g>
            {pattern === 'border' && <path d={geometry.d} transform={`translate(${CX} ${CY}) scale(.84) translate(${-CX} ${-CY})`} fill="none" stroke={engrave} strokeWidth="3" opacity={depth.alpha} />}
            {geometry.hole && <circle cx={geometry.hole[0]} cy={geometry.hole[1]} r="9" fill="#6d4c35" opacity=".8" />}
            {text && t && (
              <g transform={textTransform} fontFamily={font.stack} fontWeight={font.weight} fontSize={fontSize.toFixed(1)} textAnchor="middle" dominantBaseline="middle">
                {depth.glow > 0 && <text x={t.x} y={t.y + depth.glow} fill="#f8e2b8" opacity=".75">{text}</text>}
                <text x={t.x} y={t.y} fill={engrave} opacity={depth.alpha}>{text}</text>
              </g>
            )}
          </g>
        ) : (
          <Illustration category={cat} grain={grain} />
        )}
      </svg>
      {caption && <span className="preview-note">{piece && design ? `${piece.size ? '' : 'About '}${pieceSizeText(piece, unit)} · ` : ''}Illustrated preview · not a manufacturing specification</span>}
    </div>
  )
}
