import { useRef, useState, type ChangeEvent, type FormEvent, type ReactElement } from 'react'
import { ShelfLamp } from '../components/ShelfLamp'
import type { AppData, Navigate } from '../App'
import { BadgeArt } from '../components/BadgeArt'
import { ProductPreview } from '../components/ProductPreview'
import { ChoiceGroup, Empty, PageHeader } from '../components/ui'
import { BADGES, badgeStatus, STATE_LABEL } from '../data/badges'
import { categoryById } from '../data/catalogue'
import { collectionProgress, SHELF_SPOTS, SHELF_WOODS, type ShelfWood } from '../data/collection'
import { formatUpdated, normalizeDesign, type Design } from '../data/design'
import { newPassportId, normalizePassport, parsePassportCode, VERIFIED, type Passport } from '../data/passport'
import { receiveGift, redeemCode } from '../cloud/client'
import { giftProblem, normaliseGiftCode, registrationProblem, type CertificateAnswer } from '../cloud/mapping'
import { readPref, writePref } from '../storage'
import { downloadText } from '../storage'
import { APP_VERSION } from '../version'

type Tab = 'designs' | 'passports' | 'badges'
const TABS: [Tab, string][] = [['designs', 'Saved designs'], ['passports', 'My pieces'], ['badges', 'Achievements']]

export function Collection({ tab: initialTab, data, navigate }: { tab?: string; data: AppData; navigate: Navigate }) {
  const [tab, setTab] = useState<Tab>(TABS.some(([id]) => id === initialTab) ? (initialTab as Tab) : 'designs')
  return (
    <div className="page">
      <PageHeader kicker="Your collection" title="Keep the things you make" copy="Your designs and pieces are kept in this browser, and aren’t synced across devices, so back them up now and then. Pieces you register are checked by Woodimension." />
      <div className="tabs" role="tablist">
        {TABS.map(([id, label]) => <button role="tab" aria-selected={tab === id} className={tab === id ? 'active' : ''} key={id} onClick={() => setTab(id)}>{label}</button>)}
      </div>
      <div className="tab-panel" key={tab}>
        {tab === 'designs' && <Designs data={data} navigate={navigate} />}
        {tab === 'passports' && <Pieces data={data} navigate={navigate} />}
        {tab === 'badges' && <Badges data={data} navigate={navigate} />}
      </div>
    </div>
  )
}

/** Reads an exported design, a full backup, a bare design or a list of designs. */
function parseImport(text: string): { designs: Design[]; passports: Passport[] } {
  const json: unknown = JSON.parse(text)
  const obj = (json && typeof json === 'object' ? json : {}) as Record<string, unknown>
  const rawDesigns = Array.isArray(json) ? json : Array.isArray(obj.designs) ? obj.designs : obj.design ? [obj.design] : [json]
  const rawPassports = Array.isArray(obj.passports) ? obj.passports : []
  return {
    designs: rawDesigns.map(normalizeDesign).filter((d): d is Design => !!d),
    passports: rawPassports.map(normalizePassport).filter((p): p is Passport => !!p),
  }
}

function Designs({ data, navigate }: { data: AppData; navigate: Navigate }) {
  const fileInput = useRef<HTMLInputElement>(null)
  const [message, setMessage] = useState('')

  const onFiles = async (e: ChangeEvent<HTMLInputElement>) => {
    const files = Array.from(e.target.files ?? [])
    e.target.value = ''
    let designs = 0, passports = 0, failed = 0
    for (const file of files) {
      try {
        const parsed = parseImport(await file.text())
        designs += data.importDesigns(parsed.designs)
        passports += data.importPassports(parsed.passports)
      } catch {
        failed++
      }
    }
    const parts = [`${designs} design${designs === 1 ? '' : 's'}`, passports ? `${passports} passport record${passports === 1 ? '' : 's'}` : '']
    setMessage(`Imported ${parts.filter(Boolean).join(' and ')}.${failed ? ` ${failed} file${failed === 1 ? ' was' : 's were'} not a Woodimension file.` : ''}${designs === 0 && !failed ? ' Anything already here was skipped.' : ''}`)
  }
  const backup = () => {
    const file = { format: 'woodimension-backup', version: 1, exportedBy: `Woodimension Web ${APP_VERSION}`, exportedAt: new Date().toISOString(), designs: data.designs, passports: data.passports }
    downloadText(`woodimension-backup-${new Date().toISOString().slice(0, 10)}.json`, JSON.stringify(file, null, 2))
  }
  const remove = (d: Design) => { if (confirm(`Delete “${d.name}”? This can’t be undone unless you have a backup.`)) data.deleteDesign(d.id) }

  return (
    <>
      <div className="toolbar">
        <button className="button tonal" onClick={() => fileInput.current?.click()}>Import a file</button>
        <button className="button tonal" onClick={backup} disabled={!data.designs.length && !data.passports.length}>Back up everything</button>
        <input ref={fileInput} type="file" accept=".json,application/json" multiple hidden onChange={onFiles} />
        <span className="toolbar-status" role="status">{message}</span>
      </div>
      <div className="saved-grid">
        {data.designs.length ? data.designs.map((d) => (
          <article className="saved-card" key={d.id}>
            <button className="saved-open" onClick={() => navigate(`studio/edit/${encodeURIComponent(d.id)}`)} aria-label={`Open ${d.name} in Creative Studio`}>
              <ProductPreview design={d} caption={false} />
            </button>
            <div className="saved-copy">
              <h3>{d.name}</h3>
              <p>{categoryById(d.category)?.shortName} · {d.reference}<br />{formatUpdated(d.updated)}</p>
              <div className="saved-actions">
                <button className="text-link" onClick={() => navigate(`studio/edit/${encodeURIComponent(d.id)}`)}>Edit →</button>
                <button className="text-link" onClick={() => navigate(`request/${encodeURIComponent(d.id)}`)}>Review & request →</button>
                <button className="text-link danger" onClick={() => remove(d)}>Delete</button>
              </div>
            </div>
          </article>
        )) : (
          <Empty title="Your shelf is waiting" copy="Save your first idea in Creative Studio and it will appear here. You can also import a design file or backup.">
            <button className="button primary" onClick={() => navigate('studio')}>Open Creative Studio</button>
          </Empty>
        )}
      </div>
    </>
  )
}

type View = 'grid' | 'list' | 'shelf'
const VIEWS: { id: View; label: string }[] = [{ id: 'grid', label: 'Grid' }, { id: 'list', label: 'List' }, { id: 'shelf', label: 'Shelf' }]
/** Small icons for the Grid / List / Shelf buttons. */
const VIEW_ICONS: Record<View, ReactElement> = {
  grid: <path d="M4 4h7v7H4zM13 4h7v7h-7zM4 13h7v7H4zM13 13h7v7h-7z" />,
  list: <path d="M4 5h3v3H4zM9 5.5h11v2H9zM4 10.5h3v3H4zM9 11h11v2H9zM4 16h3v3H4zM9 16.5h11v2H9z" />,
  shelf: <path d="M4 4h4v6H4zM10 6h4v4h-4zM16 5h4v5h-4zM3 11h18v2H3zM4 15h5v4H4zM11 15h4v4h-4zM3 20h18v1.5H3z" />,
}

/** My pieces, like the app's My collection: register a code, official collections, and the pieces as a grid, a list or a display shelf. */
function Pieces({ data, navigate }: { data: AppData; navigate: Navigate }) {
  const [code, setCode] = useState('')
  const [error, setError] = useState('')
  const [checking, setChecking] = useState(false)
  // Saving unverified is only offered when Woodimension couldn't be reached, never after it said no.
  const [unreachable, setUnreachable] = useState(false)
  const [note, setNote] = useState('')
  const [gift, setGift] = useState('')
  const [giftError, setGiftError] = useState('')
  const online = data.cloud.online
  const [view, setViewState] = useState<View>(() => readPref<View>('collectionView', 'grid'))
  const setView = (v: View) => { setViewState(v); writePref('collectionView', v) }
  /** A piece Woodimension confirmed, from a registered code or a received gift. */
  const verified = (privateCode: string, a: CertificateAnswer): Passport | null => {
    const parsed = parsePassportCode(privateCode)
    if ('error' in parsed) return null
    const category = a.categoryId ? categoryById(a.categoryId) : undefined
    return {
      ...parsed, categoryId: category?.id ?? parsed.categoryId, product: a.productName || category?.shortName || parsed.product,
      addedAt: new Date().toISOString(), status: VERIFIED, localId: newPassportId(), favourite: false,
      ...(a.serial ? { serial: a.serial } : {}), ...(a.woodId ? { wood: a.woodId } : {}), ...(a.madeOn ? { madeOn: a.madeOn } : {}),
    }
  }
  const saveLocally = (parsed: { code: string; categoryId: string; product: string }) => {
    data.addPassport({ ...parsed, addedAt: new Date().toISOString(), status: 'Unverified local record', localId: newPassportId(), favourite: false })
    setCode('')
    setError('')
    setNote('Saved in this browser only, unverified.')
  }
  const register = async (e: FormEvent) => {
    e.preventDefault()
    setNote('')
    const parsed = parsePassportCode(code)
    if ('error' in parsed) { setError(parsed.error); return }
    if (data.passports.some((p) => p.code === parsed.code)) { setError('That code is already in your collection.'); return }
    if (!online) { saveLocally(parsed); return }
    // Checked with Woodimension, as in the app: only the code is sent, with this browser's random guest identity.
    setChecking(true)
    setUnreachable(false)
    const result = await redeemCode(parsed.code)
    setChecking(false)
    if (!result.ok) { setError(result.message); setUnreachable(true); return }
    if (result.value.status !== 'valid') { setError(registrationProblem(result.value.status)); return }
    const piece = verified(parsed.code, result.value)
    if (!piece) { setError(registrationProblem('unknown')); return }
    data.addPassport(piece)
    setCode('')
    setError('')
    setNote(`Verified by Woodimension${piece.serial ? ` · serial ${piece.serial}` : ''}. It’s in your collection.`)
  }
  const receive = async (e: FormEvent) => {
    e.preventDefault()
    setNote('')
    const giftCode = normaliseGiftCode(gift)
    if (!giftCode) { setGiftError('Gift codes look like WDG-AB12-CD34.'); return }
    setChecking(true)
    const result = await receiveGift(giftCode)
    setChecking(false)
    if (!result.ok) { setGiftError(result.message); return }
    if (result.value.status !== 'valid' || !result.value.code) { setGiftError(giftProblem(result.value.status)); return }
    const piece = verified(result.value.code, result.value)
    if (!piece) { setGiftError(giftProblem('unknown')); return }
    data.addPassport(piece)
    setGift('')
    setGiftError('')
    setNote(`Gift received: ${piece.product} is yours now${piece.serial ? ` (serial ${piece.serial})` : ''}. Its new private code is on its passport.`)
  }
  const open = (p: Passport) => navigate(`piece/${p.localId}`)
  return (
    <div className="pieces">
      <div className="passport-layout">
        <div className="register-stack">
          <form className="card form-card" onSubmit={(e) => void register(e)} noValidate>
            <span className="tag forest">{online ? 'Checked by Woodimension' : 'Manual entry'}</span>
            <h2>Register a printed code</h2>
            <p>{online
              ? 'Type the private code from your piece’s certificate. Woodimension checks it and adds the piece, with its serial number. Only the code is sent, with this browser’s random guest identity.'
              : 'Woodimension’s online service isn’t available here, so your entry is kept in this browser as unverified.'}</p>
            <label className="sr-only" htmlFor="passport-code">Printed code</label>
            <input id="passport-code" value={code} placeholder="Example: WD-BK-7X92" autoCapitalize="characters" autoComplete="off" spellCheck={false}
              aria-invalid={!!error} aria-describedby={error ? 'passport-error' : undefined} onChange={(e) => { setCode(e.target.value); setError(''); setUnreachable(false) }} disabled={checking} />
            {error && <small id="passport-error" className="field-error" role="alert">{error}</small>}
            <button className="button primary" type="submit" disabled={checking}>{checking ? 'Checking…' : online ? 'Register' : 'Save local record'}</button>
            {online && error && unreachable && (() => { const p = parsePassportCode(code); return 'error' in p ? null : <button type="button" className="text-link" onClick={() => saveLocally(p)}>Save it in this browser only (unverified)</button> })()}
          </form>
          {online && (
            <form className="card form-card" onSubmit={(e) => void receive(e)} noValidate>
              <span className="tag terracotta">Gift</span>
              <h2>Received a gift?</h2>
              <p>Type the gift code someone gave you. The piece becomes yours, with a new private code; the giver’s old code stops working.</p>
              <label className="sr-only" htmlFor="gift-code">Gift code</label>
              <input id="gift-code" value={gift} placeholder="Example: WDG-AB12-CD34" autoCapitalize="characters" autoComplete="off" spellCheck={false}
                aria-invalid={!!giftError} aria-describedby={giftError ? 'gift-error' : undefined} onChange={(e) => { setGift(e.target.value); setGiftError('') }} disabled={checking} />
              {giftError && <small id="gift-error" className="field-error" role="alert">{giftError}</small>}
              <button className="button tonal" type="submit" disabled={checking}>{checking ? 'Checking…' : 'Receive the piece'}</button>
            </form>
          )}
          {note && <p className="toast" role="status">✓ {note}</p>}
        </div>
        <OfficialCollections passports={data.passports} />
      </div>
      <div className="pieces-head">
        <h2>Your pieces{data.passports.length ? ` (${data.passports.length})` : ''}</h2>
        <div className="view-picker">
          <span className="choice-label" id="show-as">Show as</span>
          <div className="connected-group" role="radiogroup" aria-labelledby="show-as">
            {VIEWS.map((v) => (
              <button key={v.id} role="radio" aria-checked={view === v.id} className={view === v.id ? 'selected' : ''} onClick={() => setView(v.id)}>
                <svg viewBox="0 0 24 24" width="18" height="18" aria-hidden="true" fill="currentColor">{VIEW_ICONS[v.id]}</svg>{v.label}
              </button>
            ))}
          </div>
        </div>
      </div>
      {!data.passports.length ? <Empty title="No pieces yet" copy="A piece appears here, with its Woodimension Passport, after you save the code printed on its certificate." />
        : view === 'shelf' ? <Shelf data={data} onOpen={open} />
        : (
          <div className={view === 'grid' ? 'piece-grid' : 'piece-list'}>
            {data.passports.map((p) => (
              <button className="card piece-card" key={p.code} onClick={() => open(p)} aria-label={`${p.product}, passport ${p.localId}. Open passport`}>
                <ProductPreview category={p.categoryId || 'keychain'} caption={false} />
                <span className="piece-copy">
                  <strong>{p.product}{p.favourite && <span className="fav" aria-label="Favourite"> ♥</span>}</strong>
                  <small>{p.localId} · {p.status}</small>
                  <small>Added {formatUpdated(p.addedAt)}</small>
                </span>
              </button>
            ))}
          </div>
        )}
    </div>
  )
}

function OfficialCollections({ passports }: { passports: Passport[] }) {
  return (
    <section className="official" aria-labelledby="official-collections">
      <h2 id="official-collections">Official collections</h2>
      {collectionProgress(passports).map((c) => (
        <article className={`card collection-card${c.complete ? ' complete' : ''}`} key={c.id}>
          <div className="collection-top"><strong>{c.name}</strong><span>{c.done} of {c.items.length}</span></div>
          <p>{c.description}</p>
          <div className="collection-bar" role="progressbar" aria-label={`${c.name}: ${c.done} of ${c.items.length}`} aria-valuemin={0} aria-valuemax={c.items.length} aria-valuenow={c.done}>
            <span style={{ width: `${(c.done / c.items.length) * 100}%` }} />
          </div>
          <ul>{c.items.map((i) => <li key={i.id} className={i.owned ? 'owned' : ''}>{i.owned ? '✓' : '○'} {i.name}</li>)}</ul>
        </article>
      ))}
    </section>
  )
}

/** The virtual display shelf: tap a piece, then a spot. Tap a placed piece to pick it up again. */
function Shelf({ data, onOpen }: { data: AppData; onOpen: (p: Passport) => void }) {
  const [picked, setPicked] = useState<string | null>(null)
  // Shelf lighting (Settings › Experimental): a lamp over the shelf.
  const lit = readPref('shelfLighting', false)
  const [wood, setWoodState] = useState<ShelfWood>(() => readPref<ShelfWood>('shelfWood', 'birch'))
  const setWood = (w: ShelfWood) => { setWoodState(w); writePref('shelfWood', w) }
  const slots = data.shelf
  const atSpot = (i: number) => data.passports.find((p) => slots[p.code] === i)
  const unplaced = data.passports.filter((p) => slots[p.code] === undefined)
  const pickedPiece = data.passports.find((p) => p.code === picked)
  const place = (spot: number) => {
    const occupant = atSpot(spot)
    if (picked) {
      const next = { ...slots }
      if (occupant && occupant.code !== picked) { if (slots[picked] !== undefined) next[occupant.code] = slots[picked]; else delete next[occupant.code] }
      next[picked] = spot
      data.setShelf(next)
      setPicked(null)
    } else if (occupant) setPicked(occupant.code)
  }
  const takeOff = () => { if (!picked) return; const next = { ...slots }; delete next[picked]; data.setShelf(next); setPicked(null) }
  return (
    <div className="shelf-wrap">
      <div className="shelf-tools">
        <ChoiceGroup label="Shelf wood" value={wood} onChange={setWood} options={SHELF_WOODS} />
        <p className="muted-note" role="status">{pickedPiece ? `Now tap a spot for ${pickedPiece.product}.` : 'Tap a piece, then a spot on the shelf. Your arrangement is kept in this browser.'}</p>
      </div>
      <div className={`shelf shelf-${wood}${lit ? ' lit' : ''}`}>
        {lit && <ShelfLamp />}
        {Array.from({ length: SHELF_SPOTS / 4 }, (_, row) => (
          <div className="shelf-row" key={row}>
            {Array.from({ length: 4 }, (_, col) => {
              const spot = row * 4 + col
              const piece = atSpot(spot)
              return (
                <button key={spot} className={`shelf-spot${piece ? ' filled' : ''}${piece && piece.code === picked ? ' picked' : ''}`} onClick={() => place(spot)}
                  aria-label={piece ? `${piece.product} on the shelf${piece.code === picked ? ', picked up' : ''}` : `Empty spot ${spot + 1}`}>
                  {piece && <ProductPreview category={piece.categoryId || 'keychain'} caption={false} />}
                </button>
              )
            })}
          </div>
        ))}
      </div>
      <div className="shelf-tray">
        {unplaced.map((p) => (
          <button key={p.code} className={`chip${picked === p.code ? ' selected' : ''}`} onClick={() => setPicked(picked === p.code ? null : p.code)} aria-pressed={picked === p.code}>{p.product}</button>
        ))}
        {pickedPiece && slots[pickedPiece.code] !== undefined && <button className="chip" onClick={takeOff}>Take off the shelf</button>}
        {pickedPiece && <button className="text-link" onClick={() => onOpen(pickedPiece)}>Open its passport →</button>}
        {!unplaced.length && !pickedPiece && <span className="muted-note">Every piece is on the shelf.</span>}
      </div>
    </div>
  )
}

function Badges({ data, navigate }: { data: AppData; navigate: Navigate }) {
  const ctx = { designs: data.designs, passports: data.passports, shelf: data.shelf }
  const unlocked = BADGES.filter((b) => badgeStatus(b, ctx).state === 'unlocked').length
  return (
    <>
      <p className="badge-summary">{unlocked} of {BADGES.length} badges unlocked in this browser.</p>
      <div className="badge-grid">
        {BADGES.map((b) => {
          const status = badgeStatus(b, ctx)
          return (
            <button className={`badge-card ${status.state === 'unlocked' ? 'unlocked' : ''}`} key={b.id} onClick={() => navigate(`badge/${b.id}`)} aria-label={`${b.title}: ${STATE_LABEL[status.state]}. Open badge`}>
              <BadgeArt shape={b.shape} tone={b.tone} unlocked={status.state === 'unlocked'} />
              <span><strong>{b.title}</strong><small>{b.description}</small><span className="badge-status">{status.state === 'locked' && b.target > 1 ? `${status.progress} of ${b.target} · ` : ''}{STATE_LABEL[status.state]}</span></span>
            </button>
          )
        })}
      </div>
    </>
  )
}
