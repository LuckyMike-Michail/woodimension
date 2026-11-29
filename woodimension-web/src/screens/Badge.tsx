import type { AppData, Navigate } from '../App'
import { BadgeArt } from '../components/BadgeArt'
import { Icon } from '../components/Icons'
import { Empty } from '../components/ui'
import { BADGES, badgeStatus, STATE_LABEL } from '../data/badges'

/** A badge's own page, like the app's AchievementDetailScreen: what it's for, how to get it, and progress. */
export function Badge({ id, data, navigate }: { id?: string; data: AppData; navigate: Navigate }) {
  const badge = BADGES.find((b) => b.id === id)
  if (!badge) {
    return <div className="page"><Empty title="Badge not found" copy="This badge isn’t in this version."><button className="button primary" onClick={() => navigate('collection/badges')}>All badges</button></Empty></div>
  }
  const status = badgeStatus(badge, { designs: data.designs, passports: data.passports, shelf: data.shelf })
  const unlocked = status.state === 'unlocked'
  return (
    <div className="page badge-page">
      <button className="back-link" onClick={() => navigate('collection/badges')}><span className="round-back" aria-hidden="true"><Icon name="back" /></span>Achievements</button>
      <div className="badge-detail">
        <BadgeArt shape={badge.shape} tone={badge.tone} unlocked={unlocked} large />
        <span className="eyebrow">{badge.category}</span>
        <h1>{badge.title}</h1>
        <p className="badge-lead">{badge.description}</p>
        <div className="card badge-how">
          <strong>{unlocked ? 'Unlocked' : 'How to unlock it'}</strong>
          <p>{badge.hint}</p>
          {(status.state === 'locked' || unlocked) && (
            <>
              <div className="collection-bar" role="progressbar" aria-label={`${status.progress} of ${badge.target}`} aria-valuemin={0} aria-valuemax={badge.target} aria-valuenow={status.progress}><span style={{ width: `${(status.progress / badge.target) * 100}%` }} /></div>
              <small className="muted-note">{status.progress} of {badge.target}</small>
            </>
          )}
          <span className="badge-status">{STATE_LABEL[status.state]}</span>
        </div>
      </div>
    </div>
  )
}
