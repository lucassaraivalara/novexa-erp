import react from '@vitejs/plugin-react'
import { defineConfig } from 'vite'
import { resolve } from 'node:path'
import { readFileSync } from 'node:fs'

const testCacheRoot = process.env.NOVEXA_TEST_CACHE_DIR
const { version } = JSON.parse(readFileSync(new URL('./package.json', import.meta.url), 'utf8')) as { version: string }

// https://vite.dev/config/
export default defineConfig({
  plugins: [react()],
  define: {
    'import.meta.env.VITE_APP_VERSION': JSON.stringify(version),
  },
  ...(testCacheRoot ? {
    cacheDir: resolve(testCacheRoot, `vite-${process.pid}`),
    server: { hmr: false },
  } : {}),
})
