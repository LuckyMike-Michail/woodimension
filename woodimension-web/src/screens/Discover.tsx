import { useState } from 'react'
import type { Navigate } from '../App'
import { careFor } from '../data/catalogue'
import { PageHeader } from '../components/ui'

/** The woods Woodimension works with (WoodLibrary in the app, for the ones offered). */
const WOODS = [
  {
    id: 'birch', name: 'Birch', status: 'Available',
    text: 'Pale, smooth and even, with a fine grain. Every piece is cut from 3 mm birch plywood: thin layers of birch glued together, so it stays flat and strong. The laser burns the design into its light face in a warm brown.',
  },
  {
    id: 'spruce', name: 'Spruce', status: 'Coming soon',
    text: 'Light and soft with a straighter, livelier grain. Woodimension is testing it in the workshop now; follow the trials in Woodimension Labs.',
  },
]

/** Woodimension's Birch Wood Care Guide (the app's Caring for birch). */
const BIRCH_CARE = {
  intro: 'Keep birch pieces dry, out of strong sun and away from heat, and wipe them with a dry or barely damp cloth. These few habits prevent almost all damage. The design is laser-engraved, burned into the wood, so it won’t peel or rub off like a print.',
  steps: [
    'Brush dust out of the engraving with a soft, dry brush, such as a clean toothbrush or make-up brush.',
    'Wipe the surface with a soft, dry cloth.',
    'For marks, use a cloth that is only slightly damp, with a drop of mild washing-up liquid if needed.',
    'Dry the piece straight away with a clean towel, and let it air-dry standing on its edge.',
    'Never soak a piece, put it in the dishwasher or run it under the tap.',
    'Keep it away from bleach, alcohol, sprays and harsh cleaners: they can stain the wood.',
  ],
}

const PRODUCT_CARE = [
  { id: 'keychain', label: 'Keychains' },
  { id: 'bookmark', label: 'Bookmarks' },
  { id: 'coaster', label: 'Coasters' },
]

/** Discover, like the app's: the woods, how to care for your pieces, and Woodimension Labs. */
export function Discover({ navigate }: { navigate: Navigate }) {
  const [product, setProduct] = useState('keychain')
  // The product's own points come after the shared quick care card (careFor's first five lines).
  const own = careFor(product).slice(5)
  return (
    <div className="page discover-page">
      <PageHeader kicker="Discover" title="Wood, care and what’s next" copy="Get to know the woods we use, keep your pieces looking good, and see what Woodimension is working on." />

      <section className="section">
        <h2 className="section-heading">Our woods</h2>
        <div className="wood-grid">
          {WOODS.map((w) => (
            <article key={w.id} className={`wood-card ${w.id}`}>
              <div className="wood-swatch" aria-hidden="true" />
              <div>
                <span className={w.status === 'Available' ? 'tag forest' : 'tag beige'}>{w.status}</span>
                <h3>{w.name}</h3>
                <p>{w.text}</p>
              </div>
            </article>
          ))}
        </div>
      </section>

      <section className="section">
        <h2 className="section-heading">Caring for birch</h2>
        <article className="card care-guide">
          <p>{BIRCH_CARE.intro}</p>
          <ol>{BIRCH_CARE.steps.map((s) => <li key={s}>{s}</li>)}</ol>
        </article>
        <div className="connected-group" role="radiogroup" aria-label="Care for">
          {PRODUCT_CARE.map((p) => (
            <button key={p.id} role="radio" aria-checked={product === p.id} className={product === p.id ? 'selected' : ''} onClick={() => setProduct(p.id)}>{p.label}</button>
          ))}
        </div>
        <article className="card care-guide">
          <ul>{own.map((s) => <li key={s}>{s}</li>)}</ul>
        </article>
      </section>

      <section className="section">
        <h2 className="section-heading">Woodimension Labs</h2>
        <button className="labs-link card" onClick={() => navigate('labs')}>
          <span className="tag forest">Labs</span>
          <strong>Where the next piece begins</strong>
          <span>Material experiments, prototypes, ideas and community polls.</span>
          <span className="text-link">Open Woodimension Labs →</span>
        </button>
      </section>
    </div>
  )
}
