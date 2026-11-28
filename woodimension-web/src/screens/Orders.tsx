import { useState } from 'react'
import { ProductPreview } from '../components/ProductPreview'
import { Empty, PageHeader, Toggle } from '../components/ui'

const STAGES = ['Design submitted', 'Design under review', 'Design approved', 'Material preparation', 'Laser engraving or cutting', 'Sanding and finishing', 'Quality inspection', 'Ready for collection', 'Collected and completed']

export function Orders() {
  const [demo, setDemo] = useState(true)
  return (
    <div className="page">
      <PageHeader kicker="My Orders" title="From idea to made object" copy="Production updates belong to Woodimension’s future service. The examples below are clearly labelled demonstration records and never advance automatically." />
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
