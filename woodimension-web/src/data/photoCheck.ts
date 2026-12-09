/**
 * Checks a photo for inappropriate content, entirely in this browser: the photo is never sent anywhere to be checked.
 *
 * The same open image classifier as the Android app (nsfw_model by GantMan, MIT licence; its 4 MB web version is in
 * public/photocheck and comes from this site, not a third party), run with TensorFlow.js. It sorts a picture into
 * drawings, hentai, neutral, porn and sexy, and catches nudity and sexual content. It does NOT recognise violence,
 * hate symbols or hateful words: Woodimension's staff check every photo before anything is engraved.
 *
 * TensorFlow.js is loaded only when someone adds a photo, so the rest of the site stays small.
 */
export type PhotoCheckResult = { ok: true } | { ok: false; reason: string }

const SIZE = 224
const HENTAI = 1
const PORN = 3
const SEXY = 4
/** The same limits as the app (PhotoCheck.kt). */
export const EXPLICIT_LIMIT = 0.45
export const REVEALING_LIMIT = 0.85

/** The decision from the model's scores (each: drawings, hentai, neutral, porn, sexy). Blocks if any view is inappropriate. */
export function decide(all: number[][]): PhotoCheckResult {
  if (all.some((s) => s[PORN] + s[HENTAI] >= EXPLICIT_LIMIT)) return { ok: false, reason: 'This photo looks like it shows nudity or sexual content, so it can’t be engraved.' }
  if (all.some((s) => s[SEXY] >= REVEALING_LIMIT)) return { ok: false, reason: 'This photo looks too revealing to engrave. Please choose another photo.' }
  return { ok: true }
}

type Model = { predict: (input: unknown) => unknown }
let modelPromise: Promise<{ tf: typeof import('@tensorflow/tfjs-core'); model: Model }> | null = null

async function load() {
  if (!modelPromise) {
    modelPromise = (async () => {
      const tf = await import('@tensorflow/tfjs-core')
      await import('@tensorflow/tfjs-backend-cpu')
      await import('@tensorflow/tfjs-backend-webgl')
      // WebGL is much faster; the CPU is the fallback where WebGL isn't available.
      if (!(await tf.setBackend('webgl').catch(() => false))) await tf.setBackend('cpu')
      await tf.ready()
      const { loadGraphModel } = await import('@tensorflow/tfjs-converter')
      const model = (await loadGraphModel(new URL('photocheck/model.json', document.baseURI).href)) as unknown as Model
      return { tf, model }
    })().catch((error) => { modelPromise = null; throw error })
  }
  return modelPromise
}

/** The model's scores for one view of the image, squashed to 224 × 224. */
function scores(tf: typeof import('@tensorflow/tfjs-core'), model: Model, source: CanvasImageSource, sx: number, sy: number, sw: number, sh: number): number[] {
  const canvas = document.createElement('canvas')
  canvas.width = SIZE
  canvas.height = SIZE
  const ctx = canvas.getContext('2d', { willReadFrequently: true })!
  ctx.drawImage(source, sx, sy, sw, sh, 0, 0, SIZE, SIZE)
  const pixels = ctx.getImageData(0, 0, SIZE, SIZE).data
  const rgb = new Float32Array(SIZE * SIZE * 3)
  // RGB from 0 to 1, as the model was trained.
  for (let i = 0, j = 0; i < pixels.length; i += 4, j += 3) {
    rgb[j] = pixels[i] / 255
    rgb[j + 1] = pixels[i + 1] / 255
    rgb[j + 2] = pixels[i + 2] / 255
  }
  return tf.tidy(() => {
    const out = model.predict(tf.tensor4d(rgb, [1, SIZE, SIZE, 3])) as import('@tensorflow/tfjs-core').Tensor
    return Array.from(out.dataSync())
  })
}

/** Is [image] fine to engrave? Looks at the whole picture and at its middle. If the check can't run, the photo isn't used. */
export async function checkPhoto(image: ImageBitmap | HTMLCanvasElement): Promise<PhotoCheckResult> {
  try {
    const { tf, model } = await load()
    const w = image.width
    const h = image.height
    const side = Math.min(w, h)
    return decide([scores(tf, model, image, 0, 0, w, h), scores(tf, model, image, (w - side) / 2, (h - side) / 2, side, side)])
  } catch {
    return { ok: false, reason: 'The photo couldn’t be checked, so it can’t be used. Check your connection and try again (the check runs in this browser).' }
  }
}
