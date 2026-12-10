import { useMemo, useState } from 'react'
import type { AppData, Navigate } from '../App'
import { ProductPreview } from '../components/ProductPreview'
import { PageHeader } from '../components/ui'
import { designFromWireRaw } from '../cloud/mapping'
import { categoryById } from '../data/catalogue'
import { MAX_TEXT, newId, newReference, normalizeDesign, type Design } from '../data/design'
import { useDesignData, type DesignData } from '../designkit/data'

type Idea = DesignData['ideas'][number]

/** An idea made for [name] (the app's DesignIdea.personalise): {name} and {year} filled in, named after the idea. */
function personalise(idea: Idea, name: string): Design | null {
  const d = normalizeDesign(designFromWireRaw(idea.design, ''))
  if (!d) return null
  const fill = (t: string) => t.replace('{name}', name.trim()).replace('{year}', String(new Date().getFullYear())).trim().slice(0, MAX_TEXT)
  return { ...d, id: '', reference: '', name: idea.title.slice(0, 40), text: fill(d.text), backText: fill(d.backText) }
}

/**
 * Ready-made designs to start from (like the app's Ideas): pick one, say who it's for, and it opens in Creative
 * Studio as a new design. [category] shows only that product's ideas.
 */
export function Ideas({ category, data, navigate }: { category?: string; data: AppData; navigate: Navigate }) {
  const designData = useDesignData()
  const [occasion, setOccasion] = useState<string | null>(null)
  const [picked, setPicked] = useState<Idea | null>(null)
  const [name, setName] = useState('')
  const month = new Date().getMonth() + 1
  const ideas = useMemo(() => {
    if (!designData) return []
    const seasonal = new Set(designData.occasions.filter((o) => o.months.includes(month)).map((o) => o.id))
    return designData.ideas
      .filter((i) => !category || (i.design as { product?: string }).product === category)
      .map((i, n) => ({ i, n, first: i.occasions.some((o) => seasonal.has(o)) ? 0 : 1 }))
      .sort((a, b) => a.first - b.first || a.n - b.n)
      .map((x) => x.i)
  }, [designData, category, month])
  const occasions = designData?.occasions.filter((o) => ideas.some((i) => i.occasions.includes(o.id))) ?? []
  const shown = ideas.filter((i) => !occasion || i.occasions.includes(occasion))

  const make = (idea: Idea, who: string) => {
    const design = personalise(idea, who || idea.sampleName)
    if (!design) return
    const saved: Design = { ...design, id: newId(), reference: newReference(), updated: new Date().toISOString() }
    data.saveDesign(saved)
    navigate(`studio/edit/${encodeURIComponent(saved.id)}`)
  }
  if (!designData) return <div className="page"><p role="status">Loading ideas…</p></div>
  return (
    <div className="page ideas-page">
      <PageHeader kicker="Ideas" title={category ? `Ideas: ${categoryById(category)?.shortName ?? category}` : 'Start from an idea'} copy="Pick a ready-made design, say who it’s for, and change anything you like in Creative Studio." />
      {occasions.length > 1 && (
        <div className="chip-row" role="group" aria-label="Occasion">
          <button className={occasion === null ? 'chip selected' : 'chip'} aria-pressed={occasion === null} onClick={() => setOccasion(null)}>All</button>
          {occasions.map((o) => <button key={o.id} className={occasion === o.id ? 'chip selected' : 'chip'} aria-pressed={occasion === o.id} onClick={() => setOccasion(occasion === o.id ? null : o.id)}>{o.label}</button>)}
        </div>
      )}
      <ul className="ideas-grid">
        {shown.map((idea) => {
          const sample = personalise(idea, idea.sampleName)
          return (
            <li key={idea.id}>
              <button className="card idea-card" onClick={() => { if (idea.nameLabel === null) make(idea, ''); else { setPicked(idea); setName('') } }}>
                {sample && <ProductPreview design={sample} caption={false} />}
                <strong>{idea.title}</strong>
                <small>{idea.summary}</small>
                <small className="idea-product">{categoryById(String((idea.design as { product?: string }).product))?.shortName}{idea.photoHint ? ' · add your photo' : ''}</small>
              </button>
            </li>
          )
        })}
      </ul>
      {picked && (
        <div className="crop-backdrop" role="presentation" onClick={() => setPicked(null)}>
          <div className="crop-dialog" role="dialog" aria-modal="true" aria-label={picked.title} onClick={(e) => e.stopPropagation()}>
            <h2>{picked.title}</h2>
            {(() => { const d = personalise(picked, name || picked.sampleName); return d && <ProductPreview design={d} caption={false} /> })()}
            <label className="control">{picked.nameLabel ?? 'Name'}
              <input type="text" value={name} maxLength={MAX_TEXT} placeholder={picked.sampleName} autoFocus onChange={(e) => setName(e.target.value)} />
            </label>
            <p className="muted-note">It opens in Creative Studio as a new design. Change anything you like.</p>
            <div className="hero-actions crop-actions">
              <button className="button ghost" onClick={() => setPicked(null)}>Cancel</button>
              <button className="button primary" disabled={!name.trim()} onClick={() => make(picked, name)}>Make it</button>
            </div>
          </div>
        </div>
      )}
    </div>
  )
}
