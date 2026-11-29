import type { CSSProperties } from 'react'
import { ISSUES, STAGES, type OrderView } from '../data/orders'

/**
 * The segmented progress bar across the nine stages (SegmentedOrderProgress in the app).
 * Stages reached since [animateFrom] fill in one after another, the first time you see them.
 * A paused order (changes requested, delayed) marks its current stage; a closed one dims.
 */
export function OrderProgress({ order, animateFrom = order.stage, compact = false }: { order: OrderView; animateFrom?: number; compact?: boolean }) {
  const closed = !!order.issue && ISSUES[order.issue].ends
  const paused = !!order.issue && !closed
  return (
    <div className={`order-progress${compact ? ' compact' : ''}${closed ? ' closed' : ''}`} role="img"
      aria-label={`Stage ${order.stage + 1} of ${STAGES.length}: ${STAGES[order.stage].label}${order.issue ? `, ${ISSUES[order.issue].label.toLowerCase()}` : ''}`}>
      {STAGES.map((s, i) => {
        const done = i <= order.stage
        const fresh = done && i > animateFrom
        const cls = ['segment', done && 'done', i === order.stage && 'current', i === order.stage && paused && 'paused', fresh && 'fresh'].filter(Boolean).join(' ')
        return <span key={s.id} className={cls} style={fresh ? ({ '--n': i - animateFrom - 1 } as CSSProperties) : undefined} />
      })}
    </div>
  )
}
