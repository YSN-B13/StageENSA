import { defineConfig } from 'vite'

export default defineConfig({
  base: './',
  server: {
    proxy: {
      '/api': {
        target: process.env.STAGEENSA_VITE_BACKEND ?? 'http://localhost:8080',
        rewrite: path => `${process.env.SERVER_CONTEXT_PATH ?? ''}${path}`,
      },
    },
  },
})
