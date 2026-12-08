import { useEffect, useRef } from 'react'

/** How the sky and the cottage look at one time of day (FestiveScene.kt's SkyState in the app). */
export interface SkyState {
  top: string; bottom: string
  /** 0 (none) to 1 (all the stars). */
  stars: number
  /** The cottage's windows, 0 (off) to 1 (lit). */
  windows: number
  /** The chimney's smoke, 0 to 1. */
  smoke: number
  /** How brightly the snow is lit, 0 (night) to 1 (day). */
  light: number
  /** The sun's centre as a fraction of the banner's height, or null when it isn't in the picture. */
  sunY: number | null
  /** Dark words on a bright sky. */
  darkText: boolean
}

type Rgb = [number, number, number]
const hex = (h: string): Rgb => [parseInt(h.slice(1, 3), 16), parseInt(h.slice(3, 5), 16), parseInt(h.slice(5, 7), 16)]
const mixRgb = (a: Rgb, b: Rgb, f: number): Rgb => [a[0] + (b[0] - a[0]) * f, a[1] + (b[1] - a[1]) * f, a[2] + (b[2] - a[2]) * f]
const css = (c: Rgb, alpha = 1) => `rgba(${c[0] | 0}, ${c[1] | 0}, ${c[2] | 0}, ${alpha})`
const luminance = (c: Rgb) => {
  const ch = (v: number) => { const s = v / 255; return s <= 0.03928 ? s / 12.92 : ((s + 0.055) / 1.055) ** 2.4 }
  return 0.2126 * ch(c[0]) + 0.7152 * ch(c[1]) + 0.0722 * ch(c[2])
}

/** Night until dawn, sunrise at about 7, a bright day sky (no sun) from about 9, sunset at about 4 to 5, darkest night from 6. */
const KEYS: [number, string, string, number, number, number, number][] = [
  // hour, sky top, sky bottom, stars, windows, smoke, light
  [0, '#0A1832', '#1F3B68', 1, 1, 1, 0.15],
  [5.6, '#0A1832', '#1F3B68', 1, 1, 1, 0.15],
  [6.5, '#263769', '#B9707A', 0.35, 0.8, 1, 0.35],
  [7.2, '#4F6FAA', '#F7B267', 0, 0.4, 0.6, 0.65],
  [8.3, '#5F98D6', '#D9ECF8', 0, 0, 0.2, 0.9],
  [9.5, '#3F87D6', '#BFE2F7', 0, 0, 0, 1],
  [15.2, '#3F87D6', '#BFE2F7', 0, 0, 0, 1],
  [16.2, '#5068A8', '#F4A261', 0, 0.3, 0.5, 0.7],
  [17.0, '#2E2F66', '#D9675B', 0.2, 0.8, 1, 0.45],
  [17.6, '#16204A', '#5A3E6E', 0.6, 1, 1, 0.25],
  [18.0, '#0A1832', '#1F3B68', 1, 1, 1, 0.15],
  [24, '#0A1832', '#1F3B68', 1, 1, 1, 0.15],
]

export function skyAt(hourOfDay: number): SkyState {
  const h = ((hourOfDay % 24) + 24) % 24
  let i = 0
  while (i < KEYS.length - 2 && KEYS[i + 1][0] <= h) i++
  const a = KEYS[i]
  const b = KEYS[i + 1]
  const f = Math.min(1, Math.max(0, (h - a[0]) / (b[0] - a[0])))
  const mix = (x: number, y: number) => x + (y - x) * f
  const top = mixRgb(hex(a[1]), hex(b[1]), f)
  const bottom = mixRgb(hex(a[2]), hex(b[2]), f)
  // The sun comes up from behind the hill between 6:30 and 8:30, and goes down behind it between 15:30 and 17:30.
  const sunY = h >= 6.5 && h <= 8.5 ? 0.84 - (0.9 * (h - 6.5)) / 2 : h >= 15.5 && h <= 17.5 ? -0.06 + (0.9 * (h - 15.5)) / 2 : null
  return {
    top: css(top), bottom: css(bottom), stars: mix(a[3], b[3]), windows: mix(a[4], b[4]), smoke: mix(a[5], b[5]), light: mix(a[6], b[6]), sunY,
    darkText: luminance(mixRgb(top, bottom, 0.45)) > 0.33,
  }
}

const BULBS = ['#FF3B3B', '#FFD43B', '#3BD16F', '#3B8BFF']

function random(seed: number) {
  let s = seed
  return () => { s = (s * 16807) % 2147483647; return (s - 1) / 2147483646 }
}

/**
 * Christmas behind the banner's words at `hour` of the day (the app's FestiveScene): sky, stars, the sun at sunrise and
 * sunset, a snowy hill with tyre tracks up to a cottage (lit windows and smoke in the evening and at night), a snowman,
 * falling snow, and a string of red, yellow, green and blue lights on a black cable, switching between four patterns.
 * A still picture with Reduce motion; it stops drawing when it's off screen.
 */
export function FestiveScene({ hour }: { hour: number }) {
  const canvasRef = useRef<HTMLCanvasElement>(null)
  const hourRef = useRef(hour)
  hourRef.current = hour
  useEffect(() => {
    const canvas = canvasRef.current
    if (!canvas) return
    const ctx = canvas.getContext('2d')
    if (!ctx) return
    const reduced = () => document.documentElement.classList.contains('reduce-motion') || matchMedia('(prefers-reduced-motion: reduce)').matches
    const r = random(7)
    const flakes = Array.from({ length: 46 }, () => ({ x: r(), y: r(), size: 0.6 + r() * 1.6, speed: 0.25 + r() * 0.5, phase: r() * 6.28 }))
    let frame = 0
    let visible = true
    const start = performance.now()
    const observer = new IntersectionObserver(([e]) => { visible = e.isIntersecting; if (visible && !frame) frame = requestAnimationFrame(draw) })
    observer.observe(canvas)
    function draw(now: number) {
      frame = 0
      if (!canvas || !ctx) return
      const dpr = Math.min(2, devicePixelRatio || 1)
      const W = canvas.clientWidth
      const H = canvas.clientHeight
      if (canvas.width !== Math.round(W * dpr) || canvas.height !== Math.round(H * dpr)) { canvas.width = Math.round(W * dpr); canvas.height = Math.round(H * dpr) }
      ctx.setTransform(dpr, 0, 0, dpr, 0, 0)
      const still = reduced()
      const t = still ? 2.6 : (now - start) / 1000
      paint(ctx, W, H, t, skyAt(hourRef.current), flakes)
      if (!still && visible) frame = requestAnimationFrame(draw)
    }
    frame = requestAnimationFrame(draw)
    return () => { cancelAnimationFrame(frame); observer.disconnect() }
  }, [])
  return <canvas ref={canvasRef} className="festive-scene" aria-hidden="true" />
}

type Flake = { x: number; y: number; size: number; speed: number; phase: number }

function paint(ctx: CanvasRenderingContext2D, W: number, H: number, t: number, sky: SkyState, flakes: Flake[]) {
  const g = ctx.createLinearGradient(0, 0, 0, H)
  g.addColorStop(0, sky.top); g.addColorStop(1, sky.bottom)
  ctx.fillStyle = g; ctx.fillRect(0, 0, W, H)

  // Stars.
  if (sky.stars > 0.02) {
    const r = random(3)
    for (let k = 0; k < 22; k++) {
      const x = W * (0.4 + r() * 0.6), y = H * (0.12 + r() * 0.38), a = 0.35 + r() * 0.5, size = 0.7 + r() * 0.6
      const tw = 0.75 + 0.25 * Math.sin(t * (1.5 + (k % 3)) + k)
      ctx.fillStyle = `rgba(255,255,255,${a * sky.stars * tw})`
      ctx.beginPath(); ctx.arc(x, y, size, 0, 7); ctx.fill()
    }
  }
  // The sun, rising or setting behind the hill.
  if (sky.sunY !== null) {
    const cx = W * 0.6, cy = H * sky.sunY, rr = 15
    const glow = ctx.createRadialGradient(cx, cy, 0, cx, cy, rr * 4)
    glow.addColorStop(0, 'rgba(255,210,122,.53)'); glow.addColorStop(1, 'rgba(255,210,122,0)')
    ctx.fillStyle = glow; ctx.beginPath(); ctx.arc(cx, cy, rr * 4, 0, 7); ctx.fill()
    ctx.fillStyle = '#FFE08A'; ctx.beginPath(); ctx.arc(cx, cy, rr, 0, 7); ctx.fill()
    ctx.fillStyle = '#FFF3C4'; ctx.beginPath(); ctx.arc(cx, cy, rr * 0.7, 0, 7); ctx.fill()
  }

  const backY = (x: number) => { const d = (x / W - 0.78) / 0.27; return H * (0.9 - 0.33 * Math.exp(-d * d)) }
  const frontY = (x: number) => { const d = (x / W - 0.93) / 0.22; return H * (1 - 0.15 * Math.exp(-d * d)) }
  const skyBottom = sky.bottom.match(/[\d.]+/g)!.map(Number).slice(0, 3) as Rgb
  const snowLight = mixRgb(mixRgb(hex('#B4C4DC'), hex('#FFFFFF'), sky.light), skyBottom, 0.12)
  const snowShade = mixRgb(mixRgb(hex('#8FA4C2'), hex('#E2EBF6'), sky.light), skyBottom, 0.12)
  const snowFill = () => { const s = ctx.createLinearGradient(0, H * 0.55, 0, H); s.addColorStop(0, css(snowLight)); s.addColorStop(1, css(snowShade)); return s }
  const hill = (y: (x: number) => number, from = 0) => {
    ctx.beginPath(); ctx.moveTo(from, y(from))
    for (let x = from; x <= W; x += W / 60) ctx.lineTo(x, y(x))
    ctx.lineTo(W, y(W)); ctx.lineTo(W, H); ctx.lineTo(from, H); ctx.closePath()
  }
  hill(backY); ctx.fillStyle = snowFill(); ctx.fill()

  // Tyre tracks on the snow, up to the cottage door.
  const doorX = W * 0.78, startX = W * 0.3
  const point = (u: number) => {
    const x = startX + (doorX - startX) * u - W * 0.07 * Math.sin(u * Math.PI)
    const surface = backY(x)
    return [x, surface + (1 - u) ** 2 * (H - surface) * 0.92 + (1 - u)] as const
  }
  ctx.strokeStyle = css(mixRgb(snowShade, hex('#5E6F88'), 0.45)); ctx.lineCap = 'round'
  const steps = 36
  for (let i = 0; i < steps - 1; i += 2) {
    const u0 = i / steps, u1 = (i + 1) / steps
    const [x0, y0] = point(u0), [x1, y1] = point(u1)
    const gap = (1 - u0 * 0.88) * 8
    ctx.lineWidth = (1 - u0 * 0.75) * 2.2
    for (const s of [-1, 1]) { ctx.beginPath(); ctx.moveTo(x0 + s * gap, y0); ctx.lineTo(x1 + s * gap * (1 - 0.88 / steps), y1); ctx.stroke() }
  }

  // The cottage, sitting in the snow on the hilltop.
  {
    const cx = W * 0.78, bodyW = 46, bodyH = 28, left = cx - bodyW / 2
    const base = Math.max(backY(left), backY(left + bodyW)) + 3, top = base - bodyH
    const dim = 1 - 0.35 * (1 - sky.light)
    const shade = (h: string) => css(hex(h).map((v) => v * dim) as Rgb)
    const chimneyX = cx + bodyW * 0.22, chimneyTop = top - 22
    ctx.fillStyle = '#7A3E2B'; ctx.fillRect(chimneyX, chimneyTop, 7, 16)
    ctx.fillStyle = '#fff'; ctx.fillRect(chimneyX - 1, chimneyTop - 2, 9, 3)
    if (sky.smoke > 0.02) for (let k = 0; k < 5; k++) {
      const p = (t * 0.28 + k / 5) % 1
      ctx.fillStyle = `rgba(207,216,227,${0.6 * (1 - p) * sky.smoke})`
      ctx.beginPath(); ctx.arc(chimneyX + 3.5 + Math.sin(p * 7 + k) * 3 + p * 12, chimneyTop - 4 - p * 38, 3 + p * 7, 0, 7); ctx.fill()
    }
    ctx.fillStyle = shade('#9C5A3C'); ctx.fillRect(left, top, bodyW, bodyH)
    ctx.fillStyle = shade('#5B2E22'); ctx.beginPath(); ctx.moveTo(left - 6, top + 2); ctx.lineTo(cx, top - 20); ctx.lineTo(left + bodyW + 6, top + 2); ctx.closePath(); ctx.fill()
    ctx.fillStyle = css(snowLight)
    ctx.beginPath(); ctx.moveTo(left - 7, top + 2); ctx.lineTo(cx, top - 22); ctx.lineTo(left + bodyW + 7, top + 2); ctx.lineTo(left + bodyW + 3, top - 1); ctx.lineTo(cx, top - 16); ctx.lineTo(left - 3, top - 1); ctx.closePath(); ctx.fill()
    ctx.fillStyle = shade('#4A2418'); ctx.fillRect(cx - 4.5, base - 19, 9, 16)
    ;[left + 5, left + bodyW - 15].forEach((wx, k) => {
      const flicker = Math.min(1, Math.max(0, (0.88 + 0.08 * Math.sin(t * 6 + k * 2.1) + 0.04 * Math.sin(t * 13 + k)) * sky.windows))
      if (flicker > 0.05) {
        const gc = ctx.createRadialGradient(wx + 5, top + 12, 0, wx + 5, top + 12, 16)
        gc.addColorStop(0, `rgba(255,194,74,${0.45 * flicker})`); gc.addColorStop(1, 'rgba(255,194,74,0)')
        ctx.fillStyle = gc; ctx.beginPath(); ctx.arc(wx + 5, top + 12, 16, 0, 7); ctx.fill()
      }
      ctx.fillStyle = css(mixRgb(hex('#6E8BAE'), hex('#FFD36B'), flicker)); ctx.fillRect(wx, top + 7, 10, 10)
      ctx.strokeStyle = '#7A3E2B'; ctx.lineWidth = 1
      ctx.beginPath(); ctx.moveTo(wx + 5, top + 7); ctx.lineTo(wx + 5, top + 17); ctx.moveTo(wx, top + 12); ctx.lineTo(wx + 10, top + 12); ctx.stroke()
    })
    // Snow banked against the walls, following the hill.
    const from = left - 8, to = left + bodyW + 8
    ctx.beginPath(); ctx.moveTo(from, backY(from))
    for (let x = from; x <= to; x += 2) { const e = Math.sin(((x - from) / (to - from)) * Math.PI); ctx.lineTo(x, Math.min(backY(x), base - 3 * e)) }
    ctx.lineTo(to, base + 12); ctx.lineTo(from, base + 12); ctx.closePath(); ctx.fillStyle = snowFill(); ctx.fill()
  }

  hill(frontY, W * 0.55)
  { const s = ctx.createLinearGradient(0, H * 0.8, 0, H); s.addColorStop(0, css(mixRgb(snowLight, [255, 255, 255], 0.3))); s.addColorStop(1, css(snowLight)); ctx.fillStyle = s; ctx.fill() }

  // The snowman: twig arms, three balls, a red scarf, three buttons, eyes, a coal smile and a carrot nose.
  {
    const cx = W * 0.91, ground = frontY(cx) + 4
    const snow = css(mixRgb(snowLight, [255, 255, 255], 0.5)), shade = css(snowShade)
    const bR = 15, mR = 11, hR = 8
    const bY = ground - bR, mY = bY - bR - mR + 4, hY = mY - mR - hR + 3
    ctx.strokeStyle = '#6B4226'; ctx.lineCap = 'round'
    const line = (x0: number, y0: number, x1: number, y1: number, w: number) => { ctx.lineWidth = w; ctx.beginPath(); ctx.moveTo(x0, y0); ctx.lineTo(x1, y1); ctx.stroke() }
    line(cx - mR + 2, mY, cx - mR - 14, mY - 9, 1.8); line(cx - mR - 8, mY - 5, cx - mR - 11, mY - 1, 1.4); line(cx - mR - 14, mY - 9, cx - mR - 17, mY - 12, 1.2)
    line(cx + mR - 2, mY, cx + mR + 13, mY - 11, 1.8); line(cx + mR + 7, mY - 6, cx + mR + 9, mY - 11, 1.4)
    for (const [y, rr] of [[bY, bR], [mY, mR], [hY, hR]]) {
      ctx.fillStyle = shade; ctx.beginPath(); ctx.arc(cx, y, rr, 0, 7); ctx.fill()
      ctx.fillStyle = snow; ctx.beginPath(); ctx.arc(cx - rr * 0.08, y - rr * 0.06, rr * 0.92, 0, 7); ctx.fill()
    }
    ctx.strokeStyle = '#E53935'; line(cx - hR * 0.9, hY + hR - 1, cx + hR * 0.9, hY + hR - 1, 3); line(cx + hR * 0.5, hY + hR, cx + hR * 0.8, hY + hR + 7, 2.6)
    ctx.fillStyle = '#263238'
    for (let k = 0; k < 3; k++) { ctx.beginPath(); ctx.arc(cx, mY - 5 + k * 5, 1.5, 0, 7); ctx.fill() }
    for (const ex of [-3, 3]) { ctx.beginPath(); ctx.arc(cx + ex, hY - 2, 1.3, 0, 7); ctx.fill() }
    for (let k = 0; k < 5; k++) { const a = (k - 2) * 0.32; ctx.beginPath(); ctx.arc(cx + Math.sin(a) * 4, hY + 3.4 - Math.abs(a) * 2.2, 0.8, 0, 7); ctx.fill() }
    ctx.fillStyle = '#FF8A1F'; ctx.beginPath(); ctx.moveTo(cx, hY - 0.6); ctx.lineTo(cx + 10, hY + 1.2); ctx.lineTo(cx, hY + 1.8); ctx.closePath(); ctx.fill()
  }

  // Falling snow.
  ctx.fillStyle = 'rgba(255,255,255,.85)'
  const fh = H + 8
  for (const f of flakes) {
    const y = ((f.y * fh + t * f.speed * 40) % fh) - 4
    const x = f.x * W + Math.sin(t * 0.9 + f.phase) * 6
    ctx.beginPath(); ctx.arc(x, y, f.size, 0, 7); ctx.fill()
  }

  // The lights: a black cable in three loops, bulbs in turn red, yellow, green and blue, switching patterns every 6 s.
  {
    const loops = 3, sag = 12, top = 4
    const wireY = (x: number) => top + sag * Math.sin(((x / W) * loops % 1) * Math.PI)
    ctx.beginPath(); ctx.moveTo(0, wireY(0))
    for (let x = 0; x <= W; x += W / 120) ctx.lineTo(x, wireY(x))
    ctx.strokeStyle = '#0B0B0B'; ctx.lineWidth = 2.2; ctx.stroke()
    ctx.strokeStyle = `rgba(255,255,255,${sky.darkText ? 0.18 : 0.32})`; ctx.lineWidth = 0.7; ctx.stroke()
    const count = Math.max(8, Math.floor(W / 22))
    const pattern = Math.floor(t / 6) % 4
    for (let i = 0; i < count; i++) {
      const x = ((i + 0.5) * W) / count, socket = wireY(x), y = socket + 6.5, ci = i % 4
      let b = pattern === 0 ? ((i + Math.floor(t * 5)) % 4 === 0 ? 1 : 0.25)
        : pattern === 1 ? (ci === Math.floor(t * 1.4) % 4 ? 1 : 0.25)
        : pattern === 2 ? 0.55 + 0.45 * Math.sin(t * 3.2 + i * 1.7 + ci)
        : (i % 2 === Math.floor(t * 2) % 2 ? 1 : 0.25)
      b = Math.min(1, Math.max(0.2, b))
      const c = hex(BULBS[ci])
      ctx.fillStyle = '#0B0B0B'; ctx.fillRect(x - 1.8, socket - 0.5, 3.6, 3.6)
      if (b > 0.5) {
        const gl = ctx.createRadialGradient(x, y, 0, x, y, 11)
        gl.addColorStop(0, css(c, 0.55 * b)); gl.addColorStop(1, css(c, 0))
        ctx.fillStyle = gl; ctx.beginPath(); ctx.arc(x, y, 11, 0, 7); ctx.fill()
      }
      ctx.fillStyle = css(c, 0.35 + 0.65 * b); ctx.beginPath(); ctx.ellipse(x, y + 0.5, 3, 4, 0, 0, 7); ctx.fill()
      ctx.fillStyle = `rgba(255,255,255,${0.55 * b})`; ctx.beginPath(); ctx.arc(x - 1, y - 1.2, 1.1, 0, 7); ctx.fill()
    }
  }
}
