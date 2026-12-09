import { useState } from 'react'
import { readPref, writePref } from '../storage'
import { Icon } from '../components/Icons'
import { ChoiceGroup, PageHeader, Toggle } from '../components/ui'
import { ANDROID_RELEASES_URL, isAndroid, isIOS, isStandalone } from '../platform'
import type { PersistState } from '../storage'
import { APP_VERSION } from '../version'
import { DIAGNOSTICS_EMAIL, ORDERS_EMAIL, SUPPORT_EMAIL } from '../data/mailboxes'
import { APP_FONTS, COLOR_THEMES, PAGE_TRANSITIONS, PILL_STYLES, TEXT_SIZES, canVibrate, setAppearance, useAppearance, type AppFontId, type ColorThemeId, type TextSizeId } from '../appearance'
import type { Navigate } from '../App'

export type Theme = 'system' | 'light' | 'dark' | 'oled'
export type Performance = 'quality' | 'default' | 'performance'

const THEMES = [{ id: 'system', label: 'System' }, { id: 'light', label: 'Light' }, { id: 'dark', label: 'Dark' }, { id: 'oled', label: 'Pure black' }] as const
const PERFORMANCE = [{ id: 'quality', label: 'Quality' }, { id: 'default', label: 'Balanced' }, { id: 'performance', label: 'Performance' }] as const

const PERSIST_COPY: Record<PersistState, string> = {
  persisted: 'Your browser has agreed to keep this site’s data.',
  'not-persisted': isIOS ? 'Safari may clear data for sites you don’t open for a while. Adding Woodimension to your home screen helps; a backup is the safest option.' : 'Your browser may clear this site’s data when space runs low. Keep a backup of important designs.',
  unsupported: 'This browser doesn’t say whether it keeps site data. Keep a backup of important designs.',
}

export function Settings({ theme, setTheme, reducedMotion, setReducedMotion, performance, setPerformance, fadingBars, setFadingBars, persist, installOpen, onReplayTour, onTakeTour, navigate }: {
  theme: Theme; setTheme: (t: Theme) => void
  reducedMotion: boolean; setReducedMotion: (v: boolean) => void
  performance: Performance; setPerformance: (p: Performance) => void
  fadingBars: boolean; setFadingBars: (on: boolean) => void
  persist: PersistState; installOpen: boolean; onReplayTour: () => void; onTakeTour: () => void; navigate: Navigate
}) {
  const [shelfLighting, setShelfLighting] = useState(() => readPref('shelfLighting', false))
  const [installHint, setInstallHint] = useState(installOpen)
  const [diagnostics, setDiagnostics] = useState<{ text: string; copied: boolean } | null>(null)
  const prepareDiagnostics = async () => {
    const text = [`Woodimension Web ${APP_VERSION}`, `Browser: ${navigator.userAgent}`, `Language: ${navigator.language}`, `Screen: ${screen.width}×${screen.height} @${devicePixelRatio}x`, `Installed: ${isStandalone ? 'yes' : 'no'}`, `Storage kept: ${persist}`, `Online: ${navigator.onLine}`].join('\n')
    try { await navigator.clipboard.writeText(text); setDiagnostics({ text, copied: true }) } catch { setDiagnostics({ text, copied: false }) }
  }

  const a = useAppearance()
  const [previews, setPreviewsState] = useState(() => readPref('featurePreviews', false))
  const setPreviews = (on: boolean) => { setPreviewsState(on); writePref('featurePreviews', on) }
  return (
    <div className="page settings-page">
      <PageHeader kicker="Settings" title="Make it feel comfortable" copy="These preferences are stored in this browser only. They aren’t account settings." />
      <section className="settings-card">
        <h2>Theme and colours</h2>
        <div className="setting-row"><div><strong>Theme</strong><small>System follows your device’s light or dark setting. Pure black is dark with true black backgrounds.</small></div>
          <ChoiceGroup label="Theme" value={theme} onChange={setTheme} options={THEMES} /></div>
        <div className="setting-row"><div><strong>Colour theme</strong><small>{a.colorTheme === 'woodimension' ? 'Woodimension: warm wood tones.' : a.colorTheme === 'custom' ? 'Custom: your own main and accent colours.' : 'A ready-made theme.'}</small></div>
          <ChoiceGroup label="Colour theme" variant="chips" value={a.colorTheme} onChange={(v: ColorThemeId) => setAppearance({ colorTheme: v })} options={COLOR_THEMES.map(({ id, label }) => ({ id, label }))} /></div>
        {a.colorTheme === 'custom' && (
          <div className="setting-row"><div><strong>Custom colours</strong><small>A main colour for buttons and highlights, and an accent.</small></div>
            <div className="color-pickers">
              <label>Main <input type="color" value={a.customMain} onChange={(e) => setAppearance({ customMain: e.target.value })} /></label>
              <label>Accent <input type="color" value={a.customAccent} onChange={(e) => setAppearance({ customAccent: e.target.value })} /></label>
            </div></div>
        )}
        <div className="setting-row"><div><strong>Highlight strength</strong><small>{a.colorTheme === 'woodimension' && theme !== 'oled' ? 'For the other colour themes and Pure black: how much the main colour tints cards.' : 'How much the main colour tints cards and rows.'}</small></div>
          <input className="range" type="range" min={0} max={4} step={1} value={a.highlight} disabled={a.colorTheme === 'woodimension' && theme !== 'oled'} onChange={(e) => setAppearance({ highlight: Number(e.target.value) })} aria-label="Highlight strength" /></div>
      </section>

      <section className="settings-card">
        <h2>Text</h2>
        <div className="setting-row"><div><strong>App font</strong><small>{APP_FONTS.find((f) => f.id === a.font)?.note}</small></div>
          <ChoiceGroup label="App font" variant="chips" value={a.font} onChange={(v: AppFontId) => setAppearance({ font: v })} options={APP_FONTS.map(({ id, label }) => ({ id, label }))} /></div>
        <div className="setting-row"><div><strong>Bold text</strong><small>Every text weight a step heavier.</small></div>
          <Toggle checked={a.bold} onChange={(v) => setAppearance({ bold: v })} label="Bold text" /></div>
        <div className="setting-row"><div><strong>Text size</strong><small>On top of your browser’s own size.</small></div>
          <ChoiceGroup label="Text size" value={a.textSize} onChange={(v: TextSizeId) => setAppearance({ textSize: v })} options={TEXT_SIZES.map(({ id, label }) => ({ id, label }))} /></div>
        <div className="setting-row"><div><strong>High contrast</strong><small>Stronger text and outlines.</small></div>
          <Toggle checked={a.highContrast} onChange={(v) => setAppearance({ highContrast: v })} label="High contrast" /></div>
        <div className="setting-row"><div><strong>Sizes</strong><small>In Creative Studio and on product pages.</small></div>
          <ChoiceGroup label="Sizes" value={a.unit} onChange={(v: 'cm' | 'in') => setAppearance({ unit: v })} options={[{ id: 'cm', label: 'Centimetres' }, { id: 'in', label: 'Inches' }]} /></div>
      </section>

      <section className="settings-card">
        <h2>Buttons and navigation</h2>
        <div className="setting-row"><div><strong>Button borders</strong><small>Outline buttons, cards and the navigation bar.</small></div>
          <Toggle checked={a.borders} onChange={(v) => setAppearance({ borders: v })} label="Button borders" /></div>
        {a.borders && (
          <div className="setting-row"><div><strong>Border thickness</strong><small>Thinner to thicker.</small></div>
            <input className="range" type="range" min={0} max={4} step={1} value={a.borderWidth} onChange={(e) => setAppearance({ borderWidth: Number(e.target.value) })} aria-label="Border thickness" /></div>
        )}
        <div className="setting-row"><div><strong>Swipe between tabs</strong><small>On touch screens: swipe sideways on a tab to move to the next one. The page follows your finger and only changes when you let go.</small></div>
          <Toggle checked={a.swipeTabs} onChange={(v) => setAppearance({ swipeTabs: v })} label="Swipe between tabs" /></div>
        <div className="setting-row"><div><strong>Show tab names</strong><small>Names under the icons in the navigation bar, or icons only.</small></div>
          <Toggle checked={a.navLabels} onChange={(v) => setAppearance({ navLabels: v })} label="Show tab names" /></div>
      </section>

      <section className="settings-card">
        <h2>Motion and feedback</h2>
        <button className="setting-row setting-link" onClick={() => navigate('animations')}>
          <div><strong>Animations</strong><small>Page transitions: {PAGE_TRANSITIONS.find((t) => t.id === a.pageTransition)?.label} · Navigation bar: {PILL_STYLES.find((p) => p.id === a.pill)?.label}</small></div>
          <span aria-hidden="true">›</span>
        </button>
        <div className="setting-row"><div><strong>Animation strength</strong><small>{a.strength === 5 ? 'The usual feel.' : a.strength < 5 ? 'Softer than usual: less bounce.' : 'Rougher than usual: more bounce.'}</small></div>
          <input className="range" type="range" min={0} max={11} step={1} value={a.strength} onChange={(e) => setAppearance({ strength: Number(e.target.value) })} aria-label="Animation strength" /></div>
        <div className="setting-row"><div><strong>Reduce motion</strong><small>Your device’s reduce-motion setting is always respected too.</small></div>
          <Toggle checked={reducedMotion} onChange={setReducedMotion} label="Reduce motion" /></div>
        <div className="setting-row"><div><strong>Performance</strong><small>Performance keeps movement to a minimum on older devices.</small></div>
          <ChoiceGroup label="Performance" value={performance} onChange={setPerformance} options={PERFORMANCE} /></div>
        {canVibrate && (
          <div className="setting-row"><div><strong>Haptic feedback</strong><small>A short tick when you tap, where your browser allows it.</small></div>
            <Toggle checked={a.haptics} onChange={(v) => setAppearance({ haptics: v })} label="Haptic feedback" /></div>
        )}
      </section>

      <section className="settings-card">
        <h2>Experimental</h2>
        <div className="setting-row"><div><strong>Fading interfaces</strong><small>On phones, content softly blurs and fades into the top bar as you scroll, like the Android app’s experiment. Unfinished, so it may change or look odd. Performance keeps the fade without the blur.</small></div>
          <Toggle checked={fadingBars} onChange={setFadingBars} label="Fading interfaces" /></div>
        <div className="setting-row"><div><strong>Shelf lighting</strong><small>A lamp hangs over your display shelf in My collection and shines down on it, with dust floating in the light. Still with Reduce motion.</small></div>
          <Toggle checked={shelfLighting} onChange={(v) => { setShelfLighting(v); writePref('shelfLighting', v) }} label="Shelf lighting" /></div>
        <div className="setting-row"><div><strong>Feature previews</strong><small>Early looks at ideas in Woodimension Labs. They don’t do anything yet.</small></div>
          <Toggle checked={previews} onChange={setPreviews} label="Feature previews" /></div>
      </section>

      <section className="settings-card">
        <h2>Help</h2>
        <button className="install-guide" onClick={onTakeTour}>
          <span className="install-icon tour-replay-icon" aria-hidden="true"><Icon name="discover" /></span>
          <span><strong>Take the app tour</strong><small>A quick look at the most important parts of Home</small></span>
          <span aria-hidden="true">→</span>
        </button>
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
          <p>Your own photos in Creative Studio stay in this browser and are never uploaded. Each is checked here, in the browser, for nudity and sexual content before it can be used (nothing is sent for the check). A request says only that the design has a photo; you send the photo yourself from the request’s page, and Woodimension checks it again before engraving and deletes it once your request ends.</p>
          <p>Woodimension’s mailboxes, used only when you choose to write from your own email app: {SUPPORT_EMAIL} for help, {DIAGNOSTICS_EMAIL} for diagnostics you decide to share, and {ORDERS_EMAIL} for order requests.</p>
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
