import { useCallback, useEffect, useRef, useState } from 'react'
import { categories, setOnlineProducts, type Product } from '../data/catalogue'
import type { Design } from '../data/design'
import type { OrderView } from '../data/orders'
import { readPref, writePref } from '../storage'
import { cancelOrder, myOrders, ONLINE, publishedProducts, submitBasket, submitRequest, type ProductRow, type Result } from './client'
import { productFromWire } from './mapping'

/** The last published catalogue, kept in this browser so it's there offline and at the next visit. */
const CATALOGUE_KEY = 'onlineCatalogue'
type CachedRow = ProductRow

export type OrdersStatus = 'idle' | 'loading' | 'ready' | 'error'

export interface Cloud {
  /** Whether this site talks to Woodimension's online service at all. */
  online: boolean
  orders: OrderView[]
  status: OrdersStatus
  /** Why the last load failed, in words for the person. */
  error?: string
  refresh: () => Promise<void>
  send: (design: Design, instructions: string) => Promise<Result<string>>
  /** A basket: several designs as one request. */
  sendBasket: (pieces: { design: Design; quantity: number }[], instructions: string) => Promise<Result<string>>
  cancel: (reference: string) => Promise<Result<true>>
  /** Bumped when the published catalogue changed, so screens read it again. */
  catalogueVersion: number
}

/**
 * Online state for the whole app. The catalogue starts from the saved copy (or the built-in samples) and is
 * refreshed from the published products at launch; orders are read when a screen asks (My Orders, an order page).
 */
export function useCloud(): Cloud {
  const [orders, setOrders] = useState<OrderView[]>([])
  const [status, setStatus] = useState<OrdersStatus>('idle')
  const [error, setError] = useState<string>()
  const [catalogueVersion, setCatalogueVersion] = useState(0)
  const busy = useRef(false)

  useEffect(() => {
    if (!ONLINE) return
    // Saved copy first (instant, works offline), then the fresh one.
    const use = (rows: CachedRow[]) => {
      const list = rows.map((r) => productFromWire(r.id, r.data, categories)).filter((p): p is Product => !!p).sort((a, b) => a.name.localeCompare(b.name))
      setOnlineProducts(list)
      setCatalogueVersion((v) => v + 1)
    }
    const cached = readPref<CachedRow[]>(CATALOGUE_KEY, [])
    if (cached.length) use(cached)
    publishedProducts().then((r) => {
      if (!r.ok) return // offline or unreachable: keep what we have
      use(r.value)
      writePref(CATALOGUE_KEY, r.value)
    })
  }, [])

  const refresh = useCallback(async () => {
    if (!ONLINE || busy.current) return
    busy.current = true
    setStatus('loading')
    const r = await myOrders()
    busy.current = false
    if (r.ok) { setOrders(r.value); setStatus('ready'); setError(undefined) } else { setStatus('error'); setError(r.message) }
  }, [])

  const send = useCallback(async (design: Design, instructions: string) => {
    const r = await submitRequest(design, instructions)
    if (r.ok) await refresh()
    return r
  }, [refresh])

  const cancel = useCallback(async (reference: string) => {
    const r = await cancelOrder(reference)
    if (r.ok) await refresh()
    return r
  }, [refresh])

  const sendBasket = useCallback(async (pieces: { design: Design; quantity: number }[], instructions: string) => {
    const r = await submitBasket(pieces, instructions)
    if (r.ok) await refresh()
    return r
  }, [refresh])

  return { online: ONLINE, orders, status, error, refresh, send, sendBasket, cancel, catalogueVersion }
}
