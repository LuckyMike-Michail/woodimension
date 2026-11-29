import { useState } from 'react'
import type { AppData, Navigate } from '../App'
import { ProductPreview } from '../components/ProductPreview'
import { Empty, PageHeader, Toggle } from '../components/ui'
import { formatUpdated } from '../data/design'
import { productFor } from '../data/request'

const STAGES = ['Design submitted', 'Design under review', 'Design approved', 'Material preparation', 'Laser engraving or cutting', 'Sanding and finishing', 'Quality inspection', 'Ready for collection', 'Collected and completed']

export function Orders({ sent, data, navigate }: { sent?: string; data: AppData; navigate: Navigate }) {
  const [demo, setDemo] = useState(true)
  const withdraw = (id: string, name: string) => { if (confirm(`Withdraw the request for ${name}? It’s only kept in this browser.`)) data.withdrawRequest(id) }
  return (
    <div className="page">
      <PageHeader kicker="My Orders" title="From idea to made object" copy="Production updates belong to Woodimension’s future service. The examples below are clearly labelled demonstration records and never advance automatically." />
      {sent && data.requests.some((r) => r.reference === sent) && (
        <div className="toast sent-toast" role="status">✓ Request {sent} made. It’s waiting for approval (a sample in this browser).</div>
      )}
      <section className="requests" aria-labelledby="your-requests">
        <h2 id="your-requests">Awaiting approval</h2>
        {data.requests.length ? (
          <div className="order-list">
            {data.requests.map((r) => {
              const name = productFor(r.design)?.name ?? r.design.name
              return (
                <article className="order-card request-card" key={r.id}>
                  <div className="order-head">
                    <div>
                      <span className="tag beige">SAMPLE · Awaiting approval</span>
                      <h3>{name}</h3>
                      <p>{r.reference} · {r.design.name}<br />Requested {formatUpdated(r.sentAt)}</p>
                      {r.instructions && <p className="request-instructions">“{r.instructions}”</p>}
                    </div>
                    <ProductPreview design={r.design} caption={false} />
                  </div>
                  <p className="order-foot">Woodimension would now check the design, how it can be made and the final price. In the web preview nothing is sent, so it stays here.</p>
                  <button className="text-link danger" onClick={() => withdraw(r.id, name)}>Withdraw request</button>
                </article>
              )
            })}
          </div>
        ) : (
          <p className="muted-note">Requests you make from a saved design appear here. Open a design in your collection and choose Review & request. <button className="text-link" onClick={() => navigate('collection')}>Your designs →</button></p>
        )}
      </section>
      <h2 className="demo-heading">Workshop demonstration</h2>
      <div className="demo-switch">
        <span><strong>Workshop demonstration mode</strong><small>Sample data only · separate from real customer records</small></span>
        <Toggle checked={demo} onChange={setDemo} label="Show demonstration orders" />
      </div>
      {demo ? (
        <div className="order-list">
          <DemoOrder name="Initials keychain" category="keychain" shape="tag" text="M.P." stage={4} issue="On track" reference="WDO-SAMP-KC5B" />
          <DemoOrder name="Kitchen coaster" category="coaster" shape="hexagon" text="HOME" stage={5} issue="Production delayed" reference="WDO-SAMP-CO3C" />
          <DemoOrder name="Reading bookmark" category="bookmark" shape="arch_bookmark" text="ONE MORE PAGE" stage={1} issue="Changes requested" reference="WDO-SAMP-BK2A" />
        </div>
      ) : <Empty title="No live orders connected" copy="A secure customer account and Woodimension service are needed before real manufacturing updates can appear here." />}
    </div>
  )
}

function DemoOrder({ name, category, shape, text, stage, issue, reference }: { name: string; category: 'keychain' | 'coaster' | 'bookmark'; shape: 'tag' | 'hexagon' | 'arch_bookmark'; text: string; stage: number; issue: string; reference: string }) {
  return (
    <article className="order-card">
      <div className="order-head">
        <div><span className="tag forest">DEMO · {issue}</span><h2>{name}</h2><p>{reference} · Sample manufacturing request</p><p className="order-current">Now: <strong>{STAGES[stage]}</strong></p></div>
        <ProductPreview design={{ category, shape, text, pattern: 'border' }} caption={false} />
      </div>
      <ol className="timeline" aria-label={`Progress: step ${stage + 1} of ${STAGES.length}`}>
        {STAGES.map((s, i) => <li className={`timeline-step ${i <= stage ? 'done' : ''} ${i === stage ? 'current' : ''}`} key={s} aria-current={i === stage ? 'step' : undefined}><span className="timeline-dot" /><span>{s}</span></li>)}
      </ol>
      <p className="order-foot">This is illustrative workshop data. Only Woodimension staff can move a real request forward or confirm a price.</p>
    </article>
  )
}
