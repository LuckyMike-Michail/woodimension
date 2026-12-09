import { useId, useRef, useState } from 'react'
import { PHOTO_SIZES, type Design } from '../data/design'
import { addPhoto, usePhotoUrl } from '../data/photos'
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

function PhotoChosen({ id, onChange, onRemove }: { id: string; onChange: () => void; onRemove: () => void }) {
  const url = usePhotoUrl(id)
  return (
    <div className="photo-chosen">
      {url ? <img src={url} alt="Your photo" /> : <span className="problems">Photo missing in this browser: add it again.</span>}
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
export function PhotoControls({ design, update }: { design: Design; update: <K extends keyof Design>(key: K, value: Design[K]) => void }) {
  const picker = usePhotoPicker((id) => update('photo', id))
  const headingId = useId()
  return (
    <div className="photo-controls" role="group" aria-labelledby={headingId}>
      <h3 id={headingId}>Your photo (optional)</h3>
      {picker.field}
      {design.photo ? (
        <>
          <PhotoChosen id={design.photo} onChange={picker.pick} onRemove={() => update('photo', '')} />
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
export function BackPhotoControls({ design, update }: { design: Design; update: <K extends keyof Design>(key: K, value: Design[K]) => void }) {
  const picker = usePhotoPicker((id) => update('backPhoto', id))
  return (
    <div className="photo-controls">
      {picker.field}
      {design.backPhoto
        ? <PhotoChosen id={design.backPhoto} onChange={picker.pick} onRemove={() => update('backPhoto', '')} />
        : <button className="button tonal" onClick={picker.pick} disabled={picker.checking}>Add a photo for the back</button>}
      <Status checking={picker.checking} problem={picker.problem} />
      <PhotoPrivacyNote />
    </div>
  )
}
