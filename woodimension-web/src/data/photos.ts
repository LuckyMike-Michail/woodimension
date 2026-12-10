import { useEffect, useState } from 'react'
import { loadLocal, saveLocal, deleteLocal, localKeys } from '../storage'
import { checkPhoto, type PhotoCheckResult } from './photoCheck'
import { ORDERS_EMAIL } from './mailboxes'
import type { PhotoCrop } from './design'
import { placePhoto } from '../designkit/photoBox'

/**
 * The customer's own photos for Creative Studio, kept ONLY in this browser (IndexedDB) and never uploaded: a request
 * says only that the design has a photo, and the customer sends the photo to Woodimension themselves. Like the app
 * (DesignPhotos.kt). Every photo is redrawn as a plain JPEG, which drops its hidden details (location, camera, time).
 */
export const MAX_SIDE = 1600
const PREFIX = 'photo:'
const ORDER_PREFIX = 'orderphoto:'
const urls = new Map<string, string>()

export const isPhotoId = (id: string) => /^[a-z0-9-]{8,64}$/i.test(id)

/** Reads a picked file upright, at most MAX_SIDE across, checks it, and keeps it. Returns its id, or why it can't be used. */
export async function addPhoto(file: File): Promise<{ id: string } | { problem: string }> {
  let bitmap: ImageBitmap
  try {
    bitmap = await createImageBitmap(file, { imageOrientation: 'from-image' })
  } catch {
    return { problem: 'That photo couldn’t be opened. Try another one (JPEG, PNG, WebP or HEIC where your browser supports it).' }
  }
  const scale = Math.min(1, MAX_SIDE / Math.max(bitmap.width, bitmap.height))
  const canvas = document.createElement('canvas')
  canvas.width = Math.max(1, Math.round(bitmap.width * scale))
  canvas.height = Math.max(1, Math.round(bitmap.height * scale))
  canvas.getContext('2d')!.drawImage(bitmap, 0, 0, canvas.width, canvas.height)
  bitmap.close()
  const result: PhotoCheckResult = await checkPhoto(canvas)
  if (!result.ok) return { problem: result.reason }
  const blob = await new Promise<Blob | null>((resolve) => canvas.toBlob(resolve, 'image/jpeg', 0.9))
  if (!blob) return { problem: 'The photo couldn’t be kept in this browser.' }
  const id = crypto.randomUUID ? crypto.randomUUID() : `${Date.now()}-${Math.random().toString(36).slice(2, 10)}`
  return (await saveLocal(PREFIX + id, blob)) ? { id } : { problem: 'The photo couldn’t be kept in this browser. Is its storage full or blocked?' }
}

async function objectUrl(key: string): Promise<string | null> {
  const cached = urls.get(key)
  if (cached) return cached
  const blob = await loadLocal<Blob | null>(key, null)
  if (!(blob instanceof Blob)) return null
  const url = URL.createObjectURL(blob)
  urls.set(key, url)
  return url
}

/** A photo's address for drawing (null while loading, or if it's gone). */
export function usePhotoUrl(id: string | undefined): string | null {
  const [url, setUrl] = useState<string | null>(null)
  useEffect(() => {
    let live = true
    setUrl(null)
    if (id && isPhotoId(id)) void objectUrl(PREFIX + id).then((u) => { if (live) setUrl(u) })
    return () => { live = false }
  }, [id])
  return url
}

/** A photo's address and pixel size, for drawing it cropped (null while loading, or if it's gone). */
export function usePhoto(id: string | undefined): { url: string; w: number; h: number } | null {
  const url = usePhotoUrl(id)
  const [size, setSize] = useState<{ url: string; w: number; h: number } | null>(null)
  useEffect(() => {
    if (!url) { setSize(null); return }
    let live = true
    const img = new Image()
    img.onload = () => { if (live) setSize({ url, w: img.naturalWidth, h: img.naturalHeight }) }
    img.src = url
    return () => { live = false }
  }, [url])
  return size && size.url === url ? size : null
}

export async function photoExists(id: string): Promise<boolean> {
  return isPhotoId(id) && (await loadLocal<Blob | null>(PREFIX + id, null)) instanceof Blob
}

/** Deletes photos no saved design uses ([inUse]) and that weren't added in this visit ([recent]). */
export async function cleanUpPhotos(inUse: Set<string>, recent: Set<string>) {
  for (const key of await localKeys(PREFIX)) {
    const id = key.slice(PREFIX.length)
    if (!inUse.has(id) && !recent.has(id)) {
      await deleteLocal(key)
      const url = urls.get(key)
      if (url) { URL.revokeObjectURL(url); urls.delete(key) }
    }
  }
}

/** One photo to keep with a request: which side, the photo, its crop and the shape (width / height) of its space. */
export interface OrderPhoto { side: 'front' | 'back'; id: string; crop: PhotoCrop; aspect: number; piece?: number }

/**
 * Keeps the design's photos with request [reference], as cropped: exactly the shape of their space on the piece (the
 * green box in Studio's engraving file), white where zoomed out. Changing the design later doesn't change them.
 */
export async function keepForOrder(reference: string, photos: OrderPhoto[]) {
  for (const { side, id, crop, aspect, piece = 0 } of photos) {
    const key = piece ? `${ORDER_PREFIX}${reference}:p${piece}:${side}` : `${ORDER_PREFIX}${reference}:${side}`
    if (!id || !isPhotoId(id)) continue
    const blob = await loadLocal<Blob | null>(PREFIX + id, null)
    if (!(blob instanceof Blob)) continue
    try {
      const bitmap = await createImageBitmap(blob)
      const canvas = document.createElement('canvas')
      canvas.width = aspect >= 1 ? MAX_SIDE : Math.max(1, Math.round(MAX_SIDE * aspect))
      canvas.height = aspect >= 1 ? Math.max(1, Math.round(MAX_SIDE / aspect)) : MAX_SIDE
      const ctx = canvas.getContext('2d')!
      ctx.fillStyle = '#fff'
      ctx.fillRect(0, 0, canvas.width, canvas.height)
      const p = placePhoto(crop, bitmap.width, bitmap.height, { x: 0, y: 0, w: canvas.width, h: canvas.height })
      ctx.drawImage(bitmap, p.x, p.y, p.w, p.h)
      bitmap.close()
      const out = await new Promise<Blob | null>((resolve) => canvas.toBlob(resolve, 'image/jpeg', 0.92))
      if (out) await saveLocal(key, out)
    } catch {
      // Kept as it is if it can't be cropped here.
      await saveLocal(key, blob)
    }
  }
}

/** The photos kept with request [reference], as files to send. */
export async function orderPhotos(reference: string): Promise<File[]> {
  const files: File[] = []
  for (const key of (await localKeys(`${ORDER_PREFIX}${reference}:`)).sort()) {
    const blob = await loadLocal<Blob | null>(key, null)
    const [, , piece, side] = key.match(/:(p(\d+):)?(front|back)$/) ?? []
    const label = `${piece ? ` piece ${Number(piece) + 1}` : ''} ${side ?? 'front'}`
    if (blob instanceof Blob) files.push(new File([blob], `Woodimension photo ${reference}${label}.jpg`, { type: 'image/jpeg' }))
  }
  return files
}

/**
 * Sends a request's photos to Woodimension, from the customer's own device: the share sheet (phones), where it can
 * share files, or else downloads the photos and opens the email app addressed to the orders mailbox to attach them.
 */
export async function sendOrderPhotos(reference: string, files: File[]): Promise<'shared' | 'downloaded' | 'cancelled'> {
  const subject = `Photo for Woodimension request ${reference}`
  const text = `The photo for my request ${reference}. Please send to ${ORDERS_EMAIL}.`
  if (navigator.canShare?.({ files })) {
    try {
      await navigator.share({ files, title: subject, text })
      return 'shared'
    } catch {
      return 'cancelled'
    }
  }
  for (const f of files) {
    const url = URL.createObjectURL(f)
    const a = document.createElement('a')
    a.href = url
    a.download = f.name
    a.style.display = 'none'
    document.body.appendChild(a)
    a.click()
    setTimeout(() => { a.remove(); URL.revokeObjectURL(url) }, 30_000)
  }
  location.href = `mailto:${ORDERS_EMAIL}?subject=${encodeURIComponent(subject)}&body=${encodeURIComponent(`The photo for my request ${reference} is attached.`)}`
  return 'downloaded'
}
