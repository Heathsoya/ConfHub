import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'

// 默认后端端口 8081；本机端口被系统保留时可用 VITE_API_TARGET 覆盖。
const apiTarget = process.env.VITE_API_TARGET || 'http://localhost:8081'

export default defineConfig({
  plugins: [vue()],
  server: {
    port: 5173,
    proxy: {
      '/api': {
        target: apiTarget,
        changeOrigin: true
      }
    }
  }
})
