import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'

// 通道 1 专用端口：前端 5170，后端 8080（见 pipeline/RUN_PROMPT.md 通道表）
const API = process.env.VITE_DEV_API || 'http://127.0.0.1:8080'

export default defineConfig({
  plugins: [vue()],
  server: {
    port: 5170,
    strictPort: true,
    host: '127.0.0.1',
    proxy: {
      '/api': { target: API, changeOrigin: true },
      '/uploads': { target: API, changeOrigin: true }
    }
  },
  preview: { port: 5170, strictPort: true },
  build: {
    outDir: 'dist',
    chunkSizeWarningLimit: 1800
  }
})
