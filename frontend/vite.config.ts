import react from '@vitejs/plugin-react'
import { defineConfig } from 'vite'
import { resolve } from 'node:path'

const testCacheRoot = process.env.NOVEXA_TEST_CACHE_DIR

// https://vite.dev/config/
export default defineConfig({
  plugins: [react()],
  ...(testCacheRoot ? {
    cacheDir: resolve(testCacheRoot, `vite-${process.pid}`),
    server: { hmr: false },
  } : {}),
})
