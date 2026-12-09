// Runs the website's photo-check model (public/photocheck) in Node with TensorFlow.js's CPU backend, on plain
// test pictures, to check it loads and scores sensibly: node --test scripts/check-photocheck.mjs
import { test } from 'node:test'
import assert from 'node:assert/strict'
import { readFileSync } from 'node:fs'
import * as tf from '@tensorflow/tfjs-core'
import '@tensorflow/tfjs-backend-cpu'
import { loadGraphModel } from '@tensorflow/tfjs-converter'

const dir = new URL('../public/photocheck/', import.meta.url)
const json = JSON.parse(readFileSync(new URL('model.json', dir)))
const weights = Buffer.concat(json.weightsManifest[0].paths.map((p) => readFileSync(new URL(p, dir))))
await tf.setBackend('cpu')
const model = await loadGraphModel(tf.io.fromMemory({
  modelTopology: json.modelTopology, weightSpecs: json.weightsManifest[0].weights,
  weightData: weights.buffer.slice(weights.byteOffset, weights.byteOffset + weights.byteLength), format: json.format,
}))

/** Scores for a 224 × 224 picture drawn by [pixel] (x, y → [r, g, b] from 0 to 1). */
function scores(pixel) {
  const rgb = new Float32Array(224 * 224 * 3)
  for (let y = 0; y < 224; y++) for (let x = 0; x < 224; x++) rgb.set(pixel(x, y), (y * 224 + x) * 3)
  return tf.tidy(() => Array.from(model.predict(tf.tensor4d(rgb, [1, 224, 224, 3])).dataSync()))
}

test('the model loads and gives five scores that add up to 1', () => {
  const s = scores(() => [0.5, 0.5, 0.5])
  assert.equal(s.length, 5)
  assert.ok(Math.abs(s.reduce((a, b) => a + b, 0) - 1) < 1e-3)
})

test('plain scenes are not flagged', () => {
  const landscape = scores((x, y) => (y < 140 ? [0.5, 0.75, 0.95] : [0.2, 0.55, 0.2]))
  const wood = scores((x, y) => { const g = 0.1 * Math.sin(x / 6 + y / 40); return [0.85 + g, 0.68 + g, 0.45 + g] })
  for (const s of [landscape, wood]) {
    console.log('drawings, hentai, neutral, porn, sexy:', s.map((v) => v.toFixed(3)).join(' '))
    assert.ok(s[1] + s[3] < 0.45 && s[4] < 0.85)
  }
})
