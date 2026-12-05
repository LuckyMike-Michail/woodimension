import { useState } from 'react'
import { cancelGift, giftStatus, offerGift, ONLINE } from '../cloud/client'
import type { Passport } from '../data/passport'
import { readPref, writePref } from '../storage'

type Offer = { giftCode: string; expiresAt: string }
const KEY = 'giftOffers'
const offers = () => readPref<Record<string, Offer>>(KEY, {})
function remember(localId: string, offer: Offer | null) {
  const all = offers()
  if (offer) all[localId] = offer; else delete all[localId]
  writePref(KEY, all)
}

/**
 * Give this piece to someone (like the app's Give this piece screen): a one-time gift code, which moves the piece and
 * its passport to whoever enters it. Only for pieces Woodimension verified in this browser.
 */
export function GiveGift({ piece, onGiven }: { piece: Passport; onGiven: () => void }) {
  const [offer, setOffer] = useState<Offer | null>(() => offers()[piece.localId] ?? null)
  const [busy, setBusy] = useState(false)
  const [message, setMessage] = useState('')
  const [open, setOpen] = useState(offer !== null)
  if (!ONLINE) return null

  const run = async (work: () => Promise<string | void>) => {
    if (busy) return
    setBusy(true); setMessage('')
    try { const m = await work(); if (m) setMessage(m) } finally { setBusy(false) }
  }
  const make = () => run(async () => {
    const r = await offerGift(piece.code)
    if (!r.ok) return r.message
    setOffer(r.value); remember(piece.localId, r.value)
  })
  const check = () => run(async () => {
    if (!offer) return
    const r = await giftStatus(offer.giftCode)
    if (!r.ok) return r.message
    switch (r.value.status) {
      case 'accepted': remember(piece.localId, null); onGiven(); return
      case 'waiting': return 'Not received yet. Check again later.'
      case 'cancelled': setOffer(null); remember(piece.localId, null); return 'That gift code was cancelled.'
      case 'expired': setOffer(null); remember(piece.localId, null); return 'That gift code expired. You can make a new one.'
    }
  })
  const cancel = () => {
    if (!offer || !confirm('Cancel the gift? The gift code stops working and the piece stays in your collection.')) return
    run(async () => {
      const r = await cancelGift(offer.giftCode)
      if (!r.ok) return r.message
      if (r.value.status === 'accepted') { remember(piece.localId, null); onGiven(); return }
      setOffer(null); remember(piece.localId, null)
      return 'Gift code cancelled. The piece stays yours.'
    })
  }
  const shareText = offer ? `I'm giving you my Woodimension piece: ${piece.product}.\n\nTo add it to your collection, open Woodimension (the app or the website), go to My collection › Received a gift, and enter this gift code:\n\n${offer.giftCode}` : ''
  const send = async () => {
    if (navigator.share) { try { await navigator.share({ text: shareText }); return } catch { /* cancelled */ } }
    try { await navigator.clipboard.writeText(shareText); setMessage('Copied. Paste it into a message to the person you’re giving it to.') } catch { setMessage(`Gift code: ${offer?.giftCode}`) }
  }

  if (!open) return <button className="button tonal" onClick={() => setOpen(true)}>Give this piece to someone</button>
  return (
    <section className="card gift-card" aria-labelledby="gift-title">
      <h2 id="gift-title">Give this piece</h2>
      <p>Give it to someone and it moves to their collection, passport and all. You get a gift code to pass on; when they enter it in Woodimension, they become the owner.</p>
      {!offer ? (
        <>
          <button className="button primary" onClick={make} disabled={busy}>{busy ? 'Making a gift code… this can take a moment' : 'Make a gift code'}</button>
          <small className="muted-note">To check the piece is yours, its private code is sent once to Woodimension’s service, as when you registered it. It isn’t stored or shown to anyone, and the person you give it to gets their own new code.</small>
        </>
      ) : (
        <>
          <div className="gift-code"><span>Gift code</span><strong>{offer.giftCode}</strong>
            <small>Works once, until {new Date(offer.expiresAt).toLocaleDateString(undefined, { day: 'numeric', month: 'long', year: 'numeric' })}.</small></div>
          <div className="product-actions">
            <button className="button primary" onClick={send}>Send the code</button>
            <button className="button tonal" onClick={check} disabled={busy}>Check if it’s been received</button>
            <button className="text-link" onClick={cancel} disabled={busy}>Cancel the gift</button>
          </div>
          <small className="muted-note">The piece stays yours until they’ve entered the code. Until then you can cancel it.</small>
        </>
      )}
      {message && <p className="gift-message" role="status">{message}</p>}
    </section>
  )
}
