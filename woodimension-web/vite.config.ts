import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'
import { VitePWA } from 'vite-plugin-pwa'

export default defineConfig({
  base: './',
  plugins: [
    react(),
    VitePWA({
      registerType: 'autoUpdate',
      // The manifest is hand-written in public/manifest.webmanifest.
      manifest: false,
      includeAssets: ['favicon.svg', 'icon.svg', 'icon-192.png', 'icon-512.png', 'icon-maskable-512.png', 'apple-touch-icon.png', 'manifest.webmanifest'],
      workbox: {
        navigateFallback: 'index.html',
        cleanupOutdatedCaches: true,
        // Only the Latin font subsets are precached; other subsets load on demand.
        globPatterns: ['**/*.{js,css,html}', '**/*latin*.woff2'],
      },
    }),
  ],
})
