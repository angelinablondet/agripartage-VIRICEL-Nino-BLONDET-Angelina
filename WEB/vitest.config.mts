import { fileURLToPath } from 'node:url'
import react from '@vitejs/plugin-react'
import { defineConfig } from 'vitest/config'

export default defineConfig({
  plugins: [react()],
  resolve: {
    tsconfigPaths: true, // comprend les imports « @/lib/... » comme Next.js
    alias: {
      // 'server-only' refuse d'être importé hors de Next : en test on le remplace par un module vide
      'server-only': fileURLToPath(new URL('./test/vide.ts', import.meta.url)),
    },
  },
  test: { environment: 'jsdom' },
})
