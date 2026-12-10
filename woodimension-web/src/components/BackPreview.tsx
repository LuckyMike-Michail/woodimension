import { useEffect, useId, useState } from 'react'
import { woodPhoto } from '../designkit/woodPhotos'
import { useDesignData, pieceFor } from '../designkit/data'
import { engravingFamily, loadEngravingFont, measurerFor } from '../designkit/fonts'
import { FONTS, LOGO_SIDES, SIZES, MAX_TEXT, PHOTO_SENT_SEPARATELY, CENTRED, type Design } from '../data/design'
import { usePhoto } from '../data/photos'
import { placePhoto } from '../designkit/photoBox'
import { BackPhotoControls, BurnFilter } from './PhotoControls'
import { euros, keychainPrice } from '../data/pricing'
import { ChoiceGroup, TextField, Toggle } from './ui'

/**
 * A keychain's back as you'd see it turned over, drawn from the app's own layout (designkit's back geometry): the
 * Woodimension logo badge, or a personalised back with the logo, a divider and text or a picture.
 */
export function BackPreview({ design }: { design: Design }) {
  const data = useDesignData()
  const uid = useId().replace(/:/g, '')
  const [, setFontReady] = useState(0)
  useEffect(() => { loadEngravingFont(design.backFont).then(() => setFontReady((n) => n + 1)) }, [design.backFont])
  const piece = data ? pieceFor(data, 'keychain', design.shape, design.pieceSize) : undefined
  const backPhoto = usePhoto(design.backContent === 'photo' && design.backPhoto !== PHOTO_SENT_SEPARATELY ? design.backPhoto : undefined)
  if (!data || !piece?.back) return null
  const back = piece.back
  const side = design.backCustom ? back.custom[design.backLogoSide] : null
  const logo = side ? side.logo : back.badge
  const ink = '#5a3a22'
  const photo = woodPhoto(design)

  const logoParts = (() => {
    const [cx, cy, r] = logo
    const ring = r * 0.13
    const wWidth = r * 2 * 0.56
    const wHeight = wWidth / data.logo.aspect
    return (
      <g>
        <circle cx={cx} cy={cy} r={r - ring / 2} fill="none" stroke={ink} strokeWidth={ring} />
        <path d={data.logo.path} fill={ink} transform={`translate(${cx - wWidth / 2} ${cy - wHeight / 2}) scale(${wHeight})`} />
      </g>
    )
  })()

  let content = null
  if (side?.content) {
    const [l, t, r, b] = side.content
    const w = r - l
    const h = b - t
    if (w > 3 && h > 3) {
      if (design.backContent === 'photo') {
        const placed = backPhoto ? placePhoto(design.backPhotoCrop ?? CENTRED, backPhoto.w, backPhoto.h, { x: l, y: t, w, h }) : null
        content = backPhoto && placed ? (
          <g>
            <defs><BurnFilter id={`${uid}-burn`} strength={0.95} /></defs>
            <svg x={l} y={t} width={w} height={h} overflow="hidden">
              <image href={backPhoto.url} x={placed.x - l} y={placed.y - t} width={placed.w} height={placed.h} preserveAspectRatio="none" filter={`url(#${uid}-burn)`} style={{ mixBlendMode: 'multiply' }} />
            </svg>
          </g>
        ) : design.backPhoto === PHOTO_SENT_SEPARATELY ? <rect x={l} y={t} width={w} height={h} fill={ink} opacity={0.18} /> : null
      } else if (design.backContent === 'picture') {
        const picture = data.pictures.find((p) => p.id === design.backPicture) ?? data.pictures[0]
        const s = Math.min(w, h) * 0.8
        content = <path d={picture.d} fill={ink} transform={`translate(${(l + r) / 2 - s / 2} ${(t + b) / 2 - s / 2}) scale(${s / 24})`} />
      } else if (design.backText.trim()) {
        // One line, as big as fits (like the app): the chosen text size makes it smaller, never bigger.
        const text = design.backText.trim()
        const wide = Math.max(1, measurerFor(design.backFont, 100)(text))
        const scale = SIZES.find((x) => x.id === design.backTextSize)?.scale ?? 1
        const size = Math.min(h * 0.62, (100 * w * 0.96) / wide) * Math.min(1, scale)
        content = (
          <text x={(l + r) / 2} y={(t + b) / 2} fontSize={size} fill={ink} textAnchor="middle" dominantBaseline="central"
            style={{ fontFamily: `"${engravingFamily(design.backFont)}"`, fontWeight: 600 }}>{text}</text>
        )
      }
    }
  }
  // The back is the front turned over left to right: the shapes are symmetric, so the outline is the same.
  return (
    <svg className="back-preview" viewBox={`-2 -2 ${piece.widthMm + 4} ${piece.heightMm + 4}`} role="img" aria-label="The back of the keychain">
      <defs>
        <clipPath id={`${uid}-back`}><path d={piece.outline} transform={`translate(${piece.widthMm} 0) scale(-1 1)`} /></clipPath>
      </defs>
      <path d={piece.outline} transform={`translate(${piece.widthMm} 0) scale(-1 1)`} fill="#e8d3a8" stroke="#c8a878" strokeWidth={0.4} />
      {/* The real wood, turned over with the piece. */}
      {photo && (
        <g transform={`translate(${piece.widthMm} 0) scale(-1 1)`}>
          <clipPath id={`${uid}-wood`}><path d={piece.outline} /></clipPath>
          <image href={photo} x={0} y={0} width={piece.widthMm} height={piece.heightMm} preserveAspectRatio="none" clipPath={`url(#${uid}-wood)`} />
          <path d={piece.outline} fill="none" stroke="#c8a878" strokeWidth={0.4} />
        </g>
      )}
      {back.hole && <circle cx={back.hole[0]} cy={back.hole[1]} r={back.hole[2]} fill="rgba(0,0,0,.55)" />}
      <g clipPath={`url(#${uid}-back)`}>
        {logoParts}
        {side?.divider && <line x1={side.divider[0]} y1={side.divider[1]} x2={side.divider[2]} y2={side.divider[3]} stroke={ink} strokeWidth={0.6} strokeLinecap="round" />}
        {content}
      </g>
    </svg>
  )
}

/** Creative Studio's Back section for keychains. */
export function BackControls({ design, update, change }: { design: Design; update: <K extends keyof Design>(key: K, value: Design[K]) => void; change: (patch: Partial<Design>) => void }) {
  const data = useDesignData()
  const extra = keychainPrice(design.pieceSize, design.shape, true) - keychainPrice(design.pieceSize, design.shape)
  return (
    <div className="back-controls">
      <h3>Back</h3>
      <p className="muted-note">{design.backCustom ? 'As you’ll see it turned over.' : 'Every keychain has the Woodimension logo on the back. As you’ll see it turned over:'}</p>
      <BackPreview design={design} />
      <div className="setting-row">
        <div><strong>Personalise the back (+{euros(extra)})</strong><small>The logo moves to one side, with your text, a picture or your own photo opposite.</small></div>
        <Toggle checked={design.backCustom} onChange={(v) => update('backCustom', v)} label="Personalise the back" />
      </div>
      {design.backCustom && (
        <>
          <ChoiceGroup label="Logo" value={design.backLogoSide} onChange={(v) => update('backLogoSide', v)} options={[...LOGO_SIDES]} />
          <ChoiceGroup label="Opposite the logo" value={design.backContent} onChange={(v) => update('backContent', v)}
            options={[{ id: 'text', label: 'Text' }, { id: 'picture', label: 'Picture' }, { id: 'photo', label: 'Photo' }]} />
          {design.backContent === 'photo' ? (
            <BackPhotoControls design={design} update={update} change={change} />
          ) : design.backContent === 'text' ? (
            <>
              <TextField label="Text on the back" value={design.backText} maxLength={MAX_TEXT} placeholder={`Up to ${MAX_TEXT} characters`}
                hint={`${design.backText.length}/${MAX_TEXT}`} onChange={(e) => update('backText', e.target.value)} />
              <ChoiceGroup label="Font" variant="chips" value={design.backFont} onChange={(v) => update('backFont', v)} options={FONTS} />
              <ChoiceGroup label="Text size" value={design.backTextSize} onChange={(v) => update('backTextSize', v)} options={SIZES} />
            </>
          ) : (
            <ChoiceGroup label="Picture" variant="chips" value={design.backPicture} onChange={(v) => update('backPicture', v)}
              options={(data?.pictures ?? []).map((p) => ({ id: p.id, label: p.label }))} />
          )}
        </>
      )}
    </div>
  )
}
