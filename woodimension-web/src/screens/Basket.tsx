import { useEffect, useId, useState } from 'react'
import type { AppData, Navigate } from '../App'
import { Icon } from '../components/Icons'
import { ProductPreview } from '../components/ProductPreview'
import { Empty } from '../components/ui'
import { categoryById } from '../data/catalogue'
import { clearBasket, MAX_QUANTITY, removeFromBasket, setBasketQuantity, useBasket } from '../data/basket'
import { hasBackPhoto, hasPhoto } from '../data/design'
import { keepForOrder, photoExists, type OrderPhoto } from '../data/photos'
import { MAX_INSTRUCTIONS, requestProblems } from '../data/request'
import { designPrice, discounted, euros, nextStep, percentOff, readyLabel, separateNote } from '../data/pricing'
import { pieceFor, useDesignData } from '../designkit/data'
import { backPhotoBox, photoBox } from '../designkit/photoBox'

/**
 * The basket (like the app's BasketScreen): several saved designs sent as one request, with one price and one
 * collection. Needs Woodimension's online service.
 */
export function Basket({ data, navigate }: { data: AppData; navigate: Navigate }) {
  const lines = useBasket()
  const items = lines.flatMap((l) => {
    const design = data.designs.find((d) => d.id === l.id)
    return design ? [{ design, quantity: l.quantity }] : []
  })
  const [instructions, setInstructions] = useState('')
  const [understood, setUnderstood] = useState(false)
  const [sending, setSending] = useState(false)
  const [problem, setProblem] = useState<string>()
  const [photosMissing, setPhotosMissing] = useState(false)
  const designData = useDesignData()
  const fieldId = useId()
  useEffect(() => {
    let live = true
    void Promise.all(items.flatMap(({ design: d }) => [hasPhoto(d) ? photoExists(d.photo) : true, hasBackPhoto(d) ? photoExists(d.backPhoto) : true]))
      .then((ok) => { if (live) setPhotosMissing(ok.some((x) => !x)) })
    return () => { live = false }
  // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [lines.map((l) => l.id).join(), data.designs])

  if (!items.length) {
    return (
      <div className="page">
        <Empty title="Your basket is empty" copy="On a design’s Review & request page, choose Add to basket to send several designs together: one request, one price, one collection.">
          <button className="button primary" onClick={() => navigate('studio')}>Open Creative Studio</button>
        </Empty>
      </div>
    )
  }
  const count = items.reduce((n, i) => n + i.quantity, 0)
  // The total, if every piece has a price (coasters and bookmarks don't yet: Woodimension prices those).
  const prices = items.map(({ design, quantity }) => { const p = designPrice(design); return p === undefined ? undefined : p * quantity })
  const total = prices.every((p) => p !== undefined) ? (prices as number[]).reduce((a, b) => a + b, 0) : undefined
  const problems = [
    ...items.flatMap(({ design }) => requestProblems(design).map((p) => `${design.name}: ${p}`)),
    ...(photosMissing ? ['A photo isn’t in this browser any more. Add it again in Creative Studio.'] : []),
  ]
  const online = data.cloud.online
  const canSend = online && understood && !sending && problems.length === 0
  const send = async () => {
    if (!canSend) return
    setSending(true)
    setProblem(undefined)
    const result = await data.cloud.sendBasket(items, instructions.trim())
    setSending(false)
    if (!result.ok) { setProblem(result.message); return }
    // Each piece's photos, cropped, kept with the request in this browser for the customer to send.
    if (designData) {
      const photos: OrderPhoto[] = items.flatMap(({ design: d }, piece) => {
        const p = pieceFor(designData, d.category, d.shape, d.pieceSize)
        if (!p) return []
        const out: OrderPhoto[] = []
        const front = photoBox(p, d.photoSize)
        if (hasPhoto(d)) out.push({ side: 'front', id: d.photo, crop: d.photoCrop, aspect: front.w / front.h, piece })
        const back = backPhotoBox(p, d.backLogoSide)
        if (hasBackPhoto(d) && back) out.push({ side: 'back', id: d.backPhoto, crop: d.backPhotoCrop, aspect: back.w / back.h, piece })
        return out
      })
      if (photos.length) await keepForOrder(result.value, photos)
    }
    clearBasket()
    navigate(`orders/sent/${result.value}`)
  }
  return (
    <div className="page request-page">
      <h1>Basket</h1>
      <p className="muted-note">Sent together as one request: one price and one collection. Woodimension confirms the price before anything is made.</p>
      <ul className="basket-list">
        {items.map(({ design, quantity }) => (
          <li key={design.id} className="card basket-row">
            <div className="basket-preview"><ProductPreview design={design} caption={false} /></div>
            <div className="basket-info">
              <strong>{design.name}</strong>
              <small>{categoryById(design.category)?.shortName ?? design.category}{designPrice(design) !== undefined && <> · {euros(designPrice(design)!)} each</>}</small>
              <div className="basket-qty" role="group" aria-label={`How many of ${design.name}`}>
                <button className="button ghost" onClick={() => setBasketQuantity(design.id, quantity - 1)} disabled={quantity <= 1} aria-label="One fewer">−</button>
                <span aria-live="polite">{quantity}</span>
                <button className="button ghost" onClick={() => setBasketQuantity(design.id, quantity + 1)} disabled={quantity >= MAX_QUANTITY} aria-label="One more">+</button>
              </div>
            </div>
            <button className="text-link danger" onClick={() => removeFromBasket(design.id)}>Remove</button>
          </li>
        ))}
      </ul>
      <section className="card fact-card" aria-label="Discount and ready time">
        <p><strong>{count} {count === 1 ? 'piece' : 'pieces'}</strong>{percentOff(count) > 0 && <> · <strong className="discount">{percentOff(count)}% off the whole request</strong></>}</p>
        {total !== undefined && (percentOff(count) > 0
          ? <p>{euros(total)} before the discount · <strong className="discount">{euros(discounted(total, count))} in all</strong>, paid when you collect</p>
          : <p><strong>{euros(total)} in all</strong>, paid when you collect</p>)}
        {nextStep(count) && <small>Add {nextStep(count)!.fromPieces - count} more {nextStep(count)!.fromPieces - count === 1 ? 'piece' : 'pieces'} for {nextStep(count)!.percentOff}% off the whole request.</small>}
        {separateNote(items.map(({ design, quantity }) => ({ category: design.category, quantity }))) && <small>{separateNote(items.map(({ design, quantity }) => ({ category: design.category, quantity })))}</small>}
        {readyLabel(count, items.map(({ design }) => design.category)) && <small>{readyLabel(count, items.map(({ design }) => design.category))}. Woodimension confirms the price and the date.</small>}
      </section>
      <div className="control">
        <label htmlFor={fieldId}>Instructions for Woodimension (optional)</label>
        <textarea id={fieldId} rows={3} maxLength={MAX_INSTRUCTIONS} value={instructions} onChange={(e) => setInstructions(e.target.value.slice(0, MAX_INSTRUCTIONS))} />
        <small>{instructions.length}/{MAX_INSTRUCTIONS}. Please don’t include addresses or other personal details.</small>
      </div>
      <label className="check-row">
        <input type="checkbox" checked={understood} onChange={(e) => setUnderstood(e.target.checked)} />
        <span>I understand this is a request, not an order. Woodimension checks each design and confirms the final price before anything is made. No payment is taken.</span>
      </label>
      {items.some(({ design }) => hasPhoto(design) || hasBackPhoto(design)) && <p className="muted-note">Photos aren’t sent with the request: Woodimension doesn’t collect photos. After sending, send them yourself from the request’s page in My orders.</p>}
      {!online && <p className="demo-note">Sending a basket needs Woodimension’s online service, which isn’t available here. Send each design from its own Review & request page.</p>}
      {problems.length > 0 && <ul className="problems" role="alert">{problems.map((p) => <li key={p}>{p}</li>)}</ul>}
      {problem && <p className="problems" role="alert">{problem}</p>}
      <button className="button primary request-send" onClick={send} disabled={!canSend}><Icon name="forward" />{sending ? 'Sending request…' : `Request ${count} ${count === 1 ? 'piece' : 'pieces'}`}</button>
    </div>
  )
}
