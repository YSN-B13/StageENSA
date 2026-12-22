import { defineConfig } from 'vite'

export default defineConfig({
  base: '/stageensa/',
  server: {
    proxy: {
      '/stageensa/api': { target: 'http://localhost:8080', changeOrigin: false },
    },
  },
})
