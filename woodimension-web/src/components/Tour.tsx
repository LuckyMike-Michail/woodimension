import { useEffect, useRef, useState, type PointerEvent } from 'react'
import { motionReduced } from '../motion'
import { Icon, type IconName } from './Icons'

/**
 * The welcome tour, matching the Android app's introduction (ui/onboarding/OnboardingScreen.kt):
 * five short pages with a slowly turning shape, a progress line, Skip, Back and Next /
 * Get started. Shown once on the first visit and again from Settings › Replay introduction.
 * Swipe, the arrow keys and the buttons all change page; Escape skips.
 */

type Tone = 'forest' | 'terra' | 'beige'
interface IntroPage { title: string; body: string; icon: IconName | 'brand'; shape: string; tone: Tone }

/** A rounded wavy outline around a circle: n bumps of depth `depth` (like the app's Material shapes). */
function wavyShape(n: number, depth: number, start = -90): string {
  const steps = 360
  const points: string[] = []
  for (let i = 0; i < steps; i++) {
    const a = ((i / steps) * 360 + start) * (Math.PI / 180)
    const r = 100 * (1 - depth + depth * Math.cos(n * (a - (start * Math.PI) / 180)))
    points.push(`${(120 + r * Math.cos(a)).toFixed(1)},${(120 + r * Math.sin(a)).toFixed(1)}`)
  }
  return `M${points.join('L')}Z`
}

const PAGES: IntroPage[] = [
  { title: 'Welcome to Woodimension', body: 'Your companion for personalised wooden pieces: keychains, bookmarks, coasters and more, cut and engraved to order.', icon: 'brand', shape: wavyShape(9, 0.07), tone: 'forest' },
  { title: 'Explore real wooden products', body: 'Browse the catalogue to see what Woodimension makes, which woods are available and where prices start.', icon: 'store', shape: wavyShape(4, 0.2), tone: 'terra' },
  { title: 'Personalise it in Creative Studio', body: 'Choose the wood, shape, text, font and pattern, and watch your design update live. Designs are saved in this browser.', icon: 'brush', shape: wavyShape(8, 0.12), tone: 'beige' },
  { title: 'Register pieces, unlock badges', body: 'Add the pieces you own with the code on their certificate, and earn badges for creating and exploring. No streaks, no pressure.', icon: 'trophy', shape: wavyShape(12, 0.06), tone: 'forest' },
  { title: 'Make it yours', body: 'Pick light, dark or pure black, reduce motion and the animation style in Settings. You can see this tour again there too.', icon: 'studio', shape: wavyShape(10, 0.1), tone: 'terra' },
]

/** When the staged opening has finished (Next appears at 3 s and takes 0.6 s). */
const INTRO_MS = 3700

/** The wave and the turning shape rest this long after the last touch or key, to save battery. */
const IDLE_MS = 10_000

/** How far a swipe must travel (px) to change page. */
const SWIPE_DISTANCE = 60

export function Tour({ onFinish, staged }: { onFinish: () => void; staged: boolean }) {
  const [page, setPage] = useState(0)
  const [drag, setDrag] = useState(0)
  const [closing, setClosing] = useState(false)
  // First visit only: logo, then the title (1 s), the text and the progress line (2 s) and
  // Next (3 s). Skip is there from the start, and any tap, swipe or key brings the rest in
  // straight away, so nobody has to wait. A replay from Settings starts fully shown.
  const [intro, setIntro] = useState<'staged' | 'hurry' | 'done'>(staged ? 'staged' : 'done')
  const hurry = () => setIntro((v) => (v === 'staged' ? 'hurry' : v))
  useEffect(() => {
    if (intro === 'done') return
    const timer = setTimeout(() => setIntro('done'), intro === 'staged' ? INTRO_MS : 400)
    return () => clearTimeout(timer)
  }, [intro])
  // Like the app: decorative motion pauses 10 s after the last touch or key, and carries on
  // from where it stopped at the next one.
  const [idle, setIdle] = useState(false)
  useEffect(() => {
    let timer = setTimeout(() => setIdle(true), IDLE_MS)
    const wake = () => {
      setIdle(false)
      clearTimeout(timer)
      timer = setTimeout(() => setIdle(true), IDLE_MS)
    }
    window.addEventListener('pointerdown', wake)
    window.addEventListener('keydown', wake)
    return () => {
      clearTimeout(timer)
      window.removeEventListener('pointerdown', wake)
      window.removeEventListener('keydown', wake)
    }
  }, [])
  const dialogRef = useRef<HTMLDivElement>(null)
  const start = useRef<{ x: number; y: number; t: number; dx: number; horizontal: boolean | null } | null>(null)
  const last = page === PAGES.length - 1

  const goTo = (next: number) => setPage(Math.max(0, Math.min(PAGES.length - 1, next)))
  const finish = () => {
    if (closing) return
    setClosing(true)
    // Let the fade-out play (it is instant with reduced motion, so the timer simply ends it).
    setTimeout(onFinish, document.documentElement.classList.contains('reduce-motion') ? 0 : 220)
  }

  // Keep focus inside the tour, and stop the page behind it from scrolling.
  useEffect(() => {
    const previous = document.activeElement as HTMLElement | null
    dialogRef.current?.focus()
    const root = document.documentElement
    root.classList.add('tour-open')
    return () => { root.classList.remove('tour-open'); previous?.focus?.() }
  }, [])

  useEffect(() => {
    const onKey = (e: KeyboardEvent) => {
      hurry()
      if (e.key === 'Escape') finish()
      else if (e.key === 'ArrowRight') goTo(page + 1)
      else if (e.key === 'ArrowLeft') goTo(page - 1)
      else if (e.key === 'Tab') {
        // Simple focus trap: cycle through the tour's own buttons.
        const items = [...(dialogRef.current?.querySelectorAll<HTMLElement>('button:not([disabled]):not([tabindex="-1"])') ?? [])]
        if (!items.length) return
        const i = items.indexOf(document.activeElement as HTMLElement)
        if (e.shiftKey && i <= 0) { e.preventDefault(); items[items.length - 1].focus() }
        else if (!e.shiftKey && i === items.length - 1) { e.preventDefault(); items[0].focus() }
      }
    }
    addEventListener('keydown', onKey)
    return () => removeEventListener('keydown', onKey)
  })

  // Swipe between pages; vertical drags are left to scrolling.
  const onPointerDown = (e: PointerEvent) => { hurry(); if (e.pointerType !== 'mouse') start.current = { x: e.clientX, y: e.clientY, t: performance.now(), dx: 0, horizontal: null } }
  const onPointerMove = (e: PointerEvent) => {
    const s = start.current
    if (!s) return
    const dx = e.clientX - s.x, dy = e.clientY - s.y
    s.dx = dx
    if (s.horizontal === null && Math.hypot(dx, dy) > 8) s.horizontal = Math.abs(dx) > Math.abs(dy)
    if (!s.horizontal) return
    // Resist at the ends, like the app's pager.
    const edge = (page === 0 && dx > 0) || (last && dx < 0)
    setDrag(edge ? dx / 3 : dx)
  }
  // Uses the last position seen while moving: the release position isn't reliable on every browser.
  const onPointerEnd = () => {
    const s = start.current
    start.current = null
    if (!s?.horizontal) { setDrag(0); return }
    const dx = s.dx
    const fast = Math.abs(dx) / Math.max(1, performance.now() - s.t) > 0.5
    if (dx <= -SWIPE_DISTANCE || (fast && dx < -20)) goTo(page + 1)
    else if (dx >= SWIPE_DISTANCE || (fast && dx > 20)) goTo(page - 1)
    setDrag(0)
  }

  const progress = (page + 1) / PAGES.length
  return (
    <div className={`tour${closing ? ' closing' : ''}${idle ? ' idle' : ''}${intro === 'done' ? '' : ` intro-${intro}`}`} onPointerDown={hurry} role="dialog" aria-modal="true" aria-labelledby={`tour-title-${page}`} ref={dialogRef} tabIndex={-1}>
      <div className="tour-top">
        <WavyProgress value={progress} moving={!idle} label={`Step ${page + 1} of ${PAGES.length}`} step={page + 1} steps={PAGES.length} />
        <button className={last ? 'tour-skip hidden' : 'tour-skip'} onClick={finish} disabled={last} tabIndex={last ? -1 : 0}>Skip</button>
      </div>

      <div className="tour-pager" onPointerDown={onPointerDown} onPointerMove={onPointerMove} onPointerUp={onPointerEnd} onPointerCancel={onPointerEnd}>
        <div className={drag ? 'tour-track dragging' : 'tour-track'} style={{ transform: `translateX(calc(${-page * 100}% + ${drag}px))` }}>
          {PAGES.map((p, i) => (
            <section className={i === page ? 'tour-page current' : 'tour-page'} key={p.title} aria-hidden={i !== page} inert={i !== page}>
              <div className={`tour-art tone-${p.tone}`}>
                <svg className="tour-shape" viewBox="0 0 240 240" aria-hidden="true"><path d={p.shape} /></svg>
                {p.icon === 'brand' ? <span className="tour-brand" aria-hidden="true">W</span> : <Icon name={p.icon} className="tour-icon" />}
              </div>
              <h2 id={`tour-title-${i}`}>{p.title}</h2>
              <p>{p.body}</p>
            </section>
          ))}
        </div>
      </div>

      <div className="tour-bottom">
        <button className={page > 0 ? 'button ghost tour-back' : 'button ghost tour-back hidden'} onClick={() => goTo(page - 1)} disabled={page === 0} tabIndex={page === 0 ? -1 : 0}>
          <Icon name="back" />Back
        </button>
        <button className={last ? 'button primary tour-next swap' : 'button primary tour-next'} onClick={() => (last ? finish() : goTo(page + 1))} key={last ? 'start' : 'next'}>
          {last ? <>Get started<Icon name="check" /></> : <>Next<Icon name="forward" /></>}
        </button>
      </div>
      <p className="sr-only" aria-live="polite">Step {page + 1} of {PAGES.length}: {PAGES[page].title}</p>
    </div>
  )
}

/* ---------- Wavy progress line (the app's LinearWavyProgressIndicator) ---------- */

const STROKE = 4
const AMPLITUDE = 3
const WAVELENGTH = 24
/** The wave drifts along at this speed (px per second). */
const WAVE_SPEED = 22
/** Gap between the filled line and the track. */
const GAP = 8
/** Progress slides to the next step over 0.65 s, easing in and out, like the app. */
const SLIDE_MS = 650
const easeInOut = (t: number) => (t < 0.5 ? 4 * t * t * t : 1 - (-2 * t + 2) ** 3 / 2)

/**
 * Drawn in code, so the wave stops exactly where the progress ends and both ends get round
 * caps (clipping a longer wave cut the ends off square). Performance mode draws a flat line;
 * reduced motion keeps the wave still and jumps straight to the new step.
 */
function WavyProgress({ value, moving, label, step, steps }: { value: number; moving: boolean; label: string; step: number; steps: number }) {
  const svgRef = useRef<SVGSVGElement>(null)
  const waveRef = useRef<SVGPathElement>(null)
  const trackRef = useRef<SVGPathElement>(null)
  const target = useRef(value)
  const anim = useRef({ from: value, to: value, start: 0, shown: value })
  // Kept between steps so the wave doesn't jump when the step changes.
  const phaseRef = useRef(0)

  // A new step starts the slide from wherever the line is now.
  if (target.current !== value) {
    target.current = value
    anim.current = { from: anim.current.shown, to: value, start: performance.now(), shown: anim.current.shown }
  }

  useEffect(() => {
    let frame = 0
    let last = performance.now()
    const draw = (now: number) => {
      const svg = svgRef.current, wave = waveRef.current, track = trackRef.current
      if (!svg || !wave || !track) return
      const width = svg.clientWidth
      const reduced = motionReduced()
      const flat = document.documentElement.dataset.performance === 'performance'
      const a = anim.current
      const t = reduced ? 1 : Math.min(1, (now - a.start) / SLIDE_MS)
      a.shown = a.from + (a.to - a.from) * easeInOut(t)
      if (!reduced && !flat && moving) phaseRef.current = (phaseRef.current + ((now - last) / 1000) * WAVE_SPEED) % WAVELENGTH
      const phase = phaseRef.current
      last = now

      const cap = STROKE / 2
      const end = Math.max(cap, a.shown * width - cap)
      const amp = flat ? 0 : AMPLITUDE
      let d = ''
      for (let x = cap; ; x += 2) {
        const px = Math.min(x, end)
        const y = 6 + amp * Math.sin(((px + phase) / WAVELENGTH) * Math.PI * 2)
        d += `${d ? 'L' : 'M'}${px.toFixed(1)} ${y.toFixed(2)}`
        if (px >= end) break
      }
      wave.setAttribute('d', d)
      const trackStart = end + cap + GAP + cap
      track.setAttribute('d', trackStart < width - cap ? `M${trackStart.toFixed(1)} 6L${(width - cap).toFixed(1)} 6` : '')
      // Keep animating while the wave moves or the line is still sliding; at rest, stop drawing.
      if ((!reduced && !flat && moving) || t < 1) frame = requestAnimationFrame(draw)
    }
    frame = requestAnimationFrame(draw)
    const resize = new ResizeObserver(() => { cancelAnimationFrame(frame); frame = requestAnimationFrame(draw) })
    if (svgRef.current) resize.observe(svgRef.current)
    return () => { cancelAnimationFrame(frame); resize.disconnect() }
  }, [value, moving])

  return (
    <div className="tour-progress" role="progressbar" aria-label={label} aria-valuemin={1} aria-valuemax={steps} aria-valuenow={step}>
      <svg ref={svgRef} className="tour-progress-svg" height="12" aria-hidden="true">
        <path ref={trackRef} className="tour-progress-track" />
        <path ref={waveRef} className="tour-progress-wave" />
      </svg>
    </div>
  )
}
