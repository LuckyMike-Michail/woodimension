import { useEffect, useId, useState } from 'react'
import type { AppData, Navigate } from '../App'
import { Icon } from '../components/Icons'
import { ProductPreview } from '../components/ProductPreview'
import { PIECE_SIZES, designPrice, euros, keychainPrice, nextStep, readyLabel } from '../data/pricing'
import { Empty } from '../components/ui'
import { categoryById, DIMENSIONS_LABEL, productPriceLabel } from '../data/catalogue'
import { hasBackPhoto, hasPhoto, newId, newOrderReference } from '../data/design'
import { keepForOrder, photoExists, type OrderPhoto } from '../data/photos'
import { addToBasket } from '../data/basket'
import { pieceFor, useDesignData } from '../designkit/data'
import { backPhotoBox, photoBox } from '../designkit/photoBox'
import { customisationRows, MAX_INSTRUCTIONS, productFor, requestProblems } from '../data/request'

/**
 * Review & request, like the Android app's DesignReviewScreen: check a saved design, add
 * instructions, confirm it's a request and not an order, and request manufacturing. It is sent to Woodimension's
 * online service, and shown as sent only once the service has confirmed it (offline, nothing is sent and the
 * person is told). A build without the online service keeps the request in this browser as a sample.
 */
export function Request({ designId, data, navigate }: { designId?: string; data: AppData; navigate: Navigate }) {
  const design = data.designs.find((d) => d.id === designId)
  const [instructions, setInstructions] = useState('')
  const [understood, setUnderstood] = useState(false)
  const [sending, setSending] = useState(false)
  const [problem, setProblem] = useState<string>()
  const online = data.cloud.online
  const fieldId = useId()
  const designData = useDesignData()
  // A design's photo lives only in this browser: check it's still here before it can be requested.
  const [photosMissing, setPhotosMissing] = useState(false)
  useEffect(() => {
    if (!design) return
    let live = true
    void Promise.all([
      hasPhoto(design) ? photoExists(design.photo) : true,
      hasBackPhoto(design) ? photoExists(design.backPhoto) : true,
    ]).then(([front, back]) => { if (live) setPhotosMissing(!front || !back) })
    return () => { live = false }
  }, [design])
  if (!design) {
    return (
      <div className="page">
        <Empty title="That design isn’t here" copy="Only saved designs can be requested, and designs are kept in the browser that made them.">
          <button className="button primary" onClick={() => navigate('collection')}>Open your collection</button>
        </Empty>
      </div>
    )
  }
  const product = productFor(design)
  const category = categoryById(design.category)
  const problems = [...requestProblems(design), ...(photosMissing ? ['Your photo isn’t in this browser any more. Add it again in Creative Studio.'] : [])]
  const withPhoto = hasPhoto(design) || hasBackPhoto(design)
  // The photos to keep with the request, each with the shape of its space so it's kept as cropped.
  const piece = designData ? pieceFor(designData, design.category, design.shape, design.pieceSize) : undefined
  const keptPhotos = (): OrderPhoto[] => {
    if (!piece) return []
    const out: OrderPhoto[] = []
    const front = photoBox(piece, design.photoSize)
    if (hasPhoto(design)) out.push({ side: 'front', id: design.photo, crop: design.photoCrop, aspect: front.w / front.h })
    const back = backPhotoBox(piece, design.backLogoSide)
    if (hasBackPhoto(design) && back) out.push({ side: 'back', id: design.backPhoto, crop: design.backPhotoCrop, aspect: back.w / back.h })
    return out
  }
  const canSend = problems.length === 0 && understood && !sending
  const facts: [string, string][] = [
    ['Design reference', design.reference],
    ['Material', 'Birch wood'],
    ['Dimensions', product?.dimensions ?? DIMENSIONS_LABEL],
    design.category === 'keychain'
      ? ['Price', `${euros(keychainPrice(design.pieceSize, design.shape, design.backCustom))} (${PIECE_SIZES.find((s) => s.id === design.pieceSize)?.label ?? ''} ${design.shape === 'tag' ? 'tag' : 'keychain'}${design.backCustom ? ', personalised back' : ''}, paid when you collect)`]
      : designPrice(design) !== undefined
      ? ['Price', `${euros(designPrice(design)!)}${hasPhoto(design) ? ' (includes your photo)' : ''}, paid when you collect`]
      : ['Estimated price', (product ? productPriceLabel(product, category) : undefined) ? `${productPriceLabel(product!, category)} (catalogue range; Woodimension confirms the final price)` : 'Confirmed by Woodimension'],
    ...customisationRows(design),
  ]
  const send = async () => {
    if (!canSend) return
    if (online) {
      setSending(true)
      setProblem(undefined)
      const result = await data.cloud.send(design, instructions.trim())
      setSending(false)
      if (result.ok) {
        // A copy of the photo stays with the request, in this browser, for the customer to send.
        if (withPhoto) await keepForOrder(result.value, keptPhotos())
        navigate(`orders/sent/${result.value}`)
      } else setProblem(result.message)
      return
    }
    const reference = newOrderReference()
    if (withPhoto) await keepForOrder(reference, keptPhotos())
    data.addRequest({ id: newId(), reference, design, instructions: instructions.trim(), sentAt: new Date().toISOString() })
    navigate(`orders/sent/${reference}`)
  }
  return (
    <div className="page request-page">
      <button className="back-link" onClick={() => history.back()}><span className="round-back" aria-hidden="true"><Icon name="back" /></span>Back</button>
      <div className="product-layout">
        <div className="product-hero"><ProductPreview design={design} large /></div>
        <div className="product-info">
          <h1>{product?.name ?? category?.shortName ?? 'Your design'}</h1>
          <p className="product-tagline">{design.name}</p>
          <section className="card fact-card" aria-label="Design details">
            <dl className="facts">{facts.map(([k, v]) => <div key={k}><dt>{k}</dt><dd>{v}</dd></div>)}</dl>
          </section>
          <button className="text-link edit-link" onClick={() => navigate(`studio/edit/${encodeURIComponent(design.id)}`)}><Icon name="brush" />Edit the design</button>
          <p className="muted-note">{[readyLabel(1, [design.category]) && `${readyLabel(1, [design.category])} (Woodimension confirms the date).`, nextStep(1) && online && `Ordering more? Put ${nextStep(1)!.fromPieces} or more pieces in a basket for ${nextStep(1)!.percentOff}% off.`].filter(Boolean).join(' ')}</p>
          <div className="control">
            <label htmlFor={fieldId}>Instructions for Woodimension (optional)</label>
            <textarea id={fieldId} rows={4} maxLength={MAX_INSTRUCTIONS} value={instructions} placeholder="For example: centre the text a little lower"
              onChange={(e) => setInstructions(e.target.value.slice(0, MAX_INSTRUCTIONS))} />
            <small>{instructions.length}/{MAX_INSTRUCTIONS}. Please don’t include addresses or other personal details.</small>
          </div>
          <label className="check-row">
            <input type="checkbox" checked={understood} onChange={(e) => setUnderstood(e.target.checked)} />
            <span>I understand this is a request, not an order. Woodimension checks the design and how it can be made, and confirms the final price before anything is made. No payment is taken.</span>
          </label>
          {online
            ? <p className="muted-note">Pressing Send sends this design and your note to Woodimension’s online service, with a random guest identity (no name, email or phone number). Please don’t put personal details in the note.</p>
            : <p className="demo-note">Web preview: the request is kept in this browser as a sample. It isn’t sent to Woodimension and won’t move on by itself.</p>}
          {withPhoto && <p className="muted-note">Your photo isn’t sent with the request: Woodimension doesn’t collect photos. After sending, send it to Woodimension yourself from the request’s page in My orders. Woodimension checks every photo before engraving and deletes it once your request ends.</p>}
          {problems.length > 0 && <ul className="problems" role="alert">{problems.map((p) => <li key={p}>{p}</li>)}</ul>}
          {problem && <p className="problems" role="alert">{problem}</p>}
          {online && <button className="button tonal" onClick={() => { if (addToBasket(design.id)) navigate('basket'); else setProblem('The basket holds up to 10 different designs. Send it first, then start another.') }} disabled={problems.length > 0 || sending}>Add to basket</button>}
          <button className="button primary request-send" onClick={send} disabled={!canSend}><Icon name="forward" />{sending ? 'Sending request…' : 'Request manufacturing'}</button>
        </div>
      </div>
    </div>
  )
}
