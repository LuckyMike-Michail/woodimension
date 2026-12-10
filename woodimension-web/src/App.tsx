import { useCallback, useEffect, useMemo, useRef, useState, type CSSProperties } from 'react'
import { flushSync } from 'react-dom'
import { RoundBack } from './components/ui'
import { Icon, type IconName } from './components/Icons'
import { Tour } from './components/Tour'
import { AppTour, OFFER_TOUR_EVENT, START_TOUR_EVENT } from './components/AppTour'
import { navKind, revealOnScroll, transitionPage } from './motion'
import { getAppearance, useAppearance, type PageTransitionId } from './appearance'
import { applyLook, ownsSideways, springTo, swipeLook } from './swipeTabs'
import { normalizeDesign, type Design } from './data/design'
import { normalizePassport, type Passport } from './data/passport'
import { normalizeRequest, type SampleRequest } from './data/request'
import { useCloud, type Cloud } from './cloud/useCloud'
import { Request } from './screens/Request'
import { Basket } from './screens/Basket'
import { Ideas } from './screens/Ideas'
import { Order } from './screens/Order'
import { Piece } from './screens/Piece'
import { Badge } from './screens/Badge'
import { loadLocal, persistenceState, readPref, requestPersistence, saveLocal, writePref, type PersistState } from './storage'
import { APP_VERSION } from './version'
import { Home, CUSTOMISE_HOME_EVENT } from './screens/Home'
import { Product } from './screens/Product'
import { productById } from './data/catalogue'
import { Catalogue } from './screens/Catalogue'
import { Studio } from './screens/Studio'
import { Collection } from './screens/Collection'
import { Orders } from './screens/Orders'
import { Labs } from './screens/Labs'
import { Discover } from './screens/Discover'
import M3E_SHAPES from './data/m3eShapes.json'
import { Support } from './screens/Support'
import { WhatsNew } from './screens/WhatsNew'
import { Animations } from './screens/Animations'
import { Settings, type Performance, type Theme } from './screens/Settings'

export type Route = 'home' | 'catalogue' | 'product' | 'studio' | 'collection' | 'piece' | 'badge' | 'request' | 'orders' | 'order' | 'discover' | 'labs' | 'settings' | 'whats-new' | 'support' | 'animations' | 'basket' | 'ideas'
const ROUTES: Route[] = ['basket', 'ideas', 'home', 'catalogue', 'product', 'studio', 'collection', 'piece', 'badge', 'request', 'orders', 'order', 'discover', 'labs', 'settings', 'whats-new', 'support', 'animations']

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
  const finishTour = useCallback(() => {
    // Someone who has just been through the welcome tour is offered the guided tour of Home.
    setTour((t) => { if (t === 'first') writePref('homeTourPending', true); return null })
    writePref('tourCompleted', true)
  }, [])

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
  const swipeLayerRef = useRef<HTMLDivElement>(null)
  const [swipe, setSwipe] = useState<{ to: Route; style: PageTransitionId } | null>(null)
  /** Set when a swipe between tabs finishes: the page is already in place, so the route change isn't animated. */
  const swipedRef = useRef(false)
  const appearance = useAppearance()

  useEffect(() => {
    const onHash = () => {
      const next = parseHash()
      if (swipedRef.current) {
        swipedRef.current = false
        flushSync(() => { setLocation(next); setSwipe(null) })
        applyLook(mainRef.current, null)
        window.scrollTo({ top: 0 })
        return
      }
      transitionPage(navKind(routeRef.current, next.route), () => {
        flushSync(() => setLocation(next))
        window.scrollTo({ top: 0 })
      })
    }
    addEventListener('hashchange', onHash)
    return () => removeEventListener('hashchange', onHash)
  }, [])

  // Swipe between tabs (Settings › Buttons and navigation): touch only; the tab bar stays put until you let go.
  useEffect(() => {
    const main = mainRef.current
    if (!appearance.swipeTabs || !main) return
    const order = NAV.map(([id]) => id)
    let start: { x: number; y: number; id: number } | null = null
    let started = false
    let busy = false
    let dir = 1
    let to: Route | null = null
    let progress = 0
    let style: PageTransitionId = 'slide'
    let samples: { x: number; t: number }[] = []
    // The middle of the window, in each page's own pixels (measured when the swipe starts).
    let mainCy = 0
    let layerCy = 0
    const paint = (x: number) => {
      progress = x
      applyLook(main, swipeLook(style, x, dir, mainCy))
      applyLook(swipeLayerRef.current, swipeLook(style, x - 1, dir, layerCy))
    }
    const onDown = (e: PointerEvent) => {
      if (e.pointerType === 'mouse' || busy || !order.includes(routeRef.current)) return
      if (ownsSideways(e.target, main)) return
      start = { x: e.clientX, y: e.clientY, id: e.pointerId }
      started = false
      samples = []
    }
    const onMove = (e: PointerEvent) => {
      if (!start || e.pointerId !== start.id) return
      const dx = e.clientX - start.x
      const dy = e.clientY - start.y
      if (!started) {
        if (Math.abs(dy) > 12) { start = null; return }
        if (Math.abs(dx) < 16 || Math.abs(dx) < Math.abs(dy) * 2) return
        const i = order.indexOf(routeRef.current)
        const target = order[i + (dx < 0 ? 1 : -1)]
        if (!target) { start = null; return }
        dir = dx < 0 ? 1 : -1
        to = target
        const root = document.documentElement
        style = root.classList.contains('reduce-motion') || matchMedia('(prefers-reduced-motion: reduce)').matches ? 'fade'
          : root.dataset.performance === 'performance' ? 'slide' : getAppearance().pageTransition
        started = true
        document.documentElement.classList.add('swiping')
        flushSync(() => setSwipe({ to: target, style }))
        // The incoming tab sits where the page would be at the top of the window.
        const layer = swipeLayerRef.current
        const box = main.getBoundingClientRect()
        mainCy = innerHeight / 2 - box.top
        layerCy = innerHeight / 2 - main.offsetTop
        if (layer) { layer.style.left = `${box.left}px`; layer.style.width = `${box.width}px`; layer.style.top = `${main.offsetTop}px` }
      }
      e.preventDefault()
      samples.push({ x: e.clientX, t: e.timeStamp })
      if (samples.length > 5) samples.shift()
      paint(Math.min(1, Math.max(0, (-dx * dir) / main.clientWidth)))
    }
    const onUp = (e: PointerEvent) => {
      if (!start || e.pointerId !== start.id) return
      start = null
      if (!started) return
      const a = samples[0]
      const b = samples[samples.length - 1]
      const velocity = a && b && b.t > a.t ? ((b.x - a.x) / (b.t - a.t)) * 1000 : 0
      const finish = progress > 0.5 || (-velocity * dir > 500 && progress > 0.08)
      busy = true
      springTo(progress, finish ? 1 : 0, 0, paint).then(() => {
        busy = false
        document.documentElement.classList.remove('swiping')
        if (finish && to) { swipedRef.current = true; location.hash = `/${to}` }
        else { setSwipe(null); applyLook(main, null) }
      })
    }
    main.addEventListener('pointerdown', onDown)
    addEventListener('pointermove', onMove, { passive: false })
    addEventListener('pointerup', onUp)
    addEventListener('pointercancel', onUp)
    return () => {
      main.removeEventListener('pointerdown', onDown)
      removeEventListener('pointermove', onMove)
      removeEventListener('pointerup', onUp)
      removeEventListener('pointercancel', onUp)
    }
  }, [appearance.swipeTabs])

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
  // My orders and Labs are deeper screens now (My orders from the top of Home, Labs from Discover), like the app.
  const DEEP: Route[] = ['basket', 'ideas', 'settings', 'whats-new', 'support', 'animations', 'product', 'request', 'order', 'orders', 'labs', 'piece', 'badge']
  if (!DEEP.includes(route)) lastTab.current = route
  // Deeper screens get the round back button and their title in the phone header.
  const deep = DEEP.includes(route)
  const deepTitle = route === 'whats-new' ? 'What’s new' : route === 'animations' ? 'Animations' : route === 'support' ? 'Help & support' : route === 'product' ? (productById(params[0] ?? '')?.name ?? 'Product') : route === 'request' ? 'Review & request' : route === 'order' ? 'Order tracking' : route === 'orders' ? 'My orders' : route === 'basket' ? 'Basket' : route === 'ideas' ? 'Ideas' : route === 'labs' ? 'Woodimension Labs' : route === 'piece' ? 'Passport' : route === 'badge' ? 'Badge' : 'Settings'
  const deepBack = route === 'whats-new' || route === 'support' || route === 'animations' ? 'settings' : route === 'product' ? 'catalogue' : route === 'order' || route === 'basket' ? 'orders' : route === 'labs' ? 'discover' : route === 'piece' ? 'collection/passports' : route === 'badge' ? 'collection/badges' : lastTab.current
  // A product page belongs to the catalogue tab; Review & request to the tab it was opened from.
  const navRoute: Route = route === 'product' ? 'catalogue' : route === 'order' || route === 'orders' || route === 'basket' || route === 'ideas' ? lastTab.current : route === 'labs' ? 'discover' : route === 'piece' || route === 'badge' ? 'collection' : route === 'request' ? lastTab.current : route

  const navigate: Navigate = useCallback((path) => { location.hash = `/${path}` }, [])

  // A couple of seconds after arriving on Home, just after the welcome tour: offer the guided tour, once.
  useEffect(() => {
    if (route !== 'home' || tour || !readPref('homeTourPending', false)) return
    const timer = setTimeout(() => { writePref('homeTourPending', false); dispatchEvent(new Event(OFFER_TOUR_EVENT)) }, 2000)
    return () => clearTimeout(timer)
  }, [route, tour])
  const takeTour = () => { navigate('home'); setTimeout(() => dispatchEvent(new Event(START_TOUR_EVENT)), 900) }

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

  // One page, for the main area and for the tab coming in during a swipe between tabs.
  const page = (r: Route, ps: string[]) => (
    <>
      {r === 'home' && <Home navigate={navigate} data={data} />}
      {r === 'catalogue' && <Catalogue key={ps[0] ?? 'all'} navigate={navigate} initial={ps[0]} />}
      {r === 'product' && <Product key={ps[0]} id={ps[0]} navigate={navigate} />}
      {r === 'studio' && <Studio key={visit} params={ps} data={data} navigate={navigate} storageReady={storageReady} />}
      {r === 'collection' && <Collection tab={ps[0]} data={data} navigate={navigate} />}
      {r === 'request' && <Request key={ps[0]} designId={ps[0]} data={data} navigate={navigate} />}
      {r === 'basket' && <Basket data={data} navigate={navigate} />}
      {r === 'ideas' && <Ideas key={ps[0] ?? 'all'} category={ps[0]} data={data} navigate={navigate} />}
      {r === 'piece' && <Piece key={ps[0]} id={ps[0]} data={data} navigate={navigate} />}
      {r === 'badge' && <Badge key={ps[0]} id={ps[0]} data={data} navigate={navigate} />}
      {r === 'order' && <Order key={ps[0]} reference={ps[0]} data={data} navigate={navigate} />}
      {r === 'orders' && <Orders sent={ps[0] === 'sent' ? ps[1] : undefined} data={data} navigate={navigate} />}
      {r === 'animations' && <Animations />}
      {r === 'discover' && <Discover navigate={navigate} />}
      {r === 'labs' && <Labs navigate={navigate} />}
      {r === 'settings' && <Settings key={visit} installOpen={ps[0] === 'install'} {...{ theme, setTheme, reducedMotion, setReducedMotion, performance, setPerformance, fadingBars, setFadingBars, persist }} onReplayTour={() => setTour('replay')} onTakeTour={takeTour} navigate={navigate} />}
      {r === 'whats-new' && <WhatsNew navigate={navigate} />}
      {r === 'support' && <Support navigate={navigate} startFeature={ps[0] === 'feature'} />}
    </>
  )

  return (
    <>
    <div className="app-shell" inert={tourOpen}>
      <a className="skip-link" href="#main">Skip to content</a>
      <aside className="sidebar">
        <Brand onClick={() => navigate('home')} />
        <Nav route={navRoute} navigate={navigate} />
        <div className="sidebar-foot">
          <span className="beta-pill">WEB BETA · {APP_VERSION}</span>
          <button className={route === 'orders' || route === 'order' ? 'quiet active' : 'quiet'} onClick={() => navigate('orders')}><Icon name="receipt" /> My orders</button>
          <button className={route === 'settings' || route === 'whats-new' || route === 'support' || route === 'animations' ? 'quiet active' : 'quiet'} data-tour="settings" onClick={() => navigate('settings')}><Icon name="person" /> Settings</button>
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
              <button className="icon-button" data-tour="orders" onClick={() => navigate('orders')} aria-label="My orders"><Icon name="receipt" /></button>
              <Brand onClick={() => navigate('home')} />
              <span className="header-actions">
                {/* Always there, so it can shrink away and grow back as you leave and return to Home (it used to pop). */}
                <button className={route === 'home' ? 'icon-button header-pen' : 'icon-button header-pen gone'} data-tour="customise" onClick={() => dispatchEvent(new Event(CUSTOMISE_HOME_EVENT))}
                  aria-label="Customise Home" aria-hidden={route !== 'home'} tabIndex={route === 'home' ? 0 : -1} disabled={route !== 'home'}><Icon name="pen" /></button>
                <button className="avatar-button" data-tour="settings" onClick={() => navigate('settings')} aria-label="Settings"><Icon name="person" /></button>
              </span>
            </>
          )}
        </header>
        <main id="main" tabIndex={-1} ref={mainRef}>
          {page(route, params)}
        </main>
        {swipe && <div className={swipe.style === 'cardswipe' ? 'swipe-layer under' : 'swipe-layer'} ref={swipeLayerRef} aria-hidden="true">{page(swipe.to, [])}</div>}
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
    <AppTour />
    </>
  )
}

function Brand({ onClick }: { onClick: () => void }) {
  return <button className="brand" onClick={onClick} aria-label="Woodimension home"><img className="brand-mark" src="./icon-192.png" alt="" aria-hidden="true" width="42" height="42" /><span><strong>Woodimension</strong><small>Craft with imagination</small></span></button>
}

/** The tabs, in the app's order: Home, Collection, Studio, Discover, Shop. */
const NAV: [Route, IconName, string, string][] = [
  ['home', 'home', 'Home', 'Home'],
  ['collection', 'collection', 'Collection', 'Collection'],
  ['studio', 'studio', 'Creative Studio', 'Studio'],
  ['discover', 'discover', 'Discover', 'Discover'],
  ['catalogue', 'store', 'Shop', 'Shop'],
]

/** Material 3 Expressive's 35 shapes (exported from the app's own shape library), as SVG paths in a 0–1 box. */
const SHAPES = Object.values(M3E_SHAPES as Record<string, string>)
let lastShape = -1
/** A random shape for the chosen tab, never the same one twice in a row. */
function nextShape() {
  let i = Math.floor(Math.random() * SHAPES.length)
  if (i === lastShape) i = (i + 1) % SHAPES.length
  lastShape = i
  return SHAPES[i]
}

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
  // A new shape behind the chosen tab's icon each time the tab changes.
  const shape = useMemo(() => nextShape(), [active])
  return (
    // The bubble behind the current tab slides between tabs (hidden on Settings).
    <div className="nav-list" style={{ '--i': Math.max(0, active) } as CSSProperties}>
      <span ref={bubble} className={active < 0 ? 'nav-bubble hidden' : 'nav-bubble'} aria-hidden="true" onAnimationEnd={(e) => e.currentTarget.classList.remove('moving')} />
      {NAV.map(([id, icon, label, shortLabel]) => (
        <button key={id} data-tour={`tab-${id}`} className={route === id ? 'nav-item active' : 'nav-item'} aria-current={route === id ? 'page' : undefined} onClick={() => navigate(id)} aria-label={short ? label : undefined}>
          <span className="nav-icon">
            {route === id && <svg key={shape} className="nav-shape" viewBox="0 0 1 1" aria-hidden="true"><path d={shape} /></svg>}
            <Icon name={icon} />
          </span>
          <span className="nav-label">{short ? shortLabel : label}</span>
        </button>
      ))}
    </div>
  )
}

function Nav({ route, navigate }: { route: Route; navigate: Navigate }) {
  return <nav aria-label="Main"><NavItems route={route} navigate={navigate} /></nav>
}
