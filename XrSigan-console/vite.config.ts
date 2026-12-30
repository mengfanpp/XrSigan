import { fileURLToPath, URL } from 'node:url'
import { defineConfig, loadEnv } from 'vite'
import vue from '@vitejs/plugin-vue'
import tailwindcss from '@tailwindcss/vite'

// https://vite.dev/config/
export default defineConfig(({ mode }) => {
  // 空前缀：读取 DEV_*（仅 Node/vite.config 使用，不会打进前端包）
  const env = loadEnv(mode, process.cwd(), '')
  const proxyTarget = (env.DEV_PROXY_TARGET || 'http://localhost:8088').replace(/\/$/, '')
  const port = Number(env.DEV_SERVER_PORT || 5173)

  return {
    base: '/console/',
    plugins: [vue(), tailwindcss()],
    resolve: {
      alias: {
        '@': fileURLToPath(new URL('./src', import.meta.url)),
      },
    },
    server: {
      port,
      proxy: {
        '/api': {
          target: proxyTarget,
          changeOrigin: true,
          timeout: 600_000,
          proxyTimeout: 600_000,
          configure(proxy) {
            proxy.on('proxyRes', (proxyRes, _req, res) => {
              const ct = String(proxyRes.headers['content-type'] || '')
              if (ct.includes('text/event-stream')) {
                proxyRes.headers['cache-control'] = 'no-cache, no-transform'
                proxyRes.headers['x-accel-buffering'] = 'no'
                res.setHeader('Cache-Control', 'no-cache, no-transform')
                res.setHeader('X-Accel-Buffering', 'no')
              }
            })
          },
        },
        '/files': {
          target: proxyTarget,
          changeOrigin: true,
        },
        '/license': {
          target: proxyTarget,
          changeOrigin: true,
        },
      },
    },
  }
})
