import { useCallback, useEffect, useRef, useState, type CSSProperties } from 'react'
import { flushSync } from 'react-dom'
import { RoundBack } from './components/ui'
import { Icon, type IconName } from './components/Icons'
import { Tour } from './components/Tour'
import { navKind, revealOnScroll, transitionPage } from './motion'
import { normalizeDesign, type Design } from './data/design'
import { normalizePassport, type Passport } from './data/passport'
import { normalizeRequest, type SampleRequest } from './data/request'
import { useCloud, type Cloud } from './cloud/useCloud'
import { Request } from './screens/Request'
import { Order } from './screens/Order'
import { Piece } from './screens/Piece'
import { Badge } from './screens/Badge'
import { loadLocal, persistenceState, readPref, requestPersistence, saveLocal, writePref, type PersistState } from './storage'
import { APP_VERSION } from './version'
import { Home } from './screens/Home'
import { Product } from './screens/Product'
import { productById } from './data/catalogue'
import { Catalogue } from './screens/Catalogue'
import { Studio } from './screens/Studio'
import { Collection } from './screens/Collection'
import { Orders } from './screens/Orders'
import { Labs } from './screens/Labs'
import { Support } from './screens/Support'
import { WhatsNew } from './screens/WhatsNew'
import { Animations } from './screens/Animations'
import { Settings, type Performance, type Theme } from './screens/Settings'

export type Route = 'home' | 'catalogue' | 'product' | 'studio' | 'collection' | 'piece' | 'badge' | 'request' | 'orders' | 'order' | 'labs' | 'settings' | 'whats-new' | 'support' | 'animations'
const ROUTES: Route[] = ['home', 'catalogue', 'product', 'studio', 'collection', 'piece', 'badge', 'request', 'orders', 'order', 'labs', 'settings', 'whats-new', 'support', 'animations']

/** Hash routes: #/studio/new/bookmark, #/studio/edit/<id>, #/collection/passports … */
function parseHash(): { route: Route; params: string[]; visit: number } {
  const [first = '', ...params] = location.hash.replace(/^#\/?/, '').split('/').map(decodeURIComponent)
  // visit changes on every navigation, so revisiting the same address still opens a fresh screen.
  const visit = Date.now()
  return ROUTES.includes(first as Route) ? { route: first as Route, params, visit } : { route: 'home', params: [], visit }
}

export type Navigate = (path: string) => void

export interface AppData {
  designs: Design[]
  passports: Passport[]
  saveDesign: (design: Design) => void
  deleteDesign: (id: string) => void
  importDesigns: (designs: Design[]) => number
  addPassport: (passport: Passport) => void
  importPassports: (passports: Passport[]) => number
  deletePassport: (code: string) => void
  toggleFavourite: (code: string) => void
  /** The display shelf: which spot (0–11) each piece sits on, by registration code. */
  shelf: Record<string, number>
  setShelf: (slots: Record<string, number>) => void
  /** Sample manufacturing requests (data/request.ts), newest first. */
  requests: SampleRequest[]
  addRequest: (request: SampleRequest) => void
  withdrawRequest: (id: string) => void
  persist: PersistState
  /** Woodimension's online service: real requests and orders, and the published catalogue. */
  cloud: Cloud
}

const toRequests = (list: unknown) => (Array.isArray(list) ? list.map(normalizeRequest).filter((r): r is SampleRequest => !!r) : [])
const toDesigns = (list: unknown) => (Array.isArray(list) ? list.map(normalizeDesign).filter((d): d is Design => !!d) : [])
const toPassports = (list: unknown) => (Array.isArray(list) ? list.map(normalizePassport).filter((p): p is Passport => !!p) : [])

export function App() {
  const [{ route, params, visit }, setLocation] = useState(parseHash)
  const [theme, setTheme] = useState<Theme>(() => readPref<Theme>('theme', 'system'))
  const [reducedMotion, setReducedMotion] = useState(() => readPref('reducedMotion', false))
  const [performance, setPerformance] = useState<Performance>(() => readPref<Performance>('performance', 'default'))
  // Experimental (Settings › Experimental): on phones, content blurs and fades into the top bar.
  const [fadingBars, setFadingBars] = useState(() => readPref('fadingBars', false))
  const [designs, setDesigns] = useState<Design[]>([])
  const [passports, setPassports] = useState<Passport[]>([])
  const [requests, setRequests] = useState<SampleRequest[]>([])
  const cloud = useCloud()
  const [shelf, setShelfState] = useState<Record<string, number>>(() => readPref('shelfSlots', {}))
  const [storageReady, setStorageReady] = useState(false)
  const [persist, setPersist] = useState<PersistState>('unsupported')
  // The welcome tour opens by itself on the first visit, like the app's introduction.
  // 'first' plays the staged opening; a replay from Settings starts fully shown.
  const [tour, setTour] = useState<'first' | 'replay' | null>(() => (readPref('tourCompleted', false) ? null : 'first'))
  const tourOpen = tour !== null
  const finishTour = useCallback(() => { writePref('tourCompleted', true); setTour(null) }, [])

  const routeRef = useRef(route)
  routeRef.current = route

  // A new version of the site installs itself in the background, but a page that's already open
  // (or an installed web app) keeps running the old one until it's reloaded. So when a new version
  // takes over, reload to it, unless that could lose work (Creative Studio, Review & request, the
  // welcome tour): then offer a Reload button instead. Also look for a new version whenever the
  // page comes back to the front.
  const [updateReady, setUpdateReady] = useState(false)
  const tourOpenRef = useRef(false)
  tourOpenRef.current = tourOpen
  useEffect(() => {
    if (!('serviceWorker' in navigator)) return
    const hadController = !!navigator.serviceWorker.controller
    const onChange = () => {
      if (!hadController) return // the very first install isn't an update
      const risky = routeRef.current === 'studio' || routeRef.current === 'request' || tourOpenRef.current
      if (risky) setUpdateReady(true)
      else location.reload()
    }
    const check = () => { if (document.visibilityState === 'visible') navigator.serviceWorker.getRegistration().then((r) => r?.update()).catch(() => {}) }
    navigator.serviceWorker.addEventListener('controllerchange', onChange)
    document.addEventListener('visibilitychange', check)
    check()
    return () => {
      navigator.serviceWorker.removeEventListener('controllerchange', onChange)
      document.removeEventListener('visibilitychange', check)
    }
  }, [])
  const mainRef = useRef<HTMLElement>(null)

  useEffect(() => {
    const onHash = () => {
      const next = parseHash()
      transitionPage(navKind(routeRef.current, next.route), () => {
        flushSync(() => setLocation(next))
        window.scrollTo({ top: 0 })
      })
    }
    addEventListener('hashchange', onHash)
    return () => removeEventListener('hashchange', onHash)
  }, [])

  // Content below the fold fades in as it scrolls into view (waits a frame for the scroll reset).
  useEffect(() => {
    let cleanup = () => {}
    const frame = requestAnimationFrame(() => { if (mainRef.current && storageReady) cleanup = revealOnScroll(mainRef.current) })
    return () => { cancelAnimationFrame(frame); cleanup() }
  }, [route, visit, storageReady])

  useEffect(() => {
    // Web 0.1.0 also kept copies in localStorage; use them only if IndexedDB is empty.
    Promise.all([loadLocal<unknown>('designs', readPref('designs', [])), loadLocal<unknown>('passports', readPref('passports', [])), loadLocal<unknown>('requests', readPref('requests', []))]).then(([d, p, r]) => {
      setDesigns(toDesigns(d))
      setPassports(toPassports(p))
      setRequests(toRequests(r))
      setStorageReady(true)
    })
    persistenceState().then(setPersist)
  }, [])
  // If IndexedDB is unavailable (some private modes), fall back to localStorage.
  useEffect(() => { if (storageReady) saveLocal('designs', designs).then((ok) => { if (!ok) writePref('designs', designs) }) }, [designs, storageReady])
  useEffect(() => { if (storageReady) saveLocal('passports', passports).then((ok) => { if (!ok) writePref('passports', passports) }) }, [passports, storageReady])
  useEffect(() => { if (storageReady) saveLocal('requests', requests).then((ok) => { if (!ok) writePref('requests', requests) }) }, [requests, storageReady])

  // Theme: "system" follows the device; the browser bar colour follows the page background.
  useEffect(() => {
    writePref('theme', theme)
    const root = document.documentElement
    root.dataset.theme = theme
    const media = matchMedia('(prefers-color-scheme: dark)')
    const syncBar = () => {
      const colour = getComputedStyle(root).getPropertyValue('--cream').trim()
      document.querySelector('meta[name="theme-color"]')?.setAttribute('content', colour || '#f8f3e8')
    }
    syncBar()
    media.addEventListener('change', syncBar)
    return () => media.removeEventListener('change', syncBar)
  }, [theme])
  useEffect(() => { document.documentElement.classList.toggle('reduce-motion', reducedMotion); writePref('reducedMotion', reducedMotion) }, [reducedMotion])
  useEffect(() => { document.documentElement.dataset.performance = performance; writePref('performance', performance) }, [performance])
  useEffect(() => { document.documentElement.classList.toggle('fading-bars', fadingBars); writePref('fadingBars', fadingBars) }, [fadingBars])

  // Settings and What's new are deeper screens: their round back button returns to the last tab.
  const lastTab = useRef<Route>('home')
  const DEEP: Route[] = ['settings', 'whats-new', 'support', 'animations', 'product', 'request', 'order', 'piece', 'badge']
  if (!DEEP.includes(route)) lastTab.current = route
  // Deeper screens get the round back button and their title in the phone header.
  const deep = DEEP.includes(route)
  const deepTitle = route === 'whats-new' ? 'What’s new' : route === 'animations' ? 'Animations' : route === 'support' ? 'Help & support' : route === 'product' ? (productById(params[0] ?? '')?.name ?? 'Product') : route === 'request' ? 'Review & request' : route === 'order' ? 'Order tracking' : route === 'piece' ? 'Passport' : route === 'badge' ? 'Badge' : 'Settings'
  const deepBack = route === 'whats-new' || route === 'support' || route === 'animations' ? 'settings' : route === 'product' ? 'catalogue' : route === 'order' ? 'orders' : route === 'piece' ? 'collection/passports' : route === 'badge' ? 'collection/badges' : lastTab.current
  // A product page belongs to the catalogue tab; Review & request to the tab it was opened from.
  const navRoute: Route = route === 'product' ? 'catalogue' : route === 'order' ? 'orders' : route === 'piece' || route === 'badge' ? 'collection' : route === 'request' ? lastTab.current : route

  const navigate: Navigate = useCallback((path) => { location.hash = `/${path}` }, [])

  const askToKeep = () => { if (persist !== 'persisted') requestPersistence().then(setPersist) }
  const data: AppData = {
    designs,
    passports,
    persist,
    saveDesign: (design) => { setDesigns((list) => [design, ...list.filter((d) => d.id !== design.id)]); askToKeep() },
    deleteDesign: (id) => setDesigns((list) => list.filter((d) => d.id !== id)),
    importDesigns: (incoming) => {
      const fresh = incoming.filter((d) => !designs.some((x) => x.id === d.id))
      setDesigns((list) => [...fresh, ...list])
      if (fresh.length) askToKeep()
      return fresh.length
    },
    addPassport: (passport) => { setPassports((list) => [passport, ...list]); askToKeep() },
    importPassports: (incoming) => {
      const fresh = incoming.filter((p, i) => !passports.some((x) => x.code === p.code) && incoming.findIndex((y) => y.code === p.code) === i)
      setPassports((list) => [...fresh, ...list])
      return fresh.length
    },
    deletePassport: (code) => {
      setPassports((list) => list.filter((p) => p.code !== code))
      if (code in shelf) { const next = { ...shelf }; delete next[code]; setShelfState(next); writePref('shelfSlots', next) }
    },
    toggleFavourite: (code) => setPassports((list) => list.map((p) => (p.code === code ? { ...p, favourite: !p.favourite } : p))),
    shelf,
    setShelf: (slots) => { setShelfState(slots); writePref('shelfSlots', slots) },
    requests,
    addRequest: (request) => { setRequests((list) => [request, ...list]); askToKeep() },
    withdrawRequest: (id) => setRequests((list) => list.filter((r) => r.id !== id)),
    cloud,
  }

  return (
    <>
    <div className="app-shell" inert={tourOpen}>
      <a className="skip-link" href="#main">Skip to content</a>
      <aside className="sidebar">
        <Brand onClick={() => navigate('home')} />
        <Nav route={navRoute} navigate={navigate} />
        <div className="sidebar-foot">
          <span className="beta-pill">WEB BETA · {APP_VERSION}</span>
          <button className={route === 'settings' || route === 'whats-new' || route === 'support' || route === 'animations' ? 'quiet active' : 'quiet'} onClick={() => navigate('settings')}>Settings</button>
        </div>
      </aside>
      <div className="main">
        <header className={deep ? 'mobile-header deep' : 'mobile-header'}>
          {deep ? (
            <>
              <RoundBack onClick={() => navigate(deepBack)} label={deepBack === 'settings' ? 'Settings' : deepBack === 'catalogue' ? 'the catalogue' : deepBack === 'orders' ? 'My Orders' : deepBack === 'collection/passports' ? 'My pieces' : deepBack === 'collection/badges' ? 'Achievements' : 'previous page'} />
              <span className="header-title">{deepTitle}</span>
            </>
          ) : (
            <>
              <Brand onClick={() => navigate('home')} />
              <button className="icon-button" onClick={() => navigate('settings')} aria-label="Open settings"><Icon name="settings" /></button>
            </>
          )}
        </header>
        <main id="main" tabIndex={-1} ref={mainRef}>
          {route === 'home' && <Home navigate={navigate} />}
          {route === 'catalogue' && <Catalogue navigate={navigate} />}
          {route === 'product' && <Product key={params[0]} id={params[0]} navigate={navigate} />}
          {route === 'studio' && <Studio key={visit} params={params} data={data} navigate={navigate} storageReady={storageReady} />}
          {route === 'collection' && <Collection tab={params[0]} data={data} navigate={navigate} />}
          {route === 'request' && <Request key={params[0]} designId={params[0]} data={data} navigate={navigate} />}
          {route === 'piece' && <Piece key={params[0]} id={params[0]} data={data} navigate={navigate} />}
          {route === 'badge' && <Badge key={params[0]} id={params[0]} data={data} navigate={navigate} />}
          {route === 'order' && <Order key={params[0]} reference={params[0]} data={data} navigate={navigate} />}
          {route === 'orders' && <Orders sent={params[0] === 'sent' ? params[1] : undefined} data={data} navigate={navigate} />}
          {route === 'animations' && <Animations />}
          {route === 'labs' && <Labs navigate={navigate} />}
          {route === 'settings' && <Settings key={visit} installOpen={params[0] === 'install'} {...{ theme, setTheme, reducedMotion, setReducedMotion, performance, setPerformance, fadingBars, setFadingBars, persist }} onReplayTour={() => setTour('replay')} navigate={navigate} />}
          {route === 'whats-new' && <WhatsNew navigate={navigate} />}
          {route === 'support' && <Support navigate={navigate} startFeature={params[0] === 'feature'} />}
        </main>
      </div>
      <nav className="mobile-nav" aria-label="Main"><NavItems route={navRoute} navigate={navigate} short /></nav>
    </div>
    {updateReady && (
      <div className="update-banner" role="status">
        <span>A new version of Woodimension Web is ready.</span>
        <button className="button primary" onClick={() => location.reload()}>Reload</button>
      </div>
    )}
    {tour && <Tour onFinish={finishTour} staged={tour === 'first'} />}
    </>
  )
}

function Brand({ onClick }: { onClick: () => void }) {
  return <button className="brand" onClick={onClick} aria-label="Woodimension home"><img className="brand-mark" src="./icon-192.png" alt="" aria-hidden="true" width="42" height="42" /><span><strong>Woodimension</strong><small>Craft with imagination</small></span></button>
}

const NAV: [Route, IconName, string, string][] = [
  ['home', 'home', 'Home', 'Home'],
  ['catalogue', 'shop', 'Catalogue', 'Shop'],
  ['studio', 'studio', 'Creative Studio', 'Studio'],
  ['collection', 'collection', 'Collection', 'Mine'],
  ['orders', 'orders', 'My Orders', 'Orders'],
  ['labs', 'labs', 'Labs', 'Labs'],
]

function NavItems({ route, navigate, short = false }: { route: Route; navigate: Navigate; short?: boolean }) {
  const active = NAV.findIndex(([id]) => id === route)
  // Replays the chosen navigation bar style's movement (Liquid, Hop, Jelly…) each time the tab changes.
  const bubble = useRef<HTMLSpanElement>(null)
  const lastActive = useRef(active)
  useEffect(() => {
    const el = bubble.current
    if (!el || lastActive.current === active) return
    lastActive.current = active
    el.classList.remove('moving')
    void el.offsetWidth
    el.classList.add('moving')
  }, [active])
  return (
    // The bubble behind the current tab slides between tabs (hidden on Settings).
    <div className="nav-list" style={{ '--i': Math.max(0, active) } as CSSProperties}>
      <span ref={bubble} className={active < 0 ? 'nav-bubble hidden' : 'nav-bubble'} aria-hidden="true" onAnimationEnd={(e) => e.currentTarget.classList.remove('moving')} />
      {NAV.map(([id, icon, label, shortLabel]) => (
        <button key={id} className={route === id ? 'nav-item active' : 'nav-item'} aria-current={route === id ? 'page' : undefined} onClick={() => navigate(id)} aria-label={short ? label : undefined}>
          <Icon name={icon} /><span className="nav-label">{short ? shortLabel : label}</span>
        </button>
      ))}
    </div>
  )
}

function Nav({ route, navigate }: { route: Route; navigate: Navigate }) {
  return <nav aria-label="Main"><NavItems route={route} navigate={navigate} /></nav>
}
