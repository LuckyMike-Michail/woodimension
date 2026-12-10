import { useEffect, useState } from 'react'
import type { AppData, Navigate } from '../App'
import { Icon } from '../components/Icons'
import { OrderProgress } from '../components/OrderProgress'
import { ProductPreview } from '../components/ProductPreview'
import { QrCode } from '../components/QrCode'
import { OrderPhotoCard } from '../components/OrderPhotoCard'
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
  const online = data.cloud.online
  const refresh = data.cloud.refresh
  const [cancelling, setCancelling] = useState(false)
  const [problem, setProblem] = useState<string>()
  // Opened straight from a link, the orders may not be loaded yet.
  useEffect(() => { if (online && !order) void refresh() }, [online, order, refresh])
  // Stages reached since the last visit fill in one by one (remembered per order in this browser).
  const [animateFrom] = useState(() => readPref<Record<string, number>>('seenStages', {})[reference ?? ''] ?? -1)
  useEffect(() => {
    if (!order) return
    const seen = readPref<Record<string, number>>('seenStages', {})
    if (seen[order.reference] !== order.stage) writePref('seenStages', { ...seen, [order.reference]: order.stage })
  }, [order])
  if (!order && online && data.cloud.status !== 'error' && data.cloud.status !== 'ready') {
    return <div className="page"><p className="muted-note" role="status">Loading your order…</p></div>
  }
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
  const cancelOnline = async () => {
    if (!confirm(`Cancel the request for ${order.productName}? Woodimension will be told you don’t want this made. You can send a new request any time.`)) return
    setCancelling(true)
    setProblem(undefined)
    const result = await data.cloud.cancel(order.reference)
    setCancelling(false)
    if (!result.ok) setProblem(result.message)
  }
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
          {!order.online && <p className="demo-note">{order.sample ? 'Sample order from the Android demo build. It shows how tracking looks; it isn’t a real order.' : 'Your request, kept in this browser as a sample. It isn’t sent to Woodimension, so it stays at the first stage.'}</p>}
          <section className="card status-card" aria-labelledby="order-status">
            <span className="eyebrow">{order.productName}</span>
            <h1 id="order-status">{statusLabel(order)}</h1>
            <p>{order.issue ? STAGES[order.stage].label + (closed ? '. This request is closed.' : '. Paused until Woodimension moves it on.') : STAGES[order.stage].description}</p>
            <OrderProgress order={order} animateFrom={animateFrom} />
            <small className="muted-note">Stage {order.stage + 1} of {STAGES.length} · Last updated {formatDateTime(order.updatedAt)}</small>
          </section>
          <OrderPhotoCard reference={order.reference} design={order.design} items={order.items} />
          {order.items && order.items.length > 0 && (
            <section className="card fact-card" aria-labelledby="order-pieces">
              <h2 id="order-pieces">{order.items.reduce((n, i) => n + i.quantity, 0)} pieces in this request</h2>
              <dl className="facts">{order.items.map((i, n) => <div key={n}><dt>{i.design.name}</dt><dd>× {i.quantity}</dd></div>)}</dl>
            </section>
          )}
          {order.pickupCode && <PickupCard code={order.pickupCode} reference={order.reference} />}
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
          {order.online && order.canCancel && (
            <>
              {problem && <p className="problems" role="alert">{problem}</p>}
              <button className="button" onClick={() => void cancelOnline()} disabled={cancelling}>{cancelling ? 'Cancelling…' : 'Cancel this request'}</button>
            </>
          )}
          {order.online && <p className="muted-note">Progress here only changes when Woodimension updates your order. Payment isn’t taken in the app.</p>}
        </div>
      </div>
    </div>
  )
}

/**
 * The pickup QR code, as in the app and on the watch: the order reference and its one-time pickup secret. Woodimension
 * scans it and checks the piece with you before handing it over. Drawn in the browser; nothing is sent.
 */
function PickupCard({ code, reference }: { code: string; reference: string }) {
  const [full, setFull] = useState(false)
  // While it's full screen, ask the browser to keep the screen awake (where it can).
  useEffect(() => {
    if (!full) return
    let lock: { release: () => Promise<void> } | undefined
    const nav = navigator as Navigator & { wakeLock?: { request: (type: 'screen') => Promise<{ release: () => Promise<void> }> } }
    nav.wakeLock?.request('screen').then((l) => { lock = l }).catch(() => undefined)
    const onKey = (e: KeyboardEvent) => { if (e.key === 'Escape') setFull(false) }
    window.addEventListener('keydown', onKey)
    return () => { window.removeEventListener('keydown', onKey); void lock?.release().catch(() => undefined) }
  }, [full])
  return (
    <section className="card pickup-card" aria-labelledby="pickup-title">
      <h2 id="pickup-title">Show this when you collect</h2>
      <button className="pickup-qr" onClick={() => setFull(true)} aria-label="Show the pickup code full screen">
        <QrCode text={code} label={`Pickup QR code for order ${reference}`} />
      </button>
      <strong className="pickup-ref">{reference}</strong>
      <p className="muted-note">Woodimension scans it and checks your piece with you before handing it over. It holds your order reference and a one-time pickup code.</p>
      <button className="button tonal" onClick={() => setFull(true)}>Show full screen</button>
      {full && (
        <div className="pickup-full" role="dialog" aria-modal="true" aria-label="Pickup code" onClick={() => setFull(false)}>
          <h2>Order ready to collect</h2>
          <QrCode text={code} label={`Pickup QR code for order ${reference}`} className="pickup-full-qr" />
          <strong>{reference}</strong>
          <button className="button" onClick={() => setFull(false)}>Done</button>
        </div>
      )}
    </section>
  )
}
