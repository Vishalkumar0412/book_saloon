import tailwindcss from '@tailwindcss/vite'
import react from '@vitejs/plugin-react'
import { defineConfig } from 'vite'

export default defineConfig({
  plugins: [react(), tailwindcss()],
  // The backend allows requests only from this port (CORS), so fail instead of picking another one
  server: { port: 5173, strictPort: true },
})
