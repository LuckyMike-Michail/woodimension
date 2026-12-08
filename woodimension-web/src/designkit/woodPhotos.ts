import type { Design } from '../data/design'

/**
 * Photos of real Woodimension pieces, used as the wood in the preview (WoodPhotos.kt in the app). Each one is the
 * empty face of a real piece, straightened to its exact outline (12 px per mm), with everything outside the wood
 * filled with its own grain. Only photographed shapes have one; the rest keep the drawn wood.
 */
export function woodPhoto(design: Partial<Design>): string | undefined {
  if (design.category !== 'keychain' || design.shape !== 'tag' || (design.wood && design.wood !== 'birch')) return undefined
  return `./wood/wood_tag_${design.pieceSize ?? 'medium'}.webp`
}
