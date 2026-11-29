/** A wavy round shape (n waves, 0–1 depth) in a 240×240 box, like Material 3 Expressive's cookie and sunny shapes. */
export function wavyShape(n: number, depth: number, start = -90): string {
  const steps = 360
  const points: string[] = []
  for (let i = 0; i < steps; i++) {
    const a = ((i / steps) * 360 + start) * (Math.PI / 180)
    const r = 100 * (1 - depth + depth * Math.cos(n * (a - (start * Math.PI) / 180)))
    points.push(`${(120 + r * Math.cos(a)).toFixed(1)},${(120 + r * Math.sin(a)).toFixed(1)}`)
  }
  return `M${points.join('L')}Z`
}
