import { useEffect, useState } from 'react'
import { readPref, writePref } from '../storage'
import { labsProjects, liveNotices, ONLINE } from './client'
import type { OnlineLabsProject, WebNotice } from './mapping'

/** Staff notices for Home (maintenance, a message). Kept in this browser so they're there offline; empty when nothing is switched on. */
export function useNotices(): WebNotice[] {
  const [notices, setNotices] = useState<WebNotice[]>(() => (ONLINE ? readPref<WebNotice[]>('onlineNotices', []) : []))
  useEffect(() => {
    if (!ONLINE) return
    let live = true
    liveNotices().then((r) => { if (live && r.ok) { setNotices(r.value); writePref('onlineNotices', r.value) } })
    return () => { live = false }
  }, [])
  return notices
}

/** Labs projects Woodimension published; empty means "none (or not reachable)", and Labs keeps its built-in projects. */
export function useOnlineLabs(): OnlineLabsProject[] {
  const [projects, setProjects] = useState<OnlineLabsProject[]>(() => (ONLINE ? readPref<OnlineLabsProject[]>('onlineLabs', []) : []))
  useEffect(() => {
    if (!ONLINE) return
    let live = true
    labsProjects().then((r) => { if (live && r.ok) { setProjects(r.value); writePref('onlineLabs', r.value) } })
    return () => { live = false }
  }, [])
  return projects
}
