/*
 * Navigation motion, modelled on the Android app (designsystem/theme/Motion.kt):
 * - Switching tabs: the new page slides in from the side of the tab you tapped while the old
 *   page drifts a little the other way and fades out quickly.
 * - Settings is a deeper screen: it slides in over the current page and back out again.
 * - Performance mode: a quick full-width push with no fades.
 * - Reduce motion (in-app or device setting): a short crossfade.
 * The page transitions use the View Transitions API where the browser has it, and a simple
 * slide-in of the new page elsewhere. The CSS for all of this is under "Page transitions".
 */
import type { Route } from './App'

export type NavKind = 'forward' | 'back' | 'deep-in' | 'deep-out' | 'fade'

/** Tab order in the navigation bar; Settings sits "above" the tabs. */
const TAB_ORDER: Route[] = ['home', 'catalogue', 'studio', 'collection', 'orders', 'labs']

/** How deep each screen sits: tabs 0, Settings, product pages, Review & request and order tracking 1, What's new (opened from Settings) 2. */
const depth = (route: Route) => (route === 'whats-new' || route === 'animations' ? 2 : route === 'settings' || route === 'product' || route === 'request' || route === 'order' || route === 'piece' || route === 'badge' ? 1 : 0)

export function navKind(from: Route, to: Route): NavKind {
  if (from === to) return 'fade'
  if (depth(to) > depth(from)) return 'deep-in'
  if (depth(to) < depth(from)) return 'deep-out'
  return TAB_ORDER.indexOf(to) > TAB_ORDER.indexOf(from) ? 'forward' : 'back'
}

export const motionReduced = () =>
  document.documentElement.classList.contains('reduce-motion') || matchMedia('(prefers-reduced-motion: reduce)').matches

type ViewTransitionDocument = Document & { startViewTransition?: (update: () => void) => { finished: Promise<void> } }

/**
 * Runs `update` (which must render the new page synchronously) inside a page transition.
 * The old page is captured where it was on screen, so it can slide away from that spot even
 * though the new page opens scrolled to the top.
 */
export function transitionPage(kind: NavKind, update: () => void) {
  const root = document.documentElement
  const doc = document as ViewTransitionDocument
  root.dataset.nav = kind
  if (!doc.startViewTransition) {
    root.classList.add('page-enter')
    update()
    return
  }
  root.style.setProperty('--vt-scroll', `${Math.round(scrollY)}px`)
  root.classList.add('page-transition')
  const transition = doc.startViewTransition(update)
  transition.finished.finally(() => root.classList.remove('page-transition'))
}

const REVEAL_GROUPS = '.product-grid, .saved-grid, .badge-grid, .labs-grid, .shortcut-grid, .order-list, .passport-list'

/**
 * Content further down the page fades and rises in the first time it scrolls into view
 * (like RevealOnScroll in the app). Whatever is already on screen stays put.
 * Returns a cleanup function.
 */
export function revealOnScroll(main: HTMLElement): () => void {
  if (motionReduced() || document.documentElement.dataset.performance === 'performance' || !('IntersectionObserver' in window)) return () => {}
  const page = main.querySelector('.page')
  if (!page) return () => {}
  const groupItems = REVEAL_GROUPS.split(',').map((s) => `${s.trim()} > *`).join(', ')
  const targets = [
    ...[...page.children].filter((el) => !el.matches(REVEAL_GROUPS) && !el.querySelector(REVEAL_GROUPS)),
    ...page.querySelectorAll(groupItems),
  ].filter((el) => el.getBoundingClientRect().top > innerHeight)
  const observer = new IntersectionObserver((entries) => {
    for (const entry of entries) {
      if (!entry.isIntersecting) continue
      entry.target.classList.remove('reveal-pending')
      entry.target.classList.add('reveal-in')
      observer.unobserve(entry.target)
    }
  }, { rootMargin: '0px 0px -6% 0px' })
  for (const el of targets) { el.classList.add('reveal-pending'); observer.observe(el) }
  return () => {
    observer.disconnect()
    for (const el of targets) el.classList.remove('reveal-pending')
  }
}
