import qrcode from 'qrcode-generator'
import { useMemo } from 'react'

/** A QR code drawn as crisp SVG squares (black on white), with the standard quiet border. Nothing leaves the browser. */
export function QrCode({ text, label, className }: { text: string; label: string; className?: string }) {
  const { size, path } = useMemo(() => {
    const qr = qrcode(0, 'H')
    qr.addData(text)
    qr.make()
    const n = qr.getModuleCount()
    const margin = 4
    let d = ''
    for (let r = 0; r < n; r++) for (let c = 0; c < n; c++) if (qr.isDark(r, c)) d += `M${c + margin} ${r + margin}h1v1h-1z`
    return { size: n + margin * 2, path: d }
  }, [text])
  return (
    <svg className={className} viewBox={`0 0 ${size} ${size}`} role="img" aria-label={label} shapeRendering="crispEdges">
      <rect width={size} height={size} fill="#fff" />
      <path d={path} fill="#000" />
    </svg>
  )
}
