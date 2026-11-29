import { collectionProgress } from './collection'
import type { Design } from './design'
import type { Passport } from './passport'

/** The twelve badges of the Android app (data/model/Achievements.kt), with what the web can track. */
export type BadgeTone = 'terracotta' | 'beige' | 'forest' | 'wood' | 'spruce' | 'birch'
export type BadgeState = 'unlocked' | 'locked' | 'android' | 'service' | 'awarded'
export interface Badge { id: string; title: string; description: string; hint: string; target: number; shape: [number, number]; tone: BadgeTone; category: string }

export const BADGES: Badge[] = [
  { id: 'first-creation', title: 'First Creation', description: 'Register your first product.', hint: 'Enter the code from a printed certificate in My pieces.', target: 1, shape: [9, 0.08], tone: 'terracotta', category: 'Ownership' },
  { id: 'creative-mind', title: 'Creative Mind', description: 'Save your first design.', hint: 'Save any design in Creative Studio.', target: 1, shape: [12, 0.06], tone: 'beige', category: 'Creativity' },
  { id: 'wood-explorer', title: 'Wood Explorer', description: 'Explore the Wood Library.', hint: 'Read about three different woods in the Android app’s Discover.', target: 3, shape: [4, 0.16], tone: 'forest', category: 'Learning' },
  { id: 'designer', title: 'Designer', description: 'Complete a customised product design.', hint: 'Save a design with your own engraving.', target: 1, shape: [5, 0.14], tone: 'wood', category: 'Creativity' },
  { id: 'wood-guardian', title: 'Wood Guardian', description: 'Complete a wood care guide.', hint: 'Tick off every step of any care guide in the Android app.', target: 1, shape: [6, 0.05], tone: 'spruce', category: 'Learning' },
  { id: 'curator', title: 'Curator', description: 'Organise your virtual collection.', hint: 'Place three pieces on your display shelf or mark them as favourites.', target: 3, shape: [10, 0.1], tone: 'birch', category: 'Collecting' },
  { id: 'concept-to-reality', title: 'From Concept to Reality', description: 'Complete your first manufacturing order.', hint: 'Collect a piece made from a design you sent from Creative Studio. This needs Woodimension’s ordering service.', target: 1, shape: [5, 0.14], tone: 'terracotta', category: 'Creativity' },
  { id: 'material-explorer', title: 'Material Explorer', description: 'Own pieces made from different woods.', hint: 'Register products made from two different woods. The wood comes from a verified certificate, so this needs Woodimension’s service.', target: 2, shape: [4, 0.16], tone: 'spruce', category: 'Ownership' },
  { id: 'personal-touch', title: 'Personal Touch', description: 'Register a personalised product.', hint: 'Register a product whose certificate lists its personalisation. This needs Woodimension’s service.', target: 1, shape: [12, 0.06], tone: 'wood', category: 'Ownership' },
  { id: 'collection-complete', title: 'Collection Complete', description: 'Complete an official Woodimension collection.', hint: 'Register one of each product in a collection, shown in My pieces.', target: 1, shape: [10, 0.1], tone: 'forest', category: 'Collecting' },
  { id: 'early-explorer', title: 'Early Explorer', description: 'Take part in an authorised beta programme.', hint: 'Awarded by Woodimension to members of an official beta programme, once accounts are available.', target: 1, shape: [9, 0.08], tone: 'birch', category: 'Community' },
  { id: 'wood-care-expert', title: 'Wood Care Expert', description: 'Complete every wood care guide.', hint: 'Tick off every step of all the care guides in the Android app’s Discover.', target: 1, shape: [6, 0.05], tone: 'beige', category: 'Learning' },
]

export interface BadgeContext { designs: Design[]; passports: Passport[]; shelf: Record<string, number> }

/** Where a badge stands in this browser: progress towards its target and why it can't move. */
export function badgeStatus(badge: Badge, ctx: BadgeContext): { state: BadgeState; progress: number } {
  const count = (n: number) => ({ state: (n >= badge.target ? 'unlocked' : 'locked') as BadgeState, progress: Math.min(n, badge.target) })
  switch (badge.id) {
    case 'first-creation': return count(ctx.passports.length)
    case 'creative-mind': return count(ctx.designs.length)
    case 'designer': return count(ctx.designs.some((d) => d.text.trim()) ? 1 : 0)
    // Each piece counts once, whether it's on the shelf, a favourite or both.
    case 'curator': return count(ctx.passports.filter((p) => p.favourite || ctx.shelf[p.code] !== undefined).length)
    case 'collection-complete': return count(collectionProgress(ctx.passports).some((c) => c.complete) ? 1 : 0)
    case 'wood-explorer': case 'wood-guardian': case 'wood-care-expert': return { state: 'android', progress: 0 }
    case 'early-explorer': return { state: 'awarded', progress: 0 }
    default: return { state: 'service', progress: 0 }
  }
}

export const STATE_LABEL: Record<BadgeState, string> = {
  unlocked: 'Unlocked in this browser',
  locked: 'Not unlocked yet',
  android: 'Available in the Android app',
  service: 'Needs Woodimension’s service',
  awarded: 'Awarded by Woodimension',
}
