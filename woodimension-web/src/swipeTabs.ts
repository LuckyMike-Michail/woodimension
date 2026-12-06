/**
 * Swipe between tabs (Settings › Buttons and navigation), like the Android app: a sideways swipe on a tab's page
 * moves to the neighbouring tab in the chosen page transition. The page follows the finger (halfway is half the
 * animation) and only changes when you let go: past halfway or with a flick it finishes, otherwise it springs back.
 */
import type { PageTransitionId } from './appearance'

export interface Look { transform: string; opacity: number; origin: string; radius: string }

/**
 * How a page looks part-way through a swipe. [e] runs from -1 (the next tab, not in yet) through 0 (showing) to 1
 * (the old tab, gone); [dir] is 1 towards the tab on the right. Pages move with the finger.
 */
export function swipeLook(style: PageTransitionId, e: number, dir: number, cy?: number): Look {
  // Pages can be much taller than the window: scale and tilt around the middle of what's on screen ([cy], in the
  // page's own pixels), not the middle of the whole page.
  const centre = cy === undefined ? '50% 50%' : `50% ${Math.round(cy)}px`
  const below = cy === undefined ? '50% 140%' : `50% ${Math.round(cy + innerHeight * 0.9)}px`
  const entering = e < 0
  const p = -e
  const q = e
  const fade = (x: number) => Math.min(1, Math.max(0, x))
  const look: Look = { transform: 'none', opacity: 1, origin: centre, radius: '0' }
  switch (style) {
    case 'slide': look.transform = `translateX(${(entering ? dir * p : -dir * q) * 100}%)`; break
    case 'fade': look.opacity = entering ? fade(1 - p) : fade(1 - q); break
    case 'zoom':
      if (entering) { look.transform = `scale(${1 - 0.12 * p})`; look.opacity = fade(1 - p) }
      else { look.transform = `scale(${1 + 0.06 * q})`; look.opacity = fade(1 - q * 1.3) }
      break
    case 'cardswipe':
      if (entering) { look.transform = `scale(${1 - 0.06 * p})`; look.opacity = fade(1 - 0.5 * p) }
      else { look.origin = below; look.transform = `translateX(${-dir * 115 * q}%) rotate(${-dir * 14 * q}deg)` }
      break
    case 'depth':
      if (entering) look.transform = `translateX(${dir * 100 * p}%)`
      else { look.transform = `scale(${1 - 0.1 * q})`; look.opacity = fade(1 - 0.6 * q) }
      break
    case 'expand':
      if (entering) { look.transform = `scale(${Math.max(0.05, 1 - 0.85 * p)})`; look.opacity = fade((1 - p) * 2); look.radius = `${Math.round(40 * p)}px` }
      else { look.transform = `scale(${1 - 0.08 * q})`; look.opacity = fade(1 - 0.7 * q) }
      break
    case 'living':
      if (entering) { look.transform = `translateY(${-12 * p}%)`; look.opacity = fade(1 - p * 1.5) }
      else look.opacity = fade(1 - q * 1.6)
      break
  }
  return look
}

export function applyLook(el: HTMLElement | null, look: Look | null) {
  if (!el) return
  el.style.transform = look ? look.transform : ''
  el.style.opacity = look ? String(look.opacity) : ''
  el.style.transformOrigin = look ? look.origin : ''
  el.style.borderRadius = look ? look.radius : ''
}

/** True when the touch started on something that has its own sideways swipe (a scrolling row, a slider, the Studio preview). */
export function ownsSideways(target: EventTarget | null, stop: Element): boolean {
  for (let el = target as Element | null; el && el !== stop; el = el.parentElement) {
    if (el.matches('input, textarea, select, [data-no-swipe], .studio-preview-panel, .preview-large svg')) return true
    const style = getComputedStyle(el)
    if ((style.overflowX === 'auto' || style.overflowX === 'scroll') && el.scrollWidth > el.clientWidth + 1) return true
  }
  return false
}

/** Runs a spring from [from] to [to], calling [frame] each frame; resolves when it settles. */
export function springTo(from: number, to: number, velocity: number, frame: (x: number) => void, stiffness = 320, damping = 0.86): Promise<void> {
  return new Promise((resolve) => {
    let x = from
    let v = velocity
    let last = performance.now()
    let still = 0
    const step = (now: number) => {
      const dt = Math.min(0.033, Math.max(0.001, (now - last) / 1000))
      last = now
      const c = 2 * damping * Math.sqrt(stiffness)
      v += (-stiffness * (x - to) - c * v) * dt
      x += v * dt
      frame(x)
      still = Math.abs(x - to) < 0.002 && Math.abs(v) < 0.02 ? still + 1 : 0
      if (still >= 3) { frame(to); resolve() } else requestAnimationFrame(step)
    }
    requestAnimationFrame(step)
  })
}
