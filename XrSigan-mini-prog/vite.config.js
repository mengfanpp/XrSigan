import fs from 'node:fs'
import path from 'node:path'
import { defineConfig, loadEnv } from 'vite'
import uni from '@dcloudio/vite-plugin-uni'

// 把环境变量里的 AppID 写进构建产物，manifest.json 里不必保存个人配置
function weixinAppId(appid) {
  return {
    name: 'xrsigan-weixin-appid',
    enforce: 'post',
    writeBundle(options) {
      const file = path.join(options.dir || '', 'project.config.json')
      if (!appid || !fs.existsSync(file)) return
      const config = JSON.parse(fs.readFileSync(file, 'utf8'))
      config.appid = appid
      fs.writeFileSync(file, JSON.stringify(config, null, 2))
    },
  }
}

export default defineConfig(({ mode, command }) => {
  const env = loadEnv(mode, process.cwd(), '')
  const isWeixin = process.env.UNI_PLATFORM === 'mp-weixin'

  if (isWeixin && command === 'build' && mode === 'production' && !env.VITE_MP_API_BASE_URL) {
    throw new Error(
      '缺少 VITE_MP_API_BASE_URL：请在 .env.production.local 中填写微信小程序访问的后端地址（HTTPS）',
    )
  }
  if (command === 'build' && mode === 'production' && env.VITE_MP_API_BASE_URL
      && !env.VITE_MP_API_BASE_URL.startsWith('https://')) {
    throw new Error('生产环境 VITE_MP_API_BASE_URL 必须使用 HTTPS')
  }

  const target = (env.DEV_PROXY_TARGET || 'http://localhost:8088').replace(/\/$/, '')
  return {
    plugins: [uni.default ? uni.default() : uni(), isWeixin && weixinAppId(env.VITE_MP_WEIXIN_APPID)],
    server: {
      port: Number(env.DEV_SERVER_PORT || 5174),
      proxy: {
        '/api': { target, changeOrigin: true },
        '/files': { target, changeOrigin: true },
        '/links': { target, changeOrigin: true },
        '/sitemap': { target, changeOrigin: true },
      },
    },
  }
})
