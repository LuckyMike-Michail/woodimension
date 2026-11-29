import type { BadgeTone } from '../data/badges'
import { Icon } from './Icons'
import { wavyShape } from './shapes'

/** A badge's shape in its tone, with a check when unlocked (dimmed when not). */
export function BadgeArt({ shape, tone, unlocked, large = false }: { shape: [number, number]; tone: BadgeTone; unlocked: boolean; large?: boolean }) {
  return (
    <span className={`badge-art badge-${tone}${unlocked ? ' unlocked' : ''}${large ? ' large' : ''}`} aria-hidden="true">
      <svg viewBox="0 0 240 240"><path d={wavyShape(shape[0], shape[1])} /></svg>
      <span className="badge-mark">{unlocked ? <Icon name="check" /> : <Icon name="trophy" />}</span>
    </span>
  )
}
