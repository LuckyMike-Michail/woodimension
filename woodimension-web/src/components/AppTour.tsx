import { useEffect, useState } from 'react'
import { createPortal } from 'react-dom'

/** Ask for the offer ("Want a quick look around?") or start the tour straight away (from Settings). */
export const OFFER_TOUR_EVENT = 'woodimension:offer-tour'
export const START_TOUR_EVENT = 'woodimension:start-tour'

/**
 * The guided tour of Home (AppTour.kt in the app): parts of the page are marked with data-tour="…", and the tour
 * moves a spotlight over them one at a time, each with a short explanation. On phones it points at the header and the
 * pill; on wide screens at the side menu and Home's buttons (whichever copy is visible). Parts that aren't on the page
 * (a widget removed from Home) are skipped.
 */
const STEPS = [
  { target: 'banner', title: 'Seasonal ideas', text: 'This banner changes with the seasons and the time of day. Its button takes you to gift ideas for the time of year.' },
  { target: 'designs', title: 'Your designs', text: 'Everything you design in Creative Studio shows up here. Tap + to start a keychain, bookmark or coaster.' },
  { target: 'orders', title: 'My orders', text: 'Follow your orders here, from your request to ready to collect.' },
  { target: 'customise', title: 'Make Home yours', text: 'Use the pen to move, remove or add the parts of Home.' },
  { target: 'settings', title: 'Settings', text: 'Appearance, animations, your saved data, help and what’s new.' },
  { target: 'tab-collection', title: 'Collection', text: 'Register the pieces you own with the code on their certificate, then see them in a grid, a list or on your shelf.' },
  { target: 'tab-studio', title: 'Creative Studio', text: 'Design your piece, see it engraved live, then send it to Woodimension to be made.' },
  { target: 'tab-discover', title: 'Discover', text: 'The woods we use, how to care for your pieces, and what’s coming next in Woodimension Labs.' },
  { target: 'tab-catalogue', title: 'Shop', text: 'Every product, including the ones on their way, with a filter for price, wood and type.' },
]

/** The visible element for a step (several copies exist: header and side menu, phone and desktop). */
function find(target: string): HTMLElement | null {
  for (const el of document.querySelectorAll<HTMLElement>(`[data-tour="${target}"]`)) {
    const r = el.getBoundingClientRect()
    if (r.width > 0 && r.height > 0 && getComputedStyle(el).visibility !== 'hidden') return el
  }
  return null
}

const nextShown = (from: number, dir: 1 | -1) => {
  for (let i = from + dir; i >= 0 && i < STEPS.length; i += dir) if (find(STEPS[i].target)) return i
  return null
}

type Phase = { kind: 'hidden' } | { kind: 'offer' } | { kind: 'step'; index: number }

export function AppTour() {
  const [phase, setPhase] = useState<Phase>({ kind: 'hidden' })
  const [rect, setRect] = useState<DOMRect | null>(null)
  const close = () => { setPhase({ kind: 'hidden' }); setRect(null) }
  const start = () => { const first = nextShown(-1, 1); if (first === null) close(); else setPhase({ kind: 'step', index: first }) }

  useEffect(() => {
    const offer = () => setPhase((p) => (p.kind === 'hidden' ? { kind: 'offer' } : p))
    addEventListener(OFFER_TOUR_EVENT, offer)
    addEventListener(START_TOUR_EVENT, start)
    return () => { removeEventListener(OFFER_TOUR_EVENT, offer); removeEventListener(START_TOUR_EVENT, start) }
  }, [])

  // Follows the part being shown (it may move as the page scrolls or resizes), bringing it into view first.
  useEffect(() => {
    if (phase.kind !== 'step') return
    const el = find(STEPS[phase.index].target)
    if (!el) return
    const r0 = el.getBoundingClientRect()
    if (r0.top < 60 || r0.bottom > innerHeight - 120) el.scrollIntoView({ block: 'center', behavior: matchMedia('(prefers-reduced-motion: reduce)').matches ? 'auto' : 'smooth' })
    let frame = 0
    const follow = () => { setRect(el.getBoundingClientRect()); frame = requestAnimationFrame(follow) }
    frame = requestAnimationFrame(follow)
    return () => cancelAnimationFrame(frame)
  }, [phase])

  useEffect(() => {
    if (phase.kind === 'hidden') return
    const key = (e: KeyboardEvent) => {
      if (e.key === 'Escape') close()
      if (phase.kind === 'step' && e.key === 'ArrowRight') { const n = nextShown(phase.index, 1); if (n === null) close(); else setPhase({ kind: 'step', index: n }) }
      if (phase.kind === 'step' && e.key === 'ArrowLeft') { const n = nextShown(phase.index, -1); if (n !== null) setPhase({ kind: 'step', index: n }) }
    }
    addEventListener('keydown', key)
    return () => removeEventListener('keydown', key)
  }, [phase])

  if (phase.kind === 'hidden') return null

  if (phase.kind === 'offer') {
    return createPortal(
      <div className="tour-scrim">
        <div className="tour-offer" role="dialog" aria-modal="true" aria-labelledby="tour-offer-title">
          <span className="tour-offer-icon" aria-hidden="true">🧭</span>
          <h2 id="tour-offer-title">Want a quick look around?</h2>
          <p>We’ll show you the parts of Woodimension that matter most. It takes under a minute.</p>
          <button className="button primary" onClick={start} autoFocus>Show me around</button>
          <button className="text-link" onClick={close}>Not now</button>
          <small>You can start the tour any time from Settings.</small>
        </div>
      </div>,
      document.body,
    )
  }

  const step = STEPS[phase.index]
  const shownSteps = STEPS.filter((s) => find(s.target))
  const number = shownSteps.indexOf(step) + 1
  const last = nextShown(phase.index, 1) === null
  const first = nextShown(phase.index, -1) === null
  const pad = 8
  const below = rect ? rect.top + rect.height / 2 < innerHeight / 2 : true
  return createPortal(
    <div className="tour-layer" role="dialog" aria-modal="true" aria-label={`Tour: ${step.title}`}>
      {rect && <div className="tour-spotlight" style={{ top: rect.top - pad, left: rect.left - pad, width: rect.width + pad * 2, height: rect.height + pad * 2 }} />}
      <div className="tour-card" style={rect ? (below ? { top: Math.min(rect.bottom + pad + 16, innerHeight - 220) } : { bottom: Math.min(innerHeight - rect.top + pad + 16, innerHeight - 220) }) : { top: 80 }}>
        <span className="tour-count">{number} of {shownSteps.length}</span>
        <h2 aria-live="polite">{step.title}</h2>
        <p>{step.text}</p>
        <div className="tour-actions">
          <button className="text-link" onClick={close}>Skip</button>
          <span />
          {!first && <button className="text-link" onClick={() => { const n = nextShown(phase.index, -1); if (n !== null) setPhase({ kind: 'step', index: n }) }}>Back</button>}
          <button className="button primary" onClick={() => { const n = nextShown(phase.index, 1); if (n === null) close(); else setPhase({ kind: 'step', index: n }) }}>{last ? 'Done' : 'Next'}</button>
        </div>
      </div>
    </div>,
    document.body,
  )
}
