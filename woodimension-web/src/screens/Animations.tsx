import { useEffect, useState, type CSSProperties } from 'react'
import { Icon } from '../components/Icons'
import { PageHeader } from '../components/ui'
import { PAGE_TRANSITIONS, PILL_STYLES, setAppearance, useAppearance, type PillStyle } from '../appearance'

/** Every page transition and navigation bar style, each playing a demo of itself. Tap one to use it. */
export function Animations() {
  const a = useAppearance()
  return (
    <div className="page settings-page">
      <PageHeader kicker="Settings" title="Animations" copy="Each one plays by itself. Tap one to use it. Reduce motion and Performance keep their own quicker, calmer motion." />
      <section className="settings-card">
        <h2>Page transitions</h2>
        <div className="anim-list">
          {PAGE_TRANSITIONS.map((t) => (
            <button key={t.id} className={a.pageTransition === t.id ? 'anim-option selected' : 'anim-option'} aria-pressed={a.pageTransition === t.id} onClick={() => setAppearance({ pageTransition: t.id })}>
              <span className="page-demo" data-demo={t.id} aria-hidden="true"><i className="a" /><i className="b" /></span>
              <span><strong>{t.label}{t.isNew && <span className="new">NEW</span>}</strong><small>{t.description}</small></span>
            </button>
          ))}
        </div>
      </section>
      <section className="settings-card">
        <h2>Navigation bar</h2>
        <div className="anim-list">
          {PILL_STYLES.map((p) => (
            <button key={p.id} className={a.pill === p.id ? 'anim-option selected' : 'anim-option'} aria-pressed={a.pill === p.id} onClick={() => setAppearance({ pill: p.id })}>
              <PillDemo style={p.id} />
              <span><strong>{p.label}{['liquid', 'hop', 'magnet'].includes(p.id) && <span className="new">NEW</span>}</strong><small>{p.description}</small></span>
            </button>
          ))}
        </div>
      </section>
    </div>
  )
}

/** A small navigation bar whose highlight moves between three tabs by itself, in this style. */
function PillDemo({ style }: { style: PillStyle }) {
  const [i, setI] = useState(0)
  const [moving, setMoving] = useState(0)
  useEffect(() => {
    const order = [1, 2, 0, 2, 1, 0]
    let n = 0
    const t = setInterval(() => { setI(order[n++ % order.length]); setMoving((m) => m + 1) }, 1700)
    return () => clearInterval(t)
  }, [])
  return (
    <span className="pill-demo" data-pill={style} aria-hidden="true">
      <span className="nav-list" style={{ '--i': i } as CSSProperties}>
        <span key={moving} className={moving ? 'nav-bubble moving' : 'nav-bubble'} />
        {(['home', 'studio', 'orders'] as const).map((icon, k) => (
          <span key={icon} className={k === i ? 'nav-item active' : 'nav-item'}><Icon name={icon} /></span>
        ))}
      </span>
    </span>
  )
}
