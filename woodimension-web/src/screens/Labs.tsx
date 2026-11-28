import { PageHeader } from '../components/ui'

const LABS: [string, string, string][] = [
  ['Testing', 'Spruce material trials', 'Finding the best cutting and engraving settings for spruce.'],
  ['Prototype', 'Layered wall art, version 2', 'More layers, thinner cuts and optional colour washes.'],
  ['Exploring', 'Interactive 3D previews', 'A future Creative Studio could show designs in 3D.'],
  ['Exploring', 'Virtual shelves and display rooms', 'Richer display rooms are being explored.'],
  ['Planned', 'Community product suggestions', 'A moderated space for product ideas is planned.'],
]

export function Labs() {
  return (
    <div className="page">
      <PageHeader kicker="Woodimension Labs" title="Where the next piece begins" copy="Experiments, prototypes and future ideas. No voting results or participation numbers are shown until a real service exists." />
      <div className="labs-grid">
        {LABS.map(([status, title, copy]) => (
          <article className="lab-card" key={title}>
            <span className={`tag ${status === 'Testing' ? 'forest' : status === 'Prototype' ? 'terracotta' : 'beige'}`}>{status}</span>
            <h2>{title}</h2><p>{copy}</p>
            <div className="lab-line"><span /><span>Woodimension is exploring this</span></div>
          </article>
        ))}
      </div>
    </div>
  )
}
