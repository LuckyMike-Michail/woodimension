import { useState } from 'react'
import type { Navigate } from '../App'
import { useNews } from '../cloud/useNews'
import { useNotices } from '../cloud/useRemote'
import { ProductPreview } from '../components/ProductPreview'
import { SectionTitle } from '../components/ui'
import { ANDROID_RELEASES_URL, isAndroid, isStandalone } from '../platform'
import { readPref, writePref } from '../storage'
import { APP_VERSION } from '../version'

export function Home({ navigate }: { navigate: Navigate }) {
  const [dismissed, setDismissed] = useState(() => readPref('dismissed', false))
  const [androidDismissed, setAndroidDismissed] = useState(() => readPref('androidCardDismissed', false))
  const dismiss = () => { setDismissed(true); writePref('dismissed', true) }
  // A featured post Woodimension published takes the place of the built-in card; each post is dismissed on its own.
  const featured = useNews().find((p) => p.featured)
  const notices = useNotices()
  const [dismissedPost, setDismissedPost] = useState(() => readPref<string>('dismissedPost', ''))
  const dismissPost = (id: string) => { setDismissedPost(id); writePref('dismissedPost', id) }
  const dismissAndroid = () => { setAndroidDismissed(true); writePref('androidCardDismissed', true) }

  return (
    <div className="page home-page">
      <div className="hero">
        <div>
          <span className="eyebrow">A small studio for meaningful things</span>
          <h1>Make room for <em>your</em> ideas.</h1>
          <p>Explore wooden pieces, shape a design in Creative Studio, and keep your collection close, even when you’re offline.</p>
          <div className="hero-actions">
            <button className="button primary" onClick={() => navigate('studio')}>Open Creative Studio <span aria-hidden="true">→</span></button>
            <button className="button tonal" onClick={() => navigate('catalogue')}>Browse the catalogue</button>
          </div>
        </div>
        <div className="hero-art"><ProductPreview design={{ category: 'keychain', shape: 'tag', text: 'woodimension', font: 'classic', pattern: 'leaves' }} large /></div>
      </div>

      {notices.map((n) => (
        <article key={n.key} className={n.key === 'maintenance' ? 'android-card' : 'announcement featured-card'} role="status">
          <span className="tag terracotta">{n.title}</span>
          <p>{n.text}</p>
        </article>
      ))}

      {isAndroid && !androidDismissed && (
        <article className="android-card">
          <button className="close" onClick={dismissAndroid} aria-label="Hide the Android app card">×</button>
          <span className="tag forest">On Android?</span>
          <h2>Get the full Woodimension app</h2>
          <p>Your phone can run the Android app, which has everything here plus more of the Studio, the virtual shelf and update notices. Designs saved in this browser stay here; export them first if you want to keep them.</p>
          <a className="button primary" href={ANDROID_RELEASES_URL} target="_blank" rel="noopener noreferrer">Download for Android <span aria-hidden="true">↗</span></a>
        </article>
      )}

      {featured && dismissedPost !== featured.id && (
        <article className="announcement featured-card">
          <button className="close" onClick={() => dismissPost(featured.id)} aria-label="Dismiss announcement">×</button>
          <span className="tag terracotta">{featured.tag}</span>
          <h2>{featured.title}</h2>
          <p>{featured.summary}</p>
          <button className="text-link" onClick={() => navigate('labs')}>Read more →</button>
        </article>
      )}

      {!featured && !dismissed && (
        <article className="announcement featured-card">
          <button className="close" onClick={dismiss} aria-label="Dismiss announcement">×</button>
          <span className="tag terracotta">Coming soon</span>
          <h2>Spruce is joining birch.</h2>
          <p>A pale, creamy softwood with a fine grain is being tested in Woodimension Labs. You’ll be able to choose it in Studio when it’s ready.</p>
          <button className="text-link" onClick={() => navigate('labs')}>See the material trials →</button>
        </article>
      )}

      <section className="section">
        <SectionTitle kicker="Start here" title="A workshop that fits in your pocket" />
        <div className="shortcut-grid">
          <Shortcut icon="✦" title="Creative Studio" copy="Shape a keychain, bookmark or coaster." onClick={() => navigate('studio')} />
          <Shortcut icon="▦" title="Product catalogue" copy="Browse all twelve pieces and their prices." onClick={() => navigate('catalogue')} />
          <Shortcut icon="◈" title="Your collection" copy="Keep designs and passports on this device." onClick={() => navigate('collection')} />
        </div>
      </section>

      <section className="section two-col">
        <div>
          <SectionTitle kicker="Latest" title="Made slowly, kept forever" />
          <div className="activity-card">
            <span className="activity-dot" />
            <div><strong>Web beta {APP_VERSION}</strong><p>Saved designs can now be reopened, edited, deleted and backed up. The Studio preview shows every shape, pattern, font, size and depth.</p></div>
          </div>
        </div>
        <div>
          <SectionTitle kicker="Woodimension Labs" title="Small experiments, real materials" />
          <div className="lab-mini">
            <span className="tag forest">Testing</span>
            <h3>Spruce material trials</h3>
            <p>Finding the best cutting and engraving settings before a new wood becomes available.</p>
            <button className="text-link" onClick={() => navigate('labs')}>Explore Labs →</button>
          </div>
        </div>
      </section>

      {!isStandalone && (
        <button className="install-banner" onClick={() => navigate('settings/install')}>
          <span className="install-icon" aria-hidden="true">＋</span>
          <span><strong>Add Woodimension to your home screen</strong><small>Optional. It also helps your browser keep your designs.</small></span>
          <span aria-hidden="true">→</span>
        </button>
      )}

      {!isAndroid && <p className="companion-note">Woodimension’s app is made for Android. This web version is its companion for iPhone, iPad, Huawei and computers.</p>}
    </div>
  )
}

function Shortcut({ icon, title, copy, onClick }: { icon: string; title: string; copy: string; onClick: () => void }) {
  return <button className="shortcut" onClick={onClick}><span className="shortcut-icon" aria-hidden="true">{icon}</span><span><strong>{title}</strong><small>{copy}</small></span><span className="arrow" aria-hidden="true">↗</span></button>
}
