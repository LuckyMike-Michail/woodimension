import { useState } from 'react'
import { readPref, writePref } from '../storage'
import { Icon } from '../components/Icons'
import { ChoiceGroup, PageHeader, Toggle } from '../components/ui'
import { ANDROID_RELEASES_URL, isAndroid, isIOS, isStandalone } from '../platform'
import type { PersistState } from '../storage'
import { APP_VERSION } from '../version'
import type { Navigate } from '../App'

export type Theme = 'system' | 'light' | 'dark' | 'oled'
export type Performance = 'quality' | 'default' | 'performance'

const THEMES = [{ id: 'system', label: 'System' }, { id: 'light', label: 'Light' }, { id: 'dark', label: 'Dark' }, { id: 'oled', label: 'OLED black' }] as const
const PERFORMANCE = [{ id: 'quality', label: 'Quality' }, { id: 'default', label: 'Balanced' }, { id: 'performance', label: 'Performance' }] as const

const PERSIST_COPY: Record<PersistState, string> = {
  persisted: 'Your browser has agreed to keep this site’s data.',
  'not-persisted': isIOS ? 'Safari may clear data for sites you don’t open for a while. Adding Woodimension to your home screen helps; a backup is the safest option.' : 'Your browser may clear this site’s data when space runs low. Keep a backup of important designs.',
  unsupported: 'This browser doesn’t say whether it keeps site data. Keep a backup of important designs.',
}

export function Settings({ theme, setTheme, reducedMotion, setReducedMotion, performance, setPerformance, fadingBars, setFadingBars, persist, installOpen, onReplayTour, navigate }: {
  theme: Theme; setTheme: (t: Theme) => void
  reducedMotion: boolean; setReducedMotion: (v: boolean) => void
  performance: Performance; setPerformance: (p: Performance) => void
  fadingBars: boolean; setFadingBars: (on: boolean) => void
  persist: PersistState; installOpen: boolean; onReplayTour: () => void; navigate: Navigate
}) {
  const [installHint, setInstallHint] = useState(installOpen)
  const [diagnostics, setDiagnostics] = useState<{ text: string; copied: boolean } | null>(null)
  const prepareDiagnostics = async () => {
    const text = [`Woodimension Web ${APP_VERSION}`, `Browser: ${navigator.userAgent}`, `Language: ${navigator.language}`, `Screen: ${screen.width}×${screen.height} @${devicePixelRatio}x`, `Installed: ${isStandalone ? 'yes' : 'no'}`, `Storage kept: ${persist}`, `Online: ${navigator.onLine}`].join('\n')
    try { await navigator.clipboard.writeText(text); setDiagnostics({ text, copied: true }) } catch { setDiagnostics({ text, copied: false }) }
  }

  const [previews, setPreviewsState] = useState(() => readPref('featurePreviews', false))
  const setPreviews = (on: boolean) => { setPreviewsState(on); writePref('featurePreviews', on) }
  return (
    <div className="page settings-page">
      <PageHeader kicker="Settings" title="Make it feel comfortable" copy="These preferences are stored in this browser only. They aren’t account settings." />
      <section className="settings-card">
        <h2>Appearance</h2>
        <div className="setting-row"><div><strong>Colour theme</strong><small>System follows your device’s light or dark setting.</small></div>
          <ChoiceGroup label="Colour theme" value={theme} onChange={setTheme} options={THEMES} /></div>
        <div className="setting-row"><div><strong>Reduce motion</strong><small>Your device’s reduce-motion setting is always respected too.</small></div>
          <Toggle checked={reducedMotion} onChange={setReducedMotion} label="Reduce motion" /></div>
        <div className="setting-row"><div><strong>Animation</strong><small>Performance keeps movement to a minimum on older devices.</small></div>
          <ChoiceGroup label="Animation" value={performance} onChange={setPerformance} options={PERFORMANCE} /></div>
      </section>

      <section className="settings-card">
        <h2>Experimental</h2>
        <div className="setting-row"><div><strong>Fading interfaces</strong><small>On phones, content softly blurs and fades into the top bar as you scroll, like the Android app’s experiment. Unfinished, so it may change or look odd. Performance keeps the fade without the blur.</small></div>
          <Toggle checked={fadingBars} onChange={setFadingBars} label="Fading interfaces" /></div>
        <div className="setting-row"><div><strong>Feature previews</strong><small>Early looks at ideas in Woodimension Labs. They don’t do anything yet.</small></div>
          <Toggle checked={previews} onChange={setPreviews} label="Feature previews" /></div>
      </section>

      <section className="settings-card">
        <h2>Help</h2>
        <button className="install-guide" onClick={onReplayTour}>
          <span className="install-icon tour-replay-icon" aria-hidden="true"><Icon name="sparkle" /></span>
          <span><strong>Replay introduction</strong><small>See the welcome tour again</small></span>
          <span aria-hidden="true">→</span>
        </button>
        <button className="install-guide" onClick={() => navigate('support')}>
          <span className="install-icon tour-replay-icon" aria-hidden="true"><Icon name="check" /></span>
          <span><strong>Help & support</strong><small>Write to Woodimension (optional). Only what you type is sent.</small></span>
          <span aria-hidden="true">→</span>
        </button>
        <button className="install-guide" onClick={() => navigate('support/feature')}>
          <span className="install-icon tour-replay-icon" aria-hidden="true"><Icon name="sparkle" /></span>
          <span><strong>Request a feature</strong><small>Tell Woodimension your idea (optional). Only what you type is sent.</small></span>
          <span aria-hidden="true">→</span>
        </button>
        <button className="install-guide" onClick={() => navigate('whats-new')}>
          <span className="install-icon tour-replay-icon" aria-hidden="true"><Icon name="check" /></span>
          <span><strong>What’s new</strong><small>Everything added, changed and fixed in Woodimension Web {APP_VERSION}</small></span>
          <span aria-hidden="true">→</span>
        </button>
      </section>

      <section className="settings-card">
        <h2>Your data</h2>
        <div className="setting-row"><div><strong>Storage on this device</strong><small>{PERSIST_COPY[persist]}</small></div>
          <span className={`tag ${persist === 'persisted' ? 'forest' : 'beige'}`}>{persist === 'persisted' ? 'Kept' : 'Not guaranteed'}</span></div>
        <p className="settings-hint">Back up or import designs from <a href="#/collection">Collection</a>.</p>
      </section>

      <section className="settings-card">
        <h2>Install & privacy</h2>
        {isAndroid && (
          <a className="install-guide android" href={ANDROID_RELEASES_URL} target="_blank" rel="noopener noreferrer">
            <span className="install-icon" aria-hidden="true">↓</span>
            <span><strong>Get the Android app</strong><small>The full Woodimension app for Android phones and tablets.</small></span>
            <span aria-hidden="true">↗</span>
          </a>
        )}
        {isStandalone ? <p className="settings-hint">Woodimension is installed on this device.</p> : (
          <>
            <button className="install-guide" onClick={() => setInstallHint(!installHint)} aria-expanded={installHint}>
              <span className="install-icon" aria-hidden="true">＋</span>
              <span><strong>Add to your home screen</strong><small>Optional on iPhone, iPad, Huawei and computers.</small></span>
              <span aria-hidden="true">{installHint ? '−' : '→'}</span>
            </button>
            {installHint && (
              <div className="install-copy">
                <p><strong>iPhone / iPad:</strong> open this page in Safari, tap Share, then “Add to Home Screen”.</p>
                <p><strong>Huawei / Android browsers:</strong> open the browser menu, then “Install app” or “Add to home screen” when offered.</p>
                <p><strong>Computer:</strong> in Chrome or Edge, use the install icon in the address bar.</p>
                <p>Woodimension Web works fully in the browser too. Browser storage can be cleared by you or the system, so back up important designs.</p>
              </div>
            )}
          </>
        )}
        <div className="privacy-note">
          <strong>Privacy by design</strong>
          <p>No advertising, tracking scripts or automatic diagnostics. Designs, passport entries and preferences stay in this browser. Syncing will need a secure Woodimension service and account later.</p>
          <button className="button tonal" onClick={prepareDiagnostics}>Prepare diagnostics</button>
          {diagnostics && (
            <div role="status">
              <small>{diagnostics.copied ? 'Copied to your clipboard so you can check it and share it yourself. Nothing was sent.' : 'Copy this text yourself if you want to share it. Nothing was sent.'}</small>
              <pre className="diagnostics">{diagnostics.text}</pre>
            </div>
          )}
        </div>
        {!isAndroid && <p className="settings-hint">The Woodimension app is Android-only. This web version is its companion for iPhone, iPad, Huawei and computers.</p>}
        <p className="settings-hint">Woodimension Web {APP_VERSION}</p>
      </section>
    </div>
  )
}
