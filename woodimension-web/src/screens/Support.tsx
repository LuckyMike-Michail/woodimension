import { useCallback, useEffect, useState } from 'react'
import type { Navigate } from '../App'
import { PageHeader, radioGroupKeys } from '../components/ui'
import { SUPPORT_EMAIL } from '../data/mailboxes'
import { deleteSupport, ONLINE, sendSupport, supportMessages, supportTickets } from '../cloud/client'
import { checkSupport, SUPPORT_KINDS, SUPPORT_SUBJECT_MAX, SUPPORT_TEXT_MAX, type SupportMessageView, type SupportTicketView } from '../cloud/mapping'

const when = (d?: Date) => (d ? d.toLocaleString('en-IE', { dateStyle: 'medium', timeStyle: 'short' }) : '')

/**
 * Help & support, like the Android app's. Entirely optional: Woodimension receives only what is typed here and sent with
 * the button, plus the time and a random guest identity. Nothing else is attached. Opening the page sends nothing and
 * creates no identity.
 */
export function Support({ navigate, startFeature = false }: { navigate: Navigate; startFeature?: boolean }) {
  const [tickets, setTickets] = useState<SupportTicketView[] | null>(null)
  const [listNote, setListNote] = useState<string>()
  const [mode, setMode] = useState<'list' | 'compose' | 'thread'>(startFeature ? 'compose' : 'list')
  const [open, setOpen] = useState<SupportTicketView>()
  const [messages, setMessages] = useState<SupportMessageView[]>([])
  const [kind, setKind] = useState<string>(startFeature ? 'suggestion' : 'question')
  const [subject, setSubject] = useState('')
  const [body, setBody] = useState('')
  const [busy, setBusy] = useState(false)
  const [problem, setProblem] = useState<string>()
  const [note, setNote] = useState<string>()

  const load = useCallback(async () => {
    const r = await supportTickets()
    if (r.ok) { setTickets(r.value); setListNote(undefined) } else { setTickets([]); setListNote(r.message) }
  }, [])
  useEffect(() => { if (ONLINE) void load(); else setTickets([]) }, [load])

  const openThread = async (t: SupportTicketView) => {
    setOpen(t); setMode('thread'); setMessages([]); setProblem(undefined); setNote(undefined); setBody('')
    const r = await supportMessages(t.id)
    if (r.ok) setMessages(r.value); else setProblem(r.message)
  }

  const send = async (ticket?: SupportTicketView) => {
    const bad = checkSupport(ticket ? null : subject, body)
    if (bad) { setProblem(bad); return }
    setBusy(true); setProblem(undefined); setNote(undefined)
    const r = await sendSupport(ticket?.id ?? null, kind, subject, body)
    setBusy(false)
    if (!r.ok) { setProblem(r.message); return }
    setBody(''); setSubject('')
    setNote('Sent. Woodimension will reply here.')
    await load()
    if (ticket) { const m = await supportMessages(ticket.id); if (m.ok) setMessages(m.value) } else setMode('list')
  }

  const remove = async (t: SupportTicketView) => {
    if (!window.confirm('Delete this conversation? It and every message in it are removed from Woodimension’s service. This can’t be undone.')) return
    setBusy(true); setProblem(undefined)
    const r = await deleteSupport(t.id)
    setBusy(false)
    if (!r.ok) { setProblem(r.message); return }
    setMode('list'); setOpen(undefined); setNote('Conversation deleted.'); await load()
  }

  return (
    <div className="page support-page">
      <PageHeader kicker="Help & support" title="Write to Woodimension" copy="Optional. You can use everything without ever writing to us." />
      <article className="card">
        <h2>Writing to us is optional</h2>
        <p>Woodimension receives only what you type and press Send on, plus the time and a random guest identity. Nothing else is attached: no device details, logs, location or contacts. Please don’t put personal details like addresses or phone numbers in a message. You can delete a conversation at any time, and closed conversations are deleted after 90 days. Opening this page sends nothing.</p>
      </article>
      <article className="card email-card">
        <h2>Email us</h2>
        <p>Prefer email? Write from your own email app. Nothing is filled in about you or your device.</p>
        <a className="button tonal" href={`mailto:${SUPPORT_EMAIL}?subject=${encodeURIComponent('Woodimension help')}`}>Email us</a>
        <small className="muted-note">{SUPPORT_EMAIL}</small>
      </article>

      {!ONLINE ? <p className="demo-note">This version of the site isn’t connected to Woodimension, so nothing can be sent from here.</p> : (
        <>
          {note && <p className="muted-note" role="status">{note}</p>}
          {problem && <p className="demo-note" role="alert">{problem}</p>}

          {mode === 'list' && (
            <section className="labs-section">
              <div className="hero-actions">
                <button className="button primary" onClick={() => { setKind('question'); setMode('compose'); setProblem(undefined); setNote(undefined) }}>Write a message</button>
                <button className="button tonal" onClick={() => { setKind('suggestion'); setMode('compose'); setProblem(undefined); setNote(undefined) }}>Request a feature</button>
              </div>
              {tickets === null ? <p className="muted-note">Loading…</p> : tickets.length === 0 ? <p className="muted-note">{listNote ?? 'No conversations yet.'}</p> : (
                <div className="news-list">
                  {listNote && <p className="demo-note">{listNote}</p>}
                  {tickets.map((t) => (
                    <button key={t.id} className="card news-card" onClick={() => void openThread(t)}>
                      <span className={`tag ${t.open ? 'forest' : 'beige'}`}>{t.open ? 'Open' : 'Closed'}</span>
                      <h3>{t.subject}</h3>
                      <p>{[SUPPORT_KINDS.find((k) => k[0] === t.kind)?.[1] ?? 'Something else', when(t.updated)].filter(Boolean).join(' · ')}</p>
                    </button>
                  ))}
                </div>
              )}
            </section>
          )}

          {mode === 'compose' && (
            <section className="labs-section">
              <button className="text-link" onClick={() => setMode('list')}>← Back</button>
              {kind === 'suggestion' && <p>Have an idea for Woodimension? Describe the feature you’d like and why it would help. Woodimension reads every request.</p>}
              <div className="choice-group" role="radiogroup" aria-label="What is it about?" onKeyDown={radioGroupKeys}>
                {SUPPORT_KINDS.map(([id, label]) => <button key={id} role="radio" aria-checked={kind === id} className={kind === id ? 'chosen' : ''} onClick={() => setKind(id)} disabled={busy}>{label}</button>)}
              </div>
              <label>Subject<input value={subject} maxLength={SUPPORT_SUBJECT_MAX} onChange={(e) => setSubject(e.target.value)} disabled={busy} /></label>
              <label>{kind === 'suggestion' ? 'Your idea' : 'Your message'}<textarea rows={6} value={body} maxLength={SUPPORT_TEXT_MAX} onChange={(e) => setBody(e.target.value)} disabled={busy} /></label>
              <small className="muted-note">{body.length}/{SUPPORT_TEXT_MAX}</small>
              <button className="button primary" disabled={busy} onClick={() => void send()}>{busy ? 'Sending…' : 'Send to Woodimension'}</button>
            </section>
          )}

          {mode === 'thread' && open && (
            <section className="labs-section">
              <button className="text-link" onClick={() => { setMode('list'); setProblem(undefined) }}>← All conversations</button>
              <h2>{open.subject}</h2>
              <div className="news-list">
                {messages.map((m) => (
                  <article key={m.id} className="card news-card"><strong>{m.fromStaff ? 'Woodimension' : 'You'}</strong><p>{m.text}</p><small className="muted-note">{when(m.at)}</small></article>
                ))}
              </div>
              <label>Reply<textarea rows={3} value={body} maxLength={SUPPORT_TEXT_MAX} onChange={(e) => setBody(e.target.value)} disabled={busy} /></label>
              <div className="hero-actions">
                <button className="button primary" disabled={busy || !body.trim()} onClick={() => void send(open)}>Send reply</button>
                <button className="button tonal" disabled={busy} onClick={() => void remove(open)}>Delete conversation</button>
              </div>
            </section>
          )}
        </>
      )}
      <button className="text-link" onClick={() => navigate('settings')}>Back to settings</button>
    </div>
  )
}
