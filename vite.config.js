import { fileURLToPath, URL } from 'node:url'
import process from 'node:process'

import { defineConfig, loadEnv } from 'vite'
import vue from '@vitejs/plugin-vue'
import vueDevTools from 'vite-plugin-vue-devtools'

// https://vite.dev/config/
export default defineConfig(({ mode }) => {
  const target = process.env.VITE_BACKEND_TARGET || loadEnv(mode, '.', 'VITE_').VITE_BACKEND_TARGET || 'http://127.0.0.1:18081'
  const proxy = Object.fromEntries(['/api', '/uploads', '/login/'].map((path) => [path, target]))
  return {
    server: { proxy },
    preview: { proxy },
    plugins: [vue(), vueDevTools()],
    resolve: {
      alias: {
        '@': fileURLToPath(new URL('./src', import.meta.url)),
      },
    },
  }
})
