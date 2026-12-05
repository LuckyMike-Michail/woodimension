import { useState } from 'react'
import type { AppData, Navigate } from '../App'
import { Icon } from '../components/Icons'
import { ProductPreview } from '../components/ProductPreview'
import { GiveGift } from '../components/GiveGift'
import { Empty } from '../components/ui'
import { careFor, DIMENSIONS_LABEL } from '../data/catalogue'
import { editionFor } from '../data/collection'
import { formatUpdated } from '../data/design'
import { VERIFIED, type Passport } from '../data/passport'

/** A piece's Woodimension Passport (ProductPassport in the app). Everything shown can be shared except the registration code. */
function passportRows(p: Passport): [string, string][] {
  return [
    ['Passport ID', p.localId],
    ['Serial number', p.serial ?? (p.status === VERIFIED ? 'Not on record' : 'Not on record (unverified local entry)')],
    ['Product', p.product],
    ['Material', `${p.wood ? p.wood[0].toUpperCase() + p.wood.slice(1) : 'Birch'} wood, laser cut and engraved`],
    ['Finish', 'Natural, unvarnished surface'],
    ['Dimensions', DIMENSIONS_LABEL],
    ['Maker', 'Woodimension workshop'],
    ['Manufactured', p.madeOn ? new Date(`${p.madeOn}T12:00:00`).toLocaleDateString(undefined, { day: 'numeric', month: 'long', year: 'numeric' }) : 'Not recorded on certificate'],
    ['Edition', editionFor(p.categoryId)],
    ['Personalisation', 'Not recorded'],
    ['Verification', p.status === VERIFIED ? 'Verified by Woodimension' : 'Unverified local record (entered in this browser)'],
  ]
}

export function Piece({ id, data, navigate }: { id?: string; data: AppData; navigate: Navigate }) {
  const piece = data.passports.find((p) => p.localId === id)
  const [showCode, setShowCode] = useState(false)
  const [saved, setSaved] = useState('')
  const [given, setGiven] = useState('')
  if (given) {
    return (
      <div className="page">
        <Empty title="Given to its new owner" copy={`${given} is now in their collection, with its passport. It has left yours, and your old registration code no longer works.`}>
          <button className="button primary" onClick={() => navigate('collection/passports')}>Done</button>
        </Empty>
      </div>
    )
  }
  if (!piece) {
    return (
      <div className="page">
        <Empty title="Piece not found" copy="It may have been removed, or it was registered in a different browser.">
          <button className="button primary" onClick={() => navigate('collection/passports')}>Back to My pieces</button>
        </Empty>
      </div>
    )
  }
  const rows = passportRows(piece)
  const remove = () => { if (confirm(`Remove ${piece.product} from this browser? Its passport goes too.`)) { data.deletePassport(piece.code); navigate('collection/passports') } }
  const share = async () => {
    const blob = await passportImage(piece, rows)
    const file = new File([blob], `${piece.localId}.png`, { type: 'image/png' })
    const nav = navigator as Navigator & { canShare?: (d: { files: File[] }) => boolean }
    if (nav.canShare?.({ files: [file] })) {
      try { await navigator.share({ files: [file], title: `Woodimension Passport ${piece.localId}` }); return } catch { /* cancelled */ }
    }
    const url = URL.createObjectURL(blob)
    const a = Object.assign(document.createElement('a'), { href: url, download: file.name })
    document.body.appendChild(a); a.click(); a.remove()
    setTimeout(() => URL.revokeObjectURL(url), 30_000)
    setSaved('Passport image saved. It doesn’t include your registration code.')
  }
  return (
    <div className="page piece-page">
      <button className="back-link" onClick={() => navigate('collection/passports')}><span className="round-back" aria-hidden="true"><Icon name="back" /></span>My pieces</button>
      <div className="product-layout">
        <div className="product-hero"><ProductPreview category={piece.categoryId || 'keychain'} large /></div>
        <div className="product-info">
          <section className="passport-card" aria-labelledby="passport-title">
            <div className="passport-card-head"><span className="passport-seal" aria-hidden="true">W</span><div><span className="eyebrow">Woodimension Passport</span><h1 id="passport-title">{piece.product}</h1></div></div>
            <dl className="facts">{rows.map(([k, v]) => <div key={k}><dt>{k}</dt><dd>{v}</dd></div>)}</dl>
          </section>
          <div className="card code-card">
            <strong>Registration code</strong>
            <p>{showCode ? piece.code : '•••• •••• ••••'} <button className="text-link" onClick={() => setShowCode(!showCode)}>{showCode ? 'Hide' : 'Show'}</button></p>
            <small className="muted-note">Private: it proves the piece is yours. It’s never included when you share the passport.</small>
          </div>
          <div className="product-actions">
            <button className="button primary" onClick={share}>Share passport image</button>
            <button className="button tonal" onClick={() => data.toggleFavourite(piece.code)} aria-pressed={piece.favourite}>{piece.favourite ? '♥ Favourite' : '♡ Mark as favourite'}</button>
          </div>
          {saved && <div className="toast" role="status">✓ {saved}</div>}
          {piece.status === VERIFIED && <GiveGift piece={piece} onGiven={() => { setGiven(piece.product); data.deletePassport(piece.code) }} />}
          <details className="card care-card">
            <summary><h2>Care, repair and end of life</h2></summary>
            <ul>{careFor(piece.categoryId).map((c) => <li key={c}>{c}</li>)}</ul>
            <p><strong>Repair.</strong> Small marks can be eased with very fine sandpaper along the grain. Contact Woodimension for engraving repairs.</p>
            <p><strong>End of life.</strong> Untreated wood can go in garden or wood waste where your local council accepts it. Remove metal parts (key rings, hooks) first.</p>
          </details>
          <p className="muted-note">Added {formatUpdated(piece.addedAt)}. <button className="text-link danger" onClick={remove}>Remove from collection</button></p>
        </div>
      </div>
    </div>
  )
}

/** Draws the passport as a shareable PNG, on wood grain, without the registration code. */
async function passportImage(p: Passport, rows: [string, string][]): Promise<Blob> {
  const w = 1080, h = 1350
  const canvas = Object.assign(document.createElement('canvas'), { width: w, height: h })
  const c = canvas.getContext('2d')!
  const bg = c.createLinearGradient(0, 0, w, h)
  bg.addColorStop(0, '#e7c98f'); bg.addColorStop(1, '#c99a5f')
  c.fillStyle = bg; c.fillRect(0, 0, w, h)
  c.strokeStyle = 'rgba(120, 80, 40, .16)'; c.lineWidth = 3
  for (let y = 40; y < h; y += 46) { c.beginPath(); for (let x = 0; x <= w; x += 20) c.lineTo(x, y + Math.sin(x / 90 + y / 70) * 9); c.stroke() }
  c.fillStyle = 'rgba(255, 250, 241, .9)'; roundRect(c, 70, 70, w - 140, h - 140, 48); c.fill()
  c.fillStyle = '#355844'; c.beginPath(); c.arc(170, 190, 56, 0, Math.PI * 2); c.fill()
  c.fillStyle = '#f8f3e8'; c.font = '600 64px Georgia, serif'; c.textAlign = 'center'; c.fillText('W', 170, 212)
  c.textAlign = 'left'; c.fillStyle = '#6f6357'; c.font = '700 28px system-ui, sans-serif'; c.fillText('WOODIMENSION PASSPORT', 250, 170)
  c.fillStyle = '#30251e'; c.font = '600 54px Georgia, serif'; c.fillText(p.product, 250, 232)
  let y = 340
  for (const [k, v] of rows) {
    c.fillStyle = '#6f6357'; c.font = '700 26px system-ui, sans-serif'; c.fillText(k, 130, y)
    c.fillStyle = '#30251e'; c.font = '32px system-ui, sans-serif'; c.fillText(v.length > 44 ? v.slice(0, 43) + '…' : v, 130, y + 40)
    y += 86
  }
  c.fillStyle = '#6f6357'; c.font = '24px system-ui, sans-serif'; c.fillText('Shared from Woodimension Web. The private registration code is never included.', 130, h - 110)
  return new Promise((resolve) => canvas.toBlob((b) => resolve(b!), 'image/png'))
}

function roundRect(c: CanvasRenderingContext2D, x: number, y: number, w: number, h: number, r: number) {
  c.beginPath(); c.moveTo(x + r, y); c.arcTo(x + w, y, x + w, y + h, r); c.arcTo(x + w, y + h, x, y + h, r); c.arcTo(x, y + h, x, y, r); c.arcTo(x, y, x + w, y, r); c.closePath()
}
