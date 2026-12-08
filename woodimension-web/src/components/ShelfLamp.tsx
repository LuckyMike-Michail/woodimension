import { useEffect, useRef } from 'react'

function random(seed: number) {
  let s = seed
  return () => { s = (s * 16807) % 2147483647; return (s - 1) / 2147483646 }
}

/**
 * Shelf lighting (Settings › Experimental), like the app's: a pendant lamp at the top middle, swaying very slightly,
 * with a warm cone of light falling over the shelves and dust floating slowly through the beam, glinting where the
 * light is strongest. Still with Reduce motion; it stops drawing off screen.
 */
export function ShelfLamp() {
  const ref = useRef<HTMLCanvasElement>(null)
  useEffect(() => {
    const canvas = ref.current
    const ctx = canvas?.getContext('2d')
    if (!canvas || !ctx) return
    const r = random(11)
    const dust = Array.from({ length: 64 }, () => ({ x: r(), y: r(), size: 0.9 + r() * 1.3, speed: 0.15 + r() * 0.35, phase: r() * 6.28 }))
    const still = () => document.documentElement.classList.contains('reduce-motion') || matchMedia('(prefers-reduced-motion: reduce)').matches
    let frame = 0
    let visible = true
    const start = performance.now()
    const observer = new IntersectionObserver(([e]) => { visible = e.isIntersecting; if (visible && !frame) frame = requestAnimationFrame(draw) })
    observer.observe(canvas)
    function draw(now: number) {
      frame = 0
      if (!canvas || !ctx) return
      const dpr = Math.min(2, devicePixelRatio || 1)
      const W = canvas.clientWidth, H = canvas.clientHeight
      if (canvas.width !== Math.round(W * dpr) || canvas.height !== Math.round(H * dpr)) { canvas.width = Math.round(W * dpr); canvas.height = Math.round(H * dpr) }
      ctx.setTransform(dpr, 0, 0, dpr, 0, 0)
      ctx.clearRect(0, 0, W, H)
      const t = still() ? 0 : (now - start) / 1000
      const warm = (a: number) => `rgba(255,227,163,${a})`
      const sway = (Math.sin(t * 0.8) * 1.6 * Math.PI) / 180
      const cord = 30, shadeH = 16, shadeTopW = 12, shadeBottomW = 40
      const top = { x: W / 2 + Math.sin(sway) * cord, y: Math.cos(sway) * cord }
      const mouth = { x: top.x + Math.sin(sway) * shadeH, y: top.y + shadeH }
      const spread = W * 0.48
      // The beam.
      ctx.beginPath()
      ctx.moveTo(mouth.x - shadeBottomW / 2, mouth.y); ctx.lineTo(mouth.x + shadeBottomW / 2, mouth.y)
      ctx.lineTo(mouth.x + spread + Math.sin(sway) * H, H); ctx.lineTo(mouth.x - spread + Math.sin(sway) * H, H); ctx.closePath()
      const v = ctx.createLinearGradient(0, mouth.y, 0, H)
      v.addColorStop(0, warm(0.4)); v.addColorStop(0.5, warm(0.16)); v.addColorStop(1, warm(0.05))
      ctx.fillStyle = v; ctx.fill()
      const pool = ctx.createRadialGradient(mouth.x, H * 0.55, 0, mouth.x, H * 0.55, W * 0.45)
      pool.addColorStop(0, warm(0.22)); pool.addColorStop(1, warm(0))
      ctx.fillStyle = pool; ctx.fillRect(0, 0, W, H)
      // Dust in the beam.
      for (const d of dust) {
        const y = ((d.y + t * d.speed * 0.05) % 1) * (H - mouth.y) + mouth.y
        const depth = (y - mouth.y) / (H - mouth.y)
        const half = shadeBottomW / 2 + (spread - shadeBottomW / 2) * depth
        const centre = mouth.x + Math.sin(sway) * (y - mouth.y)
        const x = centre + (d.x * 2 - 1) * half * 0.95 + Math.sin(t * 0.6 + d.phase) * 6
        const across = 1 - Math.abs(x - centre) / half
        if (across <= 0) continue
        const glint = 0.55 + 0.45 * Math.sin(t * 1.7 + d.phase * 3)
        const a = Math.min(1, (Math.min(across, 0.6) / 0.6) * (1 - depth * 0.5) * glint)
        ctx.fillStyle = warm(a * 0.35); ctx.beginPath(); ctx.arc(x, y, d.size * 3, 0, 7); ctx.fill()
        ctx.fillStyle = `rgba(138,106,58,${a * 0.35})`; ctx.beginPath(); ctx.arc(x, y, d.size * 1.25, 0, 7); ctx.fill()
        ctx.fillStyle = `rgba(255,251,240,${a})`; ctx.beginPath(); ctx.arc(x, y, d.size, 0, 7); ctx.fill()
      }
      // Cord, glow, shade and bulb.
      ctx.strokeStyle = '#2B2B2B'; ctx.lineWidth = 1.6; ctx.beginPath(); ctx.moveTo(W / 2, 0); ctx.lineTo(top.x, top.y); ctx.stroke()
      const glow = ctx.createRadialGradient(mouth.x, mouth.y, 0, mouth.x, mouth.y, 22)
      glow.addColorStop(0, warm(0.7)); glow.addColorStop(1, warm(0))
      ctx.fillStyle = glow; ctx.beginPath(); ctx.arc(mouth.x, mouth.y, 22, 0, 7); ctx.fill()
      ctx.beginPath()
      ctx.moveTo(top.x - shadeTopW / 2, top.y); ctx.lineTo(top.x + shadeTopW / 2, top.y)
      ctx.lineTo(mouth.x + shadeBottomW / 2, mouth.y); ctx.lineTo(mouth.x - shadeBottomW / 2, mouth.y); ctx.closePath()
      const s = ctx.createLinearGradient(0, top.y, 0, mouth.y); s.addColorStop(0, '#3E4A3D'); s.addColorStop(1, '#26302A')
      ctx.fillStyle = s; ctx.fill()
      ctx.fillStyle = '#B08D57'; ctx.fillRect(top.x - shadeTopW / 2 - 1, top.y - 2, shadeTopW + 2, 3)
      ctx.fillStyle = '#FFF4D6'; ctx.beginPath(); ctx.ellipse(mouth.x, mouth.y, 7, 4, 0, 0, 7); ctx.fill()
      if (!still() && visible) frame = requestAnimationFrame(draw)
    }
    frame = requestAnimationFrame(draw)
    return () => { cancelAnimationFrame(frame); observer.disconnect() }
  }, [])
  return <canvas ref={ref} className="shelf-lamp" aria-hidden="true" />
}
