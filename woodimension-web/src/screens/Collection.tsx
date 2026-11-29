import { useRef, useState, type ChangeEvent, type FormEvent } from 'react'
import type { AppData, Navigate } from '../App'
import { ProductPreview } from '../components/ProductPreview'
import { Empty, PageHeader } from '../components/ui'
import { categoryById } from '../data/catalogue'
import { formatUpdated, normalizeDesign, type Design } from '../data/design'
import { normalizePassport, parsePassportCode, type Passport } from '../data/passport'
import { downloadText } from '../storage'
import { APP_VERSION } from '../version'

type Tab = 'designs' | 'passports' | 'badges'
const TABS: [Tab, string][] = [['designs', 'Saved designs'], ['passports', 'Product passports'], ['badges', 'Achievements']]

export function Collection({ tab: initialTab, data, navigate }: { tab?: string; data: AppData; navigate: Navigate }) {
  const [tab, setTab] = useState<Tab>(TABS.some(([id]) => id === initialTab) ? (initialTab as Tab) : 'designs')
  return (
    <div className="page">
      <PageHeader kicker="Your collection" title="Keep the things you make" copy="Your designs and records stay in this browser. They aren’t synced across devices or verified by Woodimension, so back them up now and then." />
      <div className="tabs" role="tablist">
        {TABS.map(([id, label]) => <button role="tab" aria-selected={tab === id} className={tab === id ? 'active' : ''} key={id} onClick={() => setTab(id)}>{label}</button>)}
      </div>
      <div className="tab-panel" key={tab}>
        {tab === 'designs' && <Designs data={data} navigate={navigate} />}
        {tab === 'passports' && <Passports data={data} />}
        {tab === 'badges' && <Badges designs={data.designs} passports={data.passports} />}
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

function Passports({ data }: { data: AppData }) {
  const [code, setCode] = useState('')
  const [error, setError] = useState('')
  const register = (e: FormEvent) => {
    e.preventDefault()
    const parsed = parsePassportCode(code)
    if ('error' in parsed) { setError(parsed.error); return }
    if (data.passports.some((p) => p.code === parsed.code)) { setError(`${parsed.code} is already in your collection.`); return }
    data.addPassport({ ...parsed, addedAt: new Date().toISOString(), status: 'Unverified local record' })
    setCode('')
    setError('')
  }
  const remove = (p: Passport) => { if (confirm(`Remove ${p.code} from this browser?`)) data.deletePassport(p.code) }
  return (
    <div className="passport-layout">
      <form className="card form-card" onSubmit={register} noValidate>
        <span className="tag forest">Manual entry</span>
        <h2>Register a printed code</h2>
        <p>Only a secure Woodimension service can verify authenticity. This beta stores your entry in this browser as unverified.</p>
        <label className="sr-only" htmlFor="passport-code">Printed code</label>
        <input id="passport-code" value={code} placeholder="Example: WD-BK-7X92" autoCapitalize="characters" autoComplete="off" spellCheck={false}
          aria-invalid={!!error} aria-describedby={error ? 'passport-error' : undefined} onChange={(e) => { setCode(e.target.value); setError('') }} />
        {error && <small id="passport-error" className="field-error" role="alert">{error}</small>}
        <button className="button primary" type="submit">Save local record</button>
      </form>
      <div className="passport-list">
        {data.passports.length ? data.passports.map((p) => (
          <article className="card passport" key={p.code}>
            <span className="passport-seal" aria-hidden="true">W</span>
            <div>
              <span className="tag terracotta">{p.status}</span>
              <h3>{p.product}</h3>
              <p>Code: {p.code}<br />Added {formatUpdated(p.addedAt)}</p>
              <button className="text-link danger" onClick={() => remove(p)}>Remove</button>
            </div>
          </article>
        )) : <Empty title="No passports yet" copy="A passport appears here after you save the code printed on your piece." />}
      </div>
    </div>
  )
}

function Badges({ designs, passports }: { designs: Design[]; passports: Passport[] }) {
  const badges: [string, string, boolean | 'android'][] = [
    ['First Creation', 'Register your first product.', passports.length > 0],
    ['Creative Mind', 'Save your first design.', designs.length > 0],
    ['Designer', 'Save a design with your own engraving.', designs.some((d) => !!d.text.trim())],
    ['Wood Explorer', 'Read about three different woods.', 'android'],
    ['Curator', 'Organise your virtual collection.', 'android'],
    ['From Concept to Reality', 'Complete your first manufacturing order.', false],
  ]
  return (
    <div className="badge-grid">
      {badges.map(([title, copy, state]) => (
        <article className={`badge-card ${state === true ? 'unlocked' : ''}`} key={title}>
          <div className="badge-shape" aria-hidden="true">✦</div>
          <div><h3>{title}</h3><p>{copy}</p><span className="badge-status">{state === true ? 'Unlocked in this browser' : state === 'android' ? 'Available in the Android app' : 'Not unlocked yet'}</span></div>
        </article>
      ))}
    </div>
  )
}
