import { useEffect, useState } from 'react'
import { readPref, writePref } from '../storage'

/** The basket (like the app's BasketStore): saved designs to send together as one request. Kept in this browser. */
export interface BasketLine { id: string; quantity: number }
export const MAX_PIECES = 10
export const MAX_QUANTITY = 20
const KEY = 'basket'
const EVENT = 'woodimension-basket'

export const readBasket = (): BasketLine[] => {
  const raw = readPref<unknown>(KEY, [])
  return Array.isArray(raw)
    ? raw.filter((l): l is BasketLine => !!l && typeof l.id === 'string').map((l) => ({ id: l.id, quantity: Math.min(MAX_QUANTITY, Math.max(1, Math.round(Number(l.quantity) || 1))) }))
    : []
}
function write(lines: BasketLine[]) {
  writePref(KEY, lines)
  dispatchEvent(new Event(EVENT))
}
/** Adds a design (or one more of it). False if the basket is full. */
export function addToBasket(id: string): boolean {
  const lines = readBasket()
  const found = lines.find((l) => l.id === id)
  if (found) { write(lines.map((l) => (l.id === id ? { ...l, quantity: Math.min(MAX_QUANTITY, l.quantity + 1) } : l))); return true }
  if (lines.length >= MAX_PIECES) return false
  write([...lines, { id, quantity: 1 }])
  return true
}
export const setBasketQuantity = (id: string, quantity: number) =>
  write(readBasket().map((l) => (l.id === id ? { ...l, quantity: Math.min(MAX_QUANTITY, Math.max(1, quantity)) } : l)))
export const removeFromBasket = (id: string) => write(readBasket().filter((l) => l.id !== id))
export const clearBasket = () => write([])

export function useBasket(): BasketLine[] {
  const [lines, setLines] = useState(readBasket)
  useEffect(() => {
    const update = () => setLines(readBasket())
    addEventListener(EVENT, update)
    return () => removeEventListener(EVENT, update)
  }, [])
  return lines
}
