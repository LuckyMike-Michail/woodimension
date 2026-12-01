import { useEffect, useState } from 'react'
import { readPref, writePref } from '../storage'
import { ONLINE, publishedNews } from './client'
import { newsFromWire, type NewsPost } from './mapping'

type Row = { id: string; data: Record<string, unknown> }
const KEY = 'onlineNews'
const read = (rows: Row[]): NewsPost[] => rows.map((r) => newsFromWire(r.id, r.data)).filter((p): p is NewsPost => !!p).sort((a, b) => Number(b.featured) - Number(a.featured))

/**
 * Woodimension's published news. Starts from the copy saved in this browser (instant, works offline), then refreshes.
 * An empty list means "nothing published (or not reachable)": screens then keep their built-in posts.
 */
export function useNews(): NewsPost[] {
  const [posts, setPosts] = useState<NewsPost[]>(() => (ONLINE ? read(readPref<Row[]>(KEY, [])) : []))
  useEffect(() => {
    if (!ONLINE) return
    let live = true
    publishedNews().then((r) => {
      if (!live || !r.ok) return // offline or unreachable: keep what we have
      setPosts(read(r.value))
      writePref(KEY, r.value)
    })
    return () => { live = false }
  }, [])
  return posts
}
