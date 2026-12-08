import { useEffect, useMemo, useState, type ReactNode } from 'react'
import { createPortal } from 'react-dom'
import type { AppData, Navigate } from '../App'
import { useNews } from '../cloud/useNews'
import { useNotices } from '../cloud/useRemote'
import { BadgeArt } from '../components/BadgeArt'
import { FestiveScene, skyAt } from '../components/FestiveScene'
import { Icon } from '../components/Icons'
import { ProductPreview } from '../components/ProductPreview'
import { BADGES, badgeStatus } from '../data/badges'
import { categoryById, products } from '../data/catalogue'
import { formatUpdated, type Design } from '../data/design'
import { HOME_WIDGETS, DEFAULT_LAYOUT, clockText, currentHour, parseLayout, seasonFor, widgetById, type HomeWidgetId, type SeasonIcon } from '../data/home'
import { categoryOf, requestAsOrder } from '../data/orders'
import { ANDROID_RELEASES_URL, isAndroid, isStandalone } from '../platform'
import { readPref, writePref } from '../storage'
import { ProductCard } from './Catalogue'

/** The header's pen button asks Home to start customising (the header lives outside Home). */
export const CUSTOMISE_HOME_EVENT = 'woodimension:customise-home'

/**
 * Home, like the app's: a seasonal banner (a snowy scene at Christmas, following the time of day), your designs,
 * categories, featured products, how it works, news, your pieces and badges. Its widgets can be moved, removed and
 * added back (the pen button), and the Resume button carries on with your latest design.
 */
export function Home({ navigate, data }: { navigate: Navigate; data: AppData }) {
  const [layout, setLayoutState] = useState<HomeWidgetId[]>(() => parseLayout(readPref<unknown>('homeLayout', null)))
  const setLayout = (next: HomeWidgetId[] | null) => {
    const value = next ?? DEFAULT_LAYOUT
    setLayoutState(value)
    writePref('homeLayout', next)
  }
  const [editing, setEditing] = useState(false)
  const [adding, setAdding] = useState(false)
  useEffect(() => {
    const start = () => setEditing(true)
    addEventListener(CUSTOMISE_HOME_EVENT, start)
    return () => removeEventListener(CUSTOMISE_HOME_EVENT, start)
  }, [])
  useEffect(() => {
    if (!editing) return
    const key = (e: KeyboardEvent) => { if (e.key === 'Escape') setEditing(false) }
    addEventListener('keydown', key)
    return () => removeEventListener('keydown', key)
  }, [editing])

  const notices = useNotices()
  const [androidDismissed, setAndroidDismissed] = useState(() => readPref('androidCardDismissed', false))
  const designs = useMemo(() => [...data.designs].sort((a, b) => (b.updated || '').localeCompare(a.updated || '')), [data.designs])
  const activeOrders = useMemo(() => {
    const all = [...data.cloud.orders, ...data.requests.map(requestAsOrder)]
    return all.filter((o) => ['Awaiting approval', 'Active orders', 'Ready for collection'].includes(categoryOf(o))).length
  }, [data.cloud.orders, data.requests])

  const move = (i: number, by: number) => {
    const j = i + by
    if (j < 0 || j >= layout.length) return
    const next = [...layout]; [next[i], next[j]] = [next[j], next[i]]
    setLayout(next)
  }

  return (
    <div className={editing ? 'page home-page home2 editing' : 'page home-page home2'}>
      {editing && (
        <div className="customise-bar" role="toolbar" aria-label="Customise Home">
          <strong>Customise Home</strong>
          <button className="button primary" onClick={() => setEditing(false)}><Icon name="check" /> Done</button>
        </div>
      )}

      {!editing && (
        <div className="home-desktop-tools">
          <button className="button tonal" data-tour="orders" onClick={() => navigate('orders')}><Icon name="receipt" /> My orders{activeOrders ? ` (${activeOrders})` : ''}</button>
          <button className="button tonal" data-tour="customise" onClick={() => setEditing(true)}><Icon name="pen" /> Customise Home</button>
        </div>
      )}

      {notices.map((n) => (
        <article key={n.key} className={n.key === 'maintenance' ? 'android-card' : 'announcement featured-card'} role="status">
          <span className="tag terracotta">{n.title}</span>
          <p>{n.text}</p>
        </article>
      ))}

      {isAndroid && !androidDismissed && (
        <article className="android-card">
          <button className="close" onClick={() => { setAndroidDismissed(true); writePref('androidCardDismissed', true) }} aria-label="Hide the Android app card">×</button>
          <span className="tag forest">On Android?</span>
          <h2>Get the full Woodimension app</h2>
          <p>Your phone can run the Android app, which has everything here plus AR, the real-wood preview and update notices. Designs saved in this browser stay here; export them first if you want to keep them.</p>
          <a className="button primary" href={ANDROID_RELEASES_URL} target="_blank" rel="noopener noreferrer">Download for Android <span aria-hidden="true">↗</span></a>
        </article>
      )}

      {layout.length === 0 && <p className="muted-note home-empty">{editing ? 'Home is empty. Use “Add a widget” below.' : 'Home is empty. Tap the pen button at the top to add widgets.'}</p>}

      {layout.map((id, i) => (
        <EditableWidget key={id} id={id} editing={editing} first={i === 0} last={i === layout.length - 1}
          onUp={() => move(i, -1)} onDown={() => move(i, 1)} onRemove={() => setLayout(layout.filter((w) => w !== id))}>
          <WidgetContent id={id} navigate={navigate} data={data} designs={designs} />
        </EditableWidget>
      ))}

      {editing && (
        <div className="add-widget-row">
          <button className="button tonal" onClick={() => setAdding(true)}>＋ Add a widget</button>
        </div>
      )}

      {!isStandalone && !editing && (
        <button className="install-banner" onClick={() => navigate('settings/install')}>
          <span className="install-icon" aria-hidden="true">＋</span>
          <span><strong>Add Woodimension to your home screen</strong><small>Optional. It also helps your browser keep your designs.</small></span>
          <span aria-hidden="true">→</span>
        </button>
      )}
      {!isAndroid && !editing && <p className="companion-note">Woodimension’s app is made for Android. This web version is its companion for iPhone, iPad, Huawei and computers.</p>}

      {adding && (
        <Modal title="Add a widget" onClose={() => setAdding(false)}>
          {HOME_WIDGETS.filter((w) => !layout.includes(w.id)).length === 0 && <p>Every widget is already on Home. Remove one with ✕ to add it again later.</p>}
          <div className="widget-options">
            {HOME_WIDGETS.filter((w) => !layout.includes(w.id)).map((w) => (
              <button key={w.id} className="widget-option" onClick={() => { setLayout([...layout, w.id]); setAdding(false) }}>
                <span><strong>{w.label}</strong><small>{w.description}</small></span><span className="plus" aria-hidden="true">＋</span>
              </button>
            ))}
          </div>
          <button className="text-link" onClick={() => { setLayout(null); setAdding(false) }}>Reset to the standard Home</button>
        </Modal>
      )}

      {!editing && <ResumeButtons designs={designs.slice(0, 2)} activeOrders={activeOrders} navigate={navigate} />}
    </div>
  )
}

/** One widget: while customising it gains an outline, its name and buttons to move or remove it; its own buttons rest. */
function EditableWidget({ id, editing, first, last, onUp, onDown, onRemove, children }: {
  id: HomeWidgetId; editing: boolean; first: boolean; last: boolean; onUp: () => void; onDown: () => void; onRemove: () => void; children: ReactNode
}) {
  const label = widgetById(id).label
  return (
    <section className={editing ? 'home-widget editing' : 'home-widget'} aria-label={label}>
      {editing && (
        <div className="widget-tools">
          <span className="drag" aria-hidden="true">⠿</span>
          <strong>{label}</strong>
          <button className="icon-button" onClick={onUp} disabled={first} aria-label={`Move ${label} up`}>↑</button>
          <button className="icon-button" onClick={onDown} disabled={last} aria-label={`Move ${label} down`}>↓</button>
          <button className="icon-button" onClick={onRemove} aria-label={`Remove ${label}`}>✕</button>
        </div>
      )}
      <div className="widget-body" inert={editing}>{children}</div>
    </section>
  )
}

function WidgetContent({ id, navigate, data, designs }: { id: HomeWidgetId; navigate: Navigate; data: AppData; designs: Design[] }) {
  switch (id) {
    case 'seasonal': return <SeasonalBanner navigate={navigate} />
    case 'designs': return (
      <>
        <Header title="Your designs" action="Open Studio" onAction={() => navigate('studio')} />
        <div className="design-row" data-owns-sideways="" data-tour="designs">
          {designs.slice(0, 6).map((d) => (
            <button key={d.id} className="design-tile" onClick={() => navigate(`studio/edit/${encodeURIComponent(d.id)}`)} aria-label={`Open ${d.name} in Creative Studio`}>
              <span className="design-thumb"><ProductPreview design={d} caption={false} /></span>
              <strong>{d.name}</strong>
              <small>Edited {formatUpdated(d.updated)}</small>
            </button>
          ))}
          <button className="design-tile new" onClick={() => navigate('studio/new/keychain')} aria-label="New design">
            <span className="design-thumb dashed"><span aria-hidden="true">＋</span></span>
            <strong>New design</strong>
            <small>Keychain, bookmark, coaster</small>
          </button>
        </div>
      </>
    )
    case 'categories': return (
      <div className="category-chips" role="group" aria-label="Shop by kind">
        {[['All', ''], ['Keychains', 'keychain'], ['Coasters', 'coaster'], ['Bookmarks', 'bookmark'], ['Desk decor', 'desk']].map(([label, cat], i) => (
          <button key={label} className={i === 0 ? 'chip selected' : 'chip'} onClick={() => navigate(cat ? `catalogue/${cat}` : 'catalogue')}>{label}</button>
        ))}
      </div>
    )
    case 'featured': return (
      <>
        <Header title="Featured products" action="Browse all" onAction={() => navigate('catalogue')} />
        <div className="featured-grid">{products.filter((p) => p.featured).slice(0, 4).map((p) => <ProductCard key={p.id} product={p} navigate={navigate} />)}</div>
      </>
    )
    case 'how': return (
      <article className="how-card">
        <h2>How it works</h2>
        <ol>
          {[['Design', 'Add text or art in Creative Studio'], ['We engrave', 'Cut and engraved in real birch'], ['Ready to collect', 'We tell you when it’s ready; pay when you collect']].map(([t, c], i) => (
            <li key={t}><span className="step-number">{i + 1}</span><strong>{t}</strong><small>{c}</small></li>
          ))}
        </ol>
      </article>
    )
    case 'news': return <News navigate={navigate} />
    case 'pieces': return (
      <>
        <Header title="Your pieces" action={data.passports.length ? 'See all' : undefined} onAction={() => navigate('collection')} />
        {data.passports.length === 0 ? (
          <button className="card register-prompt" onClick={() => navigate('collection')}>
            <strong>Register your first piece</strong>
            <span>Enter the code printed on your Woodimension certificate.</span>
          </button>
        ) : (
          <div className="design-row" data-owns-sideways="">
            {data.passports.slice(0, 8).map((p) => (
              <button key={p.code} className="piece-tile" onClick={() => navigate(`piece/${p.localId}`)}>
                <span className="design-thumb"><ProductPreview category={p.categoryId} caption={false} /></span>
                <strong>{p.product}</strong>
                <small>{categoryById(p.categoryId)?.shortName ?? ''}</small>
              </button>
            ))}
          </div>
        )}
      </>
    )
    case 'badges': {
      const ctx = { designs: data.designs, passports: data.passports, shelf: data.shelf }
      const earned = BADGES.filter((b) => badgeStatus(b, ctx).state === 'unlocked')
      return (
        <>
          <Header title={`Badges (${earned.length}/${BADGES.length})`} action="All badges" onAction={() => navigate('collection/badges')} />
          {earned.length === 0
            ? <p className="muted-note home-note">Badges unlock as you design, register pieces and explore. No streaks, no pressure.</p>
            : <div className="design-row badge-row" data-owns-sideways="">{earned.map((b) => (
              <button key={b.id} className="badge-tile" onClick={() => navigate(`badge/${b.id}`)}><BadgeArt shape={b.shape} tone={b.tone} unlocked /><small>{b.title}</small></button>
            ))}</div>}
        </>
      )
    }
  }
}

function Header({ title, action, onAction }: { title: string; action?: string; onAction: () => void }) {
  return <div className="home-section-header"><h2>{title}</h2>{action && <button className="text-link" onClick={onAction}>{action}</button>}</div>
}

const SEASON_ICONS: Record<SeasonIcon, string> = { gift: '🎁', sparkle: '✨', heart: '❤', flower: '🌷', book: '📖', sun: '☀', school: '🎒', cup: '☕' }

/** The seasonal banner. At Christmas: the snowy scene, following the time of day, with the clock button to choose. */
function SeasonalBanner({ navigate }: { navigate: Navigate }) {
  const banner = useMemo(() => seasonFor(new Date()), [])
  const [setting, setSettingState] = useState<number | null>(() => readPref<number | null>('bannerHour', null))
  const setSetting = (h: number | null) => { setSettingState(h); writePref('bannerHour', h) }
  const [clock, setClock] = useState(currentHour)
  useEffect(() => { const timer = setInterval(() => setClock(currentHour()), 30_000); return () => clearInterval(timer) }, [])
  const [choosing, setChoosing] = useState(false)
  const hour = setting ?? clock
  const sky = skyAt(hour)
  const festive = !!banner.festive
  const act = () => {
    const a = banner.action
    if ('design' in a) navigate(`studio/new/${a.design}`)
    else navigate('catalogue')
  }
  return (
    <article className={`season-banner${festive ? ' festive' : ''}${festive && sky.darkText ? ' dark-text' : ''}`} data-tour="banner">
      {festive && <FestiveScene hour={hour} />}
      <div className="season-copy">
        <span className="season-eyebrow">{banner.eyebrow}</span>
        <h2>{banner.title}</h2>
        <p>{banner.body}</p>
        <button className={festive ? 'button festive-button' : 'button primary'} onClick={act}>{banner.button}</button>
      </div>
      {festive
        ? <button className="banner-clock" onClick={() => setChoosing(true)} aria-label={`Banner time: ${setting === null ? 'live' : clockText(setting)}`}>🕒 {setting === null ? 'Live' : clockText(setting)}</button>
        : <span className="season-icon" aria-hidden="true">{SEASON_ICONS[banner.icon]}</span>}
      {choosing && (
        <Modal title="Banner time" onClose={() => setChoosing(false)}>
          <p>The Christmas banner follows the time of day: sunrise at about 7, a bright sky by day, sunset at about 4 to 5 and night from 6.</p>
          <div className="connected-group" role="radiogroup" aria-label="Banner time">
            <button role="radio" aria-checked={setting === null} className={setting === null ? 'selected' : ''} onClick={() => setSetting(null)}>Live</button>
            <button role="radio" aria-checked={setting !== null} className={setting !== null ? 'selected' : ''} onClick={() => setSetting(setting ?? Math.round(clock * 4) / 4)}>Choose a time</button>
          </div>
          {setting === null
            ? <p className="muted-note">Following your device’s clock (now {clockText(clock)}).</p>
            : (
              <>
                <p className="banner-time-value">{clockText(setting)}</p>
                <input type="range" min={0} max={23.75} step={0.25} value={setting} onChange={(e) => setSetting(Number(e.target.value))} aria-label="Banner time" className="time-slider" />
                <div className="chip-row">
                  {([['Sunrise', 7], ['Day', 11], ['Sunset', 16.75], ['Night', 21]] as const).map(([l, h]) => (
                    <button key={l} className={setting === h ? 'chip selected' : 'chip'} onClick={() => setSetting(h)}>{l}</button>
                  ))}
                </div>
              </>
            )}
        </Modal>
      )}
    </article>
  )
}

/** News from the workshop: Woodimension's posts, each dismissible; dismissed ones stay in Labs. */
function News({ navigate }: { navigate: Navigate }) {
  const posts = useNews()
  const [dismissed, setDismissed] = useState<string[]>(() => readPref<string[]>('dismissedPosts', []))
  const shown = posts.filter((p) => !dismissed.includes(p.id))
  const dismiss = (id: string) => { const next = [...dismissed, id]; setDismissed(next); writePref('dismissedPosts', next) }
  return (
    <>
      <Header title="News from the workshop" action={dismissed.length ? `Dismissed (${dismissed.length})` : 'Labs'} onAction={() => navigate('labs')} />
      {shown.length === 0
        ? <p className="muted-note home-note">You’re all caught up. Workshop news and experiments are in Discover › Woodimension Labs.</p>
        : shown.map((p) => (
          <article key={p.id} className="announcement news-card">
            <button className="close" onClick={() => dismiss(p.id)} aria-label="Dismiss">×</button>
            <span className="tag terracotta">{p.tag}</span>
            <h3>{p.title}</h3>
            <p>{p.summary}</p>
          </article>
        ))}
    </>
  )
}

/**
 * Resume (your latest design) joined to an arrow, like the app's split button. The arrow opens another design and
 * My orders above it; scrolling down shrinks it to just the arrow, and Resume moves into the menu.
 */
function ResumeButtons({ designs, activeOrders, navigate }: { designs: Design[]; activeOrders: number; navigate: Navigate }) {
  const [open, setOpen] = useState(false)
  const [atTop, setAtTop] = useState(true)
  useEffect(() => {
    const main = document.getElementById('main')
    const check = () => setAtTop((main && main.scrollTop > 0 ? main.scrollTop : scrollY) < 40)
    addEventListener('scroll', check, { passive: true })
    main?.addEventListener('scroll', check, { passive: true })
    return () => { removeEventListener('scroll', check); main?.removeEventListener('scroll', check) }
  }, [])
  const [first, second] = designs
  const joined = !!first && atTop
  const openDesign = (d: Design) => { setOpen(false); navigate(`studio/edit/${encodeURIComponent(d.id)}`) }
  const kind = (d: Design) => (categoryById(d.category)?.shortName ?? 'design').toLowerCase()
  const items: { label: string; icon: ReactNode; run: () => void }[] = [
    { label: activeOrders ? `My orders (${activeOrders} in progress)` : 'My orders', icon: <Icon name="receipt" />, run: () => { setOpen(false); navigate('orders') } },
    ...(second ? [{ label: second.name, icon: <Thumb design={second} />, run: () => openDesign(second) }] : []),
    ...(first && !joined ? [{ label: `Resume ${kind(first)}`, icon: <Thumb design={first} />, run: () => openDesign(first) }] : []),
  ]
  return (
    <div className="resume-fab">
      <div className={open ? 'resume-menu open' : 'resume-menu'} aria-hidden={!open}>
        {items.map((it, i) => (
          <button key={it.label} className="resume-item" style={{ transitionDelay: open ? `${(items.length - 1 - i) * 50}ms` : '0ms' }} onClick={it.run} tabIndex={open ? 0 : -1}>
            {it.icon}<span>{it.label}</span>
          </button>
        ))}
      </div>
      <div className={joined ? 'resume-split joined' : 'resume-split'}>
        {first && (
          <button className="resume-main" onClick={() => openDesign(first)} tabIndex={joined ? 0 : -1} aria-hidden={!joined}>
            <Thumb design={first} /><span>Resume {kind(first)}</span>
          </button>
        )}
        <button className={open ? 'resume-arrow open' : 'resume-arrow'} onClick={() => setOpen(!open)} aria-expanded={open} aria-label={open ? 'Close the menu' : 'More: your designs and orders'}>
          <span aria-hidden="true">⌃</span>
        </button>
      </div>
    </div>
  )
}

/** A small round wooden badge with the design's first letter (its kind of piece in words for screen readers). */
function Thumb({ design }: { design: Design }) {
  const letter = (design.text || design.name).trim().charAt(0).toUpperCase() || '✦'
  return <span className="resume-thumb" aria-hidden="true">{letter}</span>
}

/** A simple dialog: a dimmed backdrop and a card; Escape or the backdrop closes it. */
export function Modal({ title, onClose, children }: { title: string; onClose: () => void; children: ReactNode }) {
  useEffect(() => {
    const key = (e: KeyboardEvent) => { if (e.key === 'Escape') onClose() }
    addEventListener('keydown', key)
    return () => removeEventListener('keydown', key)
  }, [onClose])
  // On the page itself, not inside whatever opened it (the festive banner's white words would otherwise colour it).
  return createPortal(
    <div className="modal-backdrop" onClick={onClose}>
      <div className="modal" role="dialog" aria-modal="true" aria-label={title} onClick={(e) => e.stopPropagation()}>
        <h2>{title}</h2>
        {children}
        <div className="modal-actions"><button className="button tonal" onClick={onClose}>Done</button></div>
      </div>
    </div>,
    document.body,
  )
}

