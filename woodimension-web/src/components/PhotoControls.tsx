import { useId, useRef, useState } from 'react'
import { CENTRED, MAX_ZOOM, PHOTO_SIZES, type Design, type PhotoCrop } from '../data/design'
import { addPhoto, usePhoto, usePhotoUrl } from '../data/photos'
import { pieceFor, useDesignData } from '../designkit/data'
import { backPhotoBox, fitZoom, photoBox, placePhoto } from '../designkit/photoBox'
import { ChoiceGroup } from './ui'

/** Photos added in this visit: kept even before the design is saved (see cleanUpPhotos). */
export const photosAddedThisVisit = new Set<string>()

/** The burn colour photos are engraved in (the preview's engraving colour), and an SVG filter that engraves a photo. */
const BURN = [0x5c / 255, 0x40 / 255, 0x2d / 255]
export function BurnFilter({ id, strength }: { id: string; strength: number }) {
  // Each pixel becomes a mix of white (no burn) and the burn colour by how dark it is (then multiplied onto the wood).
  const row = (c: number) => {
    const dark = 1 - (1 - c) * strength
    return `${0.299 * (1 - dark)} ${0.587 * (1 - dark)} ${0.114 * (1 - dark)} 0 ${dark}`
  }
  return (
    <filter id={id} colorInterpolationFilters="sRGB">
      <feColorMatrix type="matrix" values={`${row(BURN[0])} ${row(BURN[1])} ${row(BURN[2])} 0 0 0 1 0`} />
    </filter>
  )
}

/** Picks a photo: read, checked in this browser, and kept only here if it passes. */
function usePhotoPicker(onPicked: (id: string) => void) {
  const input = useRef<HTMLInputElement>(null)
  const [checking, setChecking] = useState(false)
  const [problem, setProblem] = useState('')
  const onChange = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0]
    e.target.value = ''
    if (!file) return
    setProblem('')
    setChecking(true)
    const result = await addPhoto(file)
    setChecking(false)
    if ('id' in result) {
      photosAddedThisVisit.add(result.id)
      onPicked(result.id)
    } else {
      setProblem(result.problem)
    }
  }
  const field = <input ref={input} type="file" accept="image/*" hidden onChange={onChange} />
  return { field, pick: () => input.current?.click(), checking, problem }
}

export function PhotoPrivacyNote() {
  return (
    <p className="muted-note">
      🔒 Your photo stays in this browser: Woodimension doesn’t collect it. It’s checked here, in the browser, for
      inappropriate content. If you request this design, you send the photo to Woodimension yourself, and Woodimension
      checks it again before engraving and deletes it once your request ends. Family, friends, pets, places and landmarks
      are all welcome; nudity, violence and hate are not.
    </p>
  )
}

/**
 * Cropping a photo into its space on the piece ([aspect] = width / height): drag to move it, the slider (or the mouse
 * wheel) to zoom, from the whole photo with plain wood around it to a close-up. Like the app's PhotoCropDialog.
 */
function CropDialog({ id, aspect, initial, onDone, onCancel }: { id: string; aspect: number; initial: PhotoCrop; onDone: (c: PhotoCrop) => void; onCancel: () => void }) {
  const photo = usePhoto(id)
  const [crop, setCrop] = useState(initial)
  const drag = useRef<{ x: number; y: number } | null>(null)
  const titleId = useId()
  const width = Math.min(560, typeof window === 'undefined' ? 560 : window.innerWidth * 0.82, 340 * aspect)
  const height = width / aspect
  const box = { x: 0, y: 0, w: width, h: height }
  const fit = photo ? fitZoom(photo.w, photo.h, aspect) : 1
  const placed = photo ? placePhoto(crop, photo.w, photo.h, box) : null
  const zoomTo = (z: number) => setCrop((c) => ({ ...c, zoom: Math.min(MAX_ZOOM, Math.max(fit, z)) }))
  return (
    <div className="crop-backdrop" role="presentation" onClick={onCancel}>
      <div className="crop-dialog" role="dialog" aria-modal="true" aria-labelledby={titleId} onClick={(e) => e.stopPropagation()}>
        <h2 id={titleId}>Crop your photo</h2>
        <p className="muted-note">This is your photo’s space on the piece. Drag to move the photo; use the slider (or your mouse wheel) to zoom. Zoom right out to fit the whole photo, with plain wood around it.</p>
        <div className="crop-space" style={{ width, height }}
          onPointerDown={(e) => { drag.current = { x: e.clientX, y: e.clientY }; e.currentTarget.setPointerCapture(e.pointerId) }}
          onPointerMove={(e) => {
            if (!drag.current || !placed) return
            const dx = e.clientX - drag.current.x
            const dy = e.clientY - drag.current.y
            drag.current = { x: e.clientX, y: e.clientY }
            setCrop((c) => ({ ...c, x: Math.min(1, Math.max(0, c.x - dx / placed.w)), y: Math.min(1, Math.max(0, c.y - dy / placed.h)) }))
          }}
          onPointerUp={() => { drag.current = null }}
          onWheel={(e) => zoomTo(crop.zoom * (e.deltaY < 0 ? 1.1 : 1 / 1.1))}>
          {photo && placed && <img src={photo.url} alt="Your photo in its space on the piece" draggable={false}
            style={{ left: placed.x, top: placed.y, width: placed.w, height: placed.h }} />}
        </div>
        <label className="control">Zoom
          <input type="range" min={fit} max={MAX_ZOOM} step={0.01} value={Math.max(fit, crop.zoom)} onChange={(e) => zoomTo(Number(e.target.value))} />
        </label>
        <div className="hero-actions">
          <button className="button tonal" onClick={() => setCrop({ x: 0.5, y: 0.5, zoom: fit })}>Whole photo</button>
          <button className="button tonal" onClick={() => zoomTo(1)}>Fill the space</button>
        </div>
        <div className="hero-actions crop-actions">
          <button className="button ghost" onClick={onCancel}>Cancel</button>
          <button className="button primary" onClick={() => onDone(crop)} disabled={!photo}>Done</button>
        </div>
      </div>
    </div>
  )
}

function PhotoChosen({ id, onChange, onRemove, onCrop }: { id: string; onChange: () => void; onRemove: () => void; onCrop: () => void }) {
  const url = usePhotoUrl(id)
  return (
    <div className="photo-chosen">
      {url ? <><img src={url} alt="Your photo" /><button className="button tonal" onClick={onCrop}>Crop</button></> : <span className="problems">Photo missing in this browser: add it again.</span>}
      <button className="button tonal" onClick={onChange}>Change</button>
      <button className="button ghost" onClick={onRemove}>Remove</button>
    </div>
  )
}

function Status({ checking, problem }: { checking: boolean; problem: string }) {
  return (
    <div role="status" aria-live="polite">
      {checking && <p className="muted-note">Checking the photo in this browser…</p>}
      {problem && <p className="problems">{problem}</p>}
    </div>
  )
}

/** Creative Studio's "Your photo" section, for the front. */
export function PhotoControls({ design, update, change }: { design: Design; update: <K extends keyof Design>(key: K, value: Design[K]) => void; change: (patch: Partial<Design>) => void }) {
  const [cropping, setCropping] = useState(false)
  // A new photo goes straight to cropping, starting centred and filling its space.
  const picker = usePhotoPicker((id) => { change({ photo: id, photoCrop: CENTRED }); setCropping(true) })
  const headingId = useId()
  const data = useDesignData()
  const piece = data ? pieceFor(data, design.category, design.shape, design.pieceSize) : undefined
  const box = piece ? photoBox(piece, design.photoSize) : null
  return (
    <div className="photo-controls" role="group" aria-labelledby={headingId}>
      <h3 id={headingId}>Your photo (optional)</h3>
      {picker.field}
      {design.photo ? (
        <>
          <PhotoChosen id={design.photo} onChange={picker.pick} onRemove={() => update('photo', '')} onCrop={() => setCropping(true)} />
          {cropping && box && <CropDialog id={design.photo} aspect={box.w / box.h} initial={design.photoCrop}
            onDone={(c) => { update('photoCrop', c); setCropping(false) }} onCancel={() => setCropping(false)} />}
          <ChoiceGroup label="Photo size" value={design.photoSize} onChange={(v) => update('photoSize', v)} options={[...PHOTO_SIZES]} />
          <p className="muted-note">Engraved in shades of brown, like a sepia photo. The text can be left empty.</p>
        </>
      ) : (
        <button className="button tonal" onClick={picker.pick} disabled={picker.checking}>Add a photo</button>
      )}
      <Status checking={picker.checking} problem={picker.problem} />
      <PhotoPrivacyNote />
    </div>
  )
}

/** The back's photo (a keychain's personalised back, opposite the logo). */
export function BackPhotoControls({ design, update, change }: { design: Design; update: <K extends keyof Design>(key: K, value: Design[K]) => void; change: (patch: Partial<Design>) => void }) {
  const [cropping, setCropping] = useState(false)
  const picker = usePhotoPicker((id) => { change({ backPhoto: id, backPhotoCrop: CENTRED }); setCropping(true) })
  const data = useDesignData()
  const piece = data ? pieceFor(data, 'keychain', design.shape, design.pieceSize) : undefined
  const box = piece ? backPhotoBox(piece, design.backLogoSide) : null
  return (
    <div className="photo-controls">
      {picker.field}
      {design.backPhoto
        ? <>
          <PhotoChosen id={design.backPhoto} onChange={picker.pick} onRemove={() => update('backPhoto', '')} onCrop={() => setCropping(true)} />
          {cropping && box && <CropDialog id={design.backPhoto} aspect={box.w / box.h} initial={design.backPhotoCrop}
            onDone={(c) => { update('backPhotoCrop', c); setCropping(false) }} onCancel={() => setCropping(false)} />}
        </>
        : <button className="button tonal" onClick={picker.pick} disabled={picker.checking}>Add a photo for the back</button>}
      <Status checking={picker.checking} problem={picker.problem} />
      <PhotoPrivacyNote />
    </div>
  )
}
