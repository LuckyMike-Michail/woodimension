// Runs src/designkit/check.ts in headless Chrome (or Edge) and fails if the website's engraving text layout differs
// from the app's. Starts the Vite dev server itself. Usage: npm run check:design
import { spawn } from 'node:child_process'
import { existsSync } from 'node:fs'

const browsers = [
  'C:/Program Files/Google/Chrome/Application/chrome.exe',
  'C:/Program Files (x86)/Microsoft/Edge/Application/msedge.exe',
  '/usr/bin/google-chrome', '/usr/bin/chromium',
]
const browser = browsers.find(existsSync)
if (!browser) { console.error('No Chrome or Edge found.'); process.exit(2) }

const PORT = 5181, DEBUG = 9241
const vite = spawn(process.execPath, ['node_modules/vite/bin/vite.js', '--port', String(PORT), '--strictPort', '--host', '127.0.0.1'], { stdio: 'ignore' })
const chrome = spawn(browser, ['--headless=new', `--remote-debugging-port=${DEBUG}`, '--no-first-run', '--user-data-dir=' + (process.env.TEMP || '/tmp') + '/wd-design-check', 'about:blank'], { stdio: 'ignore' })
const stop = (code) => { vite.kill(); chrome.kill(); process.exit(code) }
const sleep = (ms) => new Promise((r) => setTimeout(r, ms))

try {
  let target
  for (let i = 0; i < 60 && !target; i++) {
    await sleep(500)
    try { target = (await (await fetch(`http://127.0.0.1:${DEBUG}/json`)).json()).find((t) => t.type === 'page') } catch {}
  }
  for (let i = 0; i < 60; i++) { try { if ((await fetch(`http://127.0.0.1:${PORT}/design-check.html`)).ok) break } catch {} await sleep(500) }
  const ws = new WebSocket(target.webSocketDebuggerUrl)
  await new Promise((r) => ws.addEventListener('open', r))
  let id = 0
  const call = (method, params = {}) => new Promise((resolve) => {
    const my = ++id
    const onMessage = (e) => { const m = JSON.parse(e.data); if (m.id === my) { ws.removeEventListener('message', onMessage); resolve(m.result) } }
    ws.addEventListener('message', onMessage)
    ws.send(JSON.stringify({ id: my, method, params }))
  })
  await call('Page.navigate', { url: `http://127.0.0.1:${PORT}/design-check.html` })
  let result
  for (let i = 0; i < 120 && !result; i++) {
    await sleep(500)
    const r = await call('Runtime.evaluate', { expression: 'JSON.stringify(window.__designCheck || null)', returnByValue: true })
    result = r?.result?.value && JSON.parse(r.result.value)
  }
  if (!result) { console.error('The check page never finished.'); stop(1) }
  console.log(`${result.total} samples, ${result.failures.length} differences`)
  result.failures.slice(0, 40).forEach((f) => console.log('  ' + f))
  stop(result.failures.length ? 1 : 0)
} catch (e) { console.error(e); stop(1) }
