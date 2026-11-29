import { useMemo, useState } from 'react'
import type { AppData, Navigate } from '../App'
import { OrderProgress } from '../components/OrderProgress'
import { ProductPreview } from '../components/ProductPreview'
import { PageHeader, Toggle } from '../components/ui'
import { readPref, writePref } from '../storage'
import { CATEGORIES, categoryOf, formatDate, requestAsOrder, sampleOrders, statusLabel, type OrderCategory, type OrderView } from '../data/orders'

/**
 * My Orders, like the app's: requests and orders grouped by where they are (Awaiting approval,
 * Active, Ready for collection, Completed, Cancelled or declined), each opening its tracking
 * page. Your requests from this browser come first; the app's demo samples can be hidden.
 */
export function Orders({ sent, data, navigate }: { sent?: string; data: AppData; navigate: Navigate }) {
  const [showSamples, setShowSamplesState] = useState(() => readPref('showSampleOrders', true))
  const setShowSamples = (on: boolean) => { setShowSamplesState(on); writePref('showSampleOrders', on) }
  const all = useMemo(() => allOrders(data, showSamples), [data, showSamples])
  const counts = useMemo(() => Object.fromEntries(CATEGORIES.map((c) => [c, all.filter((o) => categoryOf(o) === c).length])) as Record<OrderCategory, number>, [all])
  const [picked, setPicked] = useState<OrderCategory | null>(null)
  const category = picked ?? CATEGORIES.find((c) => counts[c] > 0) ?? 'Awaiting approval'
  const list = all.filter((o) => categoryOf(o) === category)
  return (
    <div className="page">
      <PageHeader kicker="My Orders" title="From idea to made object" copy="Requests become orders only once Woodimension approves the design, how it’s made and the final price. Only Woodimension moves an order on." />
      {sent && data.requests.some((r) => r.reference === sent) && (
        <div className="toast sent-toast" role="status">✓ Request {sent} made. It’s waiting for approval (a sample in this browser).</div>
      )}
      <div className="demo-switch">
        <span><strong>Show sample orders</strong><small>Examples from the Android demo build, to show how tracking looks. They never move on.</small></span>
        <Toggle checked={showSamples} onChange={setShowSamples} label="Show sample orders" />
      </div>
      <div className="chip-row order-tabs" role="tablist" aria-label="Order groups">
        {CATEGORIES.map((c) => (
          <button key={c} role="tab" aria-selected={c === category} className={c === category ? 'chip selected' : 'chip'} onClick={() => setPicked(c)}>
            {c}{counts[c] > 0 && <span className="chip-count"> {counts[c]}</span>}
          </button>
        ))}
      </div>
      <div className="tab-panel" key={category}>
        {list.length ? (
          <div className="order-list">{list.map((o) => <OrderCard key={o.reference} order={o} navigate={navigate} />)}</div>
        ) : (
          <p className="muted-note order-empty">Nothing here yet. Requests you make from a saved design start under Awaiting approval: open a design and choose Review & request. <button className="text-link" onClick={() => navigate('collection')}>Your designs →</button></p>
        )}
      </div>
      <p className="muted-note drafts-note">Drafts are your saved designs, in <button className="text-link" onClick={() => navigate('collection')}>your collection</button>.</p>
    </div>
  )
}

export function allOrders(data: AppData, withSamples = true): OrderView[] {
  return [...data.requests.map(requestAsOrder), ...(withSamples ? sampleOrders() : [])]
}

function OrderCard({ order, navigate }: { order: OrderView; navigate: Navigate }) {
  return (
    <button className="order-card order-link" onClick={() => navigate(`order/${order.reference}`)} aria-label={`${order.productName}, ${statusLabel(order)}. Open tracking`}>
      <div className="order-head">
        <div>
          <span className={`tag ${order.sample ? 'beige' : 'forest'}`}>{order.sample ? 'SAMPLE' : 'YOUR REQUEST'} · {statusLabel(order)}</span>
          <h3>{order.productName}</h3>
          <p>{order.reference} · Sent {formatDate(order.submittedAt)}</p>
        </div>
        <ProductPreview design={order.design} caption={false} />
      </div>
      <OrderProgress order={order} compact />
    </button>
  )
}
