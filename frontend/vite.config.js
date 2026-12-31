import react from '@vitejs/plugin-react'
import { defineConfig, loadEnv } from 'vite'

// In development the Vite server forwards /api to the microservices, so the browser never needs
// CORS. In production nginx does the same job. The first matching route wins. /ws is a WebSocket.
export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, process.cwd(), '')
  const forwardTo = (target) => ({ target, changeOrigin: true })
  return {
    plugins: [react()],
    server: {
      proxy: {
        '/api/auth': forwardTo(env.VITE_AUTH_TARGET || 'http://localhost:8082'),
        '/api/rooms': forwardTo(env.VITE_ROOMS_TARGET || 'http://localhost:8083'),
        '/api/history': forwardTo(env.VITE_HISTORY_TARGET || 'http://localhost:8084'),
        '/api': forwardTo(env.VITE_API_TARGET || 'http://localhost:8080'),
        '/ws': { ...forwardTo(env.VITE_REALTIME_TARGET || 'ws://localhost:8085'), ws: true },
      },
    },
    test: {
      environment: 'node',
      include: ['src/**/*.test.js'],
    },
  }
})
