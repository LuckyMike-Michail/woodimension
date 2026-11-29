import { useEffect, useState } from 'react'
import type { AppData, Navigate } from '../App'
import { Icon } from '../components/Icons'
import { OrderProgress } from '../components/OrderProgress'
import { ProductPreview } from '../components/ProductPreview'
import { Empty } from '../components/ui'
import { formatDate, formatDateTime, isConfirmedOrder, ISSUES, priceLabel, STAGES, statusLabel } from '../data/orders'
import { readPref, writePref } from '../storage'
import { allOrders } from './Orders'

/**
 * One order's tracking page, like the app's OrderDetailScreen: its status, the nine-stage
 * progress bar, Woodimension's latest message, the details and the dated timeline.
 */
export function Order({ reference, data, navigate }: { reference?: string; data: AppData; navigate: Navigate }) {
  const order = allOrders(data).find((o) => o.reference === reference)
  // Stages reached since the last visit fill in one by one (remembered per order in this browser).
  const [animateFrom] = useState(() => readPref<Record<string, number>>('seenStages', {})[reference ?? ''] ?? -1)
  useEffect(() => {
    if (!order) return
    const seen = readPref<Record<string, number>>('seenStages', {})
    if (seen[order.reference] !== order.stage) writePref('seenStages', { ...seen, [order.reference]: order.stage })
  }, [order])
  if (!order) {
    return (
      <div className="page">
        <Empty title="Order not found" copy="It may have been withdrawn, or it was made in a different browser.">
          <button className="button primary" onClick={() => navigate('orders')}>Back to My Orders</button>
        </Empty>
      </div>
    )
  }
  const closed = !!order.issue && ISSUES[order.issue].ends
  const details: [string, string][] = [
    ['Order reference', order.reference],
    ['Design reference', order.design.reference || 'Not recorded'],
    ['Material', 'Birch wood'],
    ['Sent', formatDateTime(order.submittedAt)],
    ['Estimated collection', order.estimatedCollection ? formatDate(order.estimatedCollection) : 'Not confirmed yet'],
    ['Price', priceLabel(order.priceCents) ?? 'Confirmed by Woodimension when the design is approved'],
    ['Status', isConfirmedOrder(order) ? 'Confirmed order' : closed ? 'Closed' : 'Request (not an order yet)'],
    ...(order.instructions ? [['Your instructions', order.instructions] as [string, string]] : []),
  ]
  const reached = new Set(order.events.filter((e) => e.stage !== undefined).map((e) => e.stage))
  const upcoming = closed ? [] : STAGES.map((s, i) => ({ s, i })).filter(({ i }) => i > order.stage && !reached.has(i))
  const withdraw = () => {
    if (order.requestId && confirm(`Withdraw the request for ${order.productName}? It’s only kept in this browser.`)) {
      data.withdrawRequest(order.requestId)
      navigate('orders')
    }
  }
  return (
    <div className="page order-page">
      <button className="back-link" onClick={() => navigate('orders')}><span className="round-back" aria-hidden="true"><Icon name="back" /></span>My Orders</button>
      <div className="product-layout">
        <div className="product-hero"><ProductPreview design={order.design} large /></div>
        <div className="product-info">
          <p className="demo-note">{order.sample ? 'Sample order from the Android demo build. It shows how tracking looks; it isn’t a real order.' : 'Your request, kept in this browser as a sample. It isn’t sent to Woodimension, so it stays at the first stage.'}</p>
          <section className="card status-card" aria-labelledby="order-status">
            <span className="eyebrow">{order.productName}</span>
            <h1 id="order-status">{statusLabel(order)}</h1>
            <p>{order.issue ? STAGES[order.stage].label + (closed ? '. This request is closed.' : '. Paused until Woodimension moves it on.') : STAGES[order.stage].description}</p>
            <OrderProgress order={order} animateFrom={animateFrom} />
            <small className="muted-note">Stage {order.stage + 1} of {STAGES.length} · Last updated {formatDateTime(order.updatedAt)}</small>
          </section>
          {order.message && (
            <section className="card message-card" aria-label="Message from Woodimension">
              <strong>Message from Woodimension</strong>
              <p>{order.message}</p>
            </section>
          )}
          <section className="card fact-card" aria-labelledby="order-details">
            <h2 id="order-details">Details</h2>
            <dl className="facts">{details.map(([k, v]) => <div key={k}><dt>{k}</dt><dd>{v}</dd></div>)}</dl>
          </section>
          <section className="card fact-card" aria-labelledby="order-timeline">
            <h2 id="order-timeline">Manufacturing timeline</h2>
            <ol className="order-timeline">
              {order.events.map((e, i) => (
                <li key={i} className={e.issue ? `event issue ${ISSUES[e.issue].ends ? 'ends' : ''}` : 'event done'}>
                  <span className="event-dot" aria-hidden="true" />
                  <div><strong>{e.issue ? ISSUES[e.issue].label : STAGES[e.stage ?? 0].label}</strong><small>{formatDateTime(e.at)}</small>{e.message && <p>{e.message}</p>}</div>
                </li>
              ))}
              {upcoming.map(({ s }) => (
                <li key={s.id} className="event upcoming"><span className="event-dot" aria-hidden="true" /><div><strong>{s.label}</strong><small>Not yet</small></div></li>
              ))}
            </ol>
          </section>
          {order.requestId && <button className="text-link danger" onClick={withdraw}>Withdraw request</button>}
        </div>
      </div>
    </div>
  )
}
