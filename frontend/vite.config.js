import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'

// Vite запускає React UI на http://localhost:5173.
// Запити до /api та зображення /images перенаправляються на Spring Boot.
export default defineConfig({
  plugins: [react()],
  server: {
    port: 5173,
    proxy: {
      '/api': 'http://localhost:8080',
      '/images': 'http://localhost:8080',
    },
  },
})
