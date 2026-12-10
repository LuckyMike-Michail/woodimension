import type { PieceData } from './data'
import { PHOTO_SIZES, type Design, type PhotoCrop } from '../data/design'

/** Where the front photo sits, in mm (photoBox in the app's DesignGeometry.kt): on the text's spot, as wide as the text may run. */
export function photoBox(piece: PieceData, photoSize: Design['photoSize']) {
  const f = PHOTO_SIZES.find((s) => s.id === photoSize)?.fraction ?? 0.75
  const cx = piece.text.x
  const cy = piece.text.y
  const maxH = 2 * Math.min(cy, piece.heightMm - cy) * 0.88
  const w = piece.text.maxWidthMm * f
  const h = Math.min(piece.heightMm * 0.8, maxH) * f
  return { x: cx - w / 2, y: cy - h / 2, w, h }
}

/** The space opposite the logo on a personalised keychain back, in mm, or null. */
export function backPhotoBox(piece: PieceData, logoSide: string) {
  const c = piece.back?.custom[logoSide]?.content
  return c ? { x: c[0], y: c[1], w: c[2] - c[0], h: c[3] - c[1] } : null
}

/** Where the whole photo is drawn so [crop] fills the space (PhotoCrop.place in the app); clip to the space. */
export function placePhoto(crop: PhotoCrop, photoW: number, photoH: number, box: { x: number; y: number; w: number; h: number }) {
  const scale = Math.max(box.w / photoW, box.h / photoH) * crop.zoom
  const w = photoW * scale
  const h = photoH * scale
  return { x: box.x + box.w / 2 - crop.x * w, y: box.y + box.h / 2 - crop.y * h, w, h }
}

/** The zoom that shows the whole photo inside a space of [aspect] (width / height). */
export function fitZoom(photoW: number, photoH: number, aspect: number) {
  const a = photoW / photoH
  return Math.max(0.05, Math.min(1, Math.min(aspect / a, a / aspect)))
}
