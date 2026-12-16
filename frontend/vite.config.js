import react from '@vitejs/plugin-react'
import { defineConfig, loadEnv } from 'vite'

// In development the Vite server forwards /api to the microservices, so the browser never needs
// CORS. In production nginx does the same job. The first matching route wins.
export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, process.cwd(), '')
  const forwardTo = (target) => ({ target, changeOrigin: true })
  return {
    plugins: [react()],
    server: {
      proxy: {
        '/api/players': forwardTo(env.VITE_PLAYERS_TARGET || 'http://localhost:8081'),
        '/api': forwardTo(env.VITE_API_TARGET || 'http://localhost:8080'),
      },
    },
    test: {
      environment: 'node',
      include: ['src/**/*.test.js'],
    },
  }
})
