import { useId, type InputHTMLAttributes, type KeyboardEvent, type ReactNode } from 'react'
import { Icon } from './Icons'

/**
 * Arrow keys (and Home/End) move between the options of a role="radiogroup", as screen-reader and keyboard users
 * expect. They only move focus: Enter or Space chooses, so a poll is never voted on by accident.
 */
export function radioGroupKeys(e: KeyboardEvent<HTMLElement>) {
  const keys = ['ArrowRight', 'ArrowDown', 'ArrowLeft', 'ArrowUp', 'Home', 'End']
  if (!keys.includes(e.key)) return
  const radios = Array.from(e.currentTarget.querySelectorAll<HTMLButtonElement>('[role="radio"]:not(:disabled)'))
  if (radios.length === 0) return
  const at = radios.indexOf(document.activeElement as HTMLButtonElement)
  const rtl = getComputedStyle(e.currentTarget).direction === 'rtl'
  const step = e.key === 'ArrowDown' || e.key === (rtl ? 'ArrowLeft' : 'ArrowRight') ? 1 : e.key === 'ArrowUp' || e.key === (rtl ? 'ArrowRight' : 'ArrowLeft') ? -1 : 0
  const next = e.key === 'Home' ? 0 : e.key === 'End' ? radios.length - 1 : ((at < 0 ? 0 : at + step) + radios.length) % radios.length
  e.preventDefault()
  radios[next].focus()
}

export function PageHeader({ kicker, title, copy }: { kicker: string; title: string; copy: string }) {
  return <div className="page-header"><span className="eyebrow">{kicker}</span><h1>{title}</h1><p>{copy}</p></div>
}

export function SectionTitle({ kicker, title }: { kicker: string; title: string }) {
  return <div className="section-title"><span className="eyebrow">{kicker}</span><h2>{title}</h2></div>
}

export function Empty({ title, copy, children }: { title: string; copy: string; children?: ReactNode }) {
  return <div className="empty"><div className="empty-mark" aria-hidden="true">✳</div><h2>{title}</h2><p>{copy}</p>{children}</div>
}

/** A labelled text field. The label points at the input only, so clicking it can't press anything else. */
export function TextField({ label, hint, ...input }: { label: string; hint?: string } & InputHTMLAttributes<HTMLInputElement>) {
  const id = useId()
  return (
    <div className="control">
      <label htmlFor={id}>{label}</label>
      <input id={id} {...input} />
      {hint && <small>{hint}</small>}
    </div>
  )
}

/** A group of choice buttons with a heading that is not a <label>, so clicking the heading selects nothing. */
export function ChoiceGroup<T extends string>({ label, options, value, onChange, variant = 'segmented' }: {
  label: string
  options: readonly { id: T; label: string; disabled?: boolean; note?: string }[]
  value: T
  onChange: (value: T) => void
  variant?: 'segmented' | 'chips'
}) {
  const id = useId()
  return (
    <div className="control" role="radiogroup" aria-labelledby={id} onKeyDown={radioGroupKeys}>
      <span id={id} className="control-label">{label}</span>
      <div className={variant === 'chips' ? 'chip-row compact' : 'segmented'}>
        {options.map((o) => (
          <button key={o.id} type="button" role="radio" aria-checked={value === o.id} disabled={o.disabled}
            className={`${variant === 'chips' ? 'chip' : ''} ${value === o.id ? 'selected' : ''}`.trim()}
            onClick={() => onChange(o.id)}>
            {o.label}{o.note && <span className="choice-note"> · {o.note}</span>}
          </button>
        ))}
      </div>
    </div>
  )
}

export function Toggle({ checked, onChange, label }: { checked: boolean; onChange: (v: boolean) => void; label: string }) {
  return <button type="button" role="switch" aria-checked={checked} aria-label={label} className={checked ? 'toggle on' : 'toggle'} onClick={() => onChange(!checked)}><span /></button>
}

/** The round back button of deeper screens (Settings, What's new), like the Android app's. */
export function RoundBack({ onClick, label }: { onClick: () => void; label: string }) {
  return <button className="round-back" onClick={onClick} aria-label={`Back to ${label}`}><Icon name="back" /></button>
}
