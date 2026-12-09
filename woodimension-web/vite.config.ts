import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'
import { VitePWA } from 'vite-plugin-pwa'

export default defineConfig({
  base: './',
  plugins: [
    react(),
    {
      // Only when developing against the local Firebase emulators (VITE_USE_EMULATOR=1): let the page reach them.
      // A normal build never includes these addresses.
      name: 'emulator-csp',
      transformIndexHtml: (html) => (process.env.VITE_USE_EMULATOR === '1' ? html.replace("connect-src 'self'", "connect-src 'self' http://127.0.0.1:8080 http://127.0.0.1:9099") : html),
    },
    VitePWA({
      registerType: 'autoUpdate',
      // The manifest is hand-written in public/manifest.webmanifest.
      manifest: false,
      includeAssets: ['favicon-32.png', 'favicon-48.png', 'icon-192.png', 'icon-512.png', 'icon-maskable-512.png', 'apple-touch-icon.png', 'manifest.webmanifest'],
      workbox: {
        navigateFallback: 'index.html',
        cleanupOutdatedCaches: true,
        // Only the Latin font subsets are precached; other subsets load on demand.
        // The real-wood photos too, so Creative Studio shows them offline.
        globPatterns: ['**/*.{js,css,html}', '**/*latin*.woff2', 'wood/*.webp'],
        // The photo-check model (4 MB) is fetched only when someone adds a photo, then kept for next time and offline.
        runtimeCaching: [{ urlPattern: /\/photocheck\//, handler: 'CacheFirst', options: { cacheName: 'photocheck' } }],
      },
    }),
  ],
})
