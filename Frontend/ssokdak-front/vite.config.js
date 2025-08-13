import { defineConfig, loadEnv } from 'vite'
import vue from '@vitejs/plugin-vue'
import dotenv from 'dotenv'

// https://vite.dev/config/
export default defineConfig(({ mode }) => {
  // Load environment variables using both dotenv and Vite's loadEnv
  dotenv.config()
  const env = loadEnv(mode, process.cwd(), "")

  return {
    plugins: [vue()],
    define: {
      'process.env': dotenv.config().parsed
    },
    server: {
      proxy: {
        "/api": {
          target: env.VITE_API_BASE_URL,
          changeOrigin: true,
          secure: false
        },
        "/audio": {
          target: env.VITE_API_BASE_URL,
          changeOrigin: true,
          secure: false
        }
      }
    }
  }
})
