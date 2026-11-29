import { useState } from 'react'
import type { Navigate } from '../App'
import { PageHeader } from '../components/ui'
import { DEVELOPMENT_STAGES, FEATURE_PREVIEWS, LAB_GROUPS, LAB_PROJECTS, SAMPLE_POLLS, WORKSHOP_NEWS, type LabsStatus } from '../data/labs'
import { readPref, writePref } from '../storage'

/** Woodimension Labs, like the Android app's: projects by stage, sample polls, feature previews and workshop news. */
export function Labs({ navigate }: { navigate: Navigate }) {
  const [votes, setVotes] = useState<Record<string, string>>(() => readPref('pollVotes', {}))
  const [homeNewsDismissed, setHomeNewsDismissed] = useState(() => readPref('dismissed', false))
  const previews = readPref('featurePreviews', false)
  const vote = (poll: string, option: string) => {
    const next = { ...votes, [poll]: option }
    setVotes(next)
    writePref('pollVotes', next)
  }
  const showOnHome = () => { setHomeNewsDismissed(false); writePref('dismissed', false) }
  return (
    <div className="page labs-page">
      <PageHeader kicker="Woodimension Labs" title="Where the next piece begins" copy="Woodimension’s research corner: material experiments, prototypes, ideas and community polls. None of these can be ordered yet." />

      {LAB_GROUPS.map(([heading, status]) => {
        const projects = LAB_PROJECTS.filter((p) => p.status === status)
        return projects.length ? (
          <section className="labs-section" key={status} aria-labelledby={`labs-${status}`}>
            <h2 id={`labs-${status}`}>{heading}</h2>
            <div className="labs-grid">
              {projects.map((p) => (
                <details className="lab-card" key={p.id}>
                  <summary>
                    <span className={`tag ${status === 'Testing' ? 'forest' : status === 'Prototype' ? 'terracotta' : 'beige'}`}>{p.status}</span>
                    <h3>{p.title}</h3>
                    <p>{p.summary}</p>
                  </summary>
                  <p className="lab-details">{p.details}</p>
                  <DevelopmentProgress status={p.status} />
                </details>
              ))}
            </div>
          </section>
        ) : null
      })}

      <section className="labs-section" aria-labelledby="labs-polls">
        <h2 id="labs-polls">Community polls</h2>
        <p className="demo-note">Web preview: these are the Android demo build’s sample polls. Your vote stays in this browser, and no results are shown because there are no real votes.</p>
        <div className="poll-list">
          {SAMPLE_POLLS.map((poll) => {
            const mine = votes[poll.id]
            return (
              <article className="card poll-card" key={poll.id}>
                <span className="tag beige">SAMPLE POLL</span>
                <h3>{poll.title}</h3>
                <p>{poll.description}</p>
                <div className="poll-options" role="radiogroup" aria-label={poll.title}>
                  {poll.options.map((o) => (
                    <button key={o.id} role="radio" aria-checked={mine === o.id} disabled={!!mine && mine !== o.id}
                      className={`poll-option${mine === o.id ? ' chosen' : ''}`} onClick={() => !mine && vote(poll.id, o.id)}>
                      <strong>{o.label}</strong>{o.note && <small>{o.note}</small>}
                    </button>
                  ))}
                </div>
                <small className="muted-note" role="status">{mine ? `You voted for ${poll.options.find((o) => o.id === mine)?.label}. One vote each, kept anonymously in this browser.` : 'One vote each. Choose an option to vote.'}</small>
              </article>
            )
          })}
        </div>
      </section>

      {previews && (
        <section className="labs-section" aria-labelledby="labs-previews">
          <h2 id="labs-previews">Feature previews</h2>
          <p className="demo-note">Experimental: early looks at ideas. They don’t work yet and may never ship.</p>
          <div className="labs-grid">
            {FEATURE_PREVIEWS.map(([title, copy]) => <article className="lab-card preview-card" key={title}><span className="tag terracotta">Preview</span><h3>{title}</h3><p>{copy}</p></article>)}
          </div>
        </section>
      )}

      <section className="labs-section" aria-labelledby="labs-news">
        <h2 id="labs-news">Workshop news</h2>
        <div className="news-list">
          {WORKSHOP_NEWS.map((n) => (
            <details className="card news-card" key={n.id}>
              <summary><span className="tag forest">{n.tag}</span><h3>{n.title}</h3><p>{n.summary}</p></summary>
              <p>{n.body}</p>
              {n.onHome && homeNewsDismissed && <button className="text-link" onClick={showOnHome}>Show on Home again</button>}
              {n.onHome && !homeNewsDismissed && <button className="text-link" onClick={() => navigate('home')}>Also on Home →</button>}
            </details>
          ))}
        </div>
      </section>
      {!previews && <p className="muted-note">Want early looks at ideas? Turn on Feature previews in <button className="text-link" onClick={() => navigate('settings')}>Settings › Experimental</button>.</p>}
    </div>
  )
}

/** "Planned → Exploring → Prototype → Testing", with the stages reached filled in. */
function DevelopmentProgress({ status }: { status: LabsStatus }) {
  const reached = DEVELOPMENT_STAGES.indexOf(status)
  return (
    <div className="dev-progress">
      <small>Development progress</small>
      <div className="dev-bar" role="img" aria-label={`Development stage ${reached + 1} of ${DEVELOPMENT_STAGES.length}: ${status}`}>
        {DEVELOPMENT_STAGES.map((s, i) => <span key={s} className={i <= reached ? 'done' : ''} />)}
      </div>
      <div className="dev-labels" aria-hidden="true">{DEVELOPMENT_STAGES.map((s, i) => <span key={s} className={i === reached ? 'current' : ''}>{s}</span>)}</div>
    </div>
  )
}
