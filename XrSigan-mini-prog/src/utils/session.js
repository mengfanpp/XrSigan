const KEY = 'xrsigan:session'
const MAX_BUFFER_MS = 5 * 60 * 1000
const listeners = []

/** Cookie 会话占位，请求时不写入 Authorization */
export const COOKIE_SESSION = 'cookie-session'

function cookieSession(value) {
  return {
    cookie: true,
    expiresAt: Number(value && value.expiresAt) || 0,
    buffer: Number(value && value.buffer) || 0,
    user: (value && value.user) || null,
  }
}

function tokenSession(value) {
  return {
    token: value.token,
    refreshToken: value.refreshToken,
    expiresAt: Number(value.expiresAt) || 0,
    buffer: Number(value.buffer) || 0,
    user: value.user || null,
  }
}

function expiry(expiresIn, prev) {
  const ttl = (Number(expiresIn) || 0) * 1000
  return {
    expiresAt: ttl ? Date.now() + ttl : (prev && prev.expiresAt) || 0,
    buffer: Math.min(MAX_BUFFER_MS, (ttl || (prev && prev.buffer) || 0) / (ttl ? 10 : 1)),
  }
}

function read() {
  const value = uni.getStorageSync(KEY)
  if (!value || typeof value !== 'object') return null
  // #ifdef MP-WEIXIN
  // 微信开发者工具和真机对跨域 HttpOnly Cookie 不稳定，登录后改用响应体里的令牌
  if (value.token && value.refreshToken) return tokenSession(value)
  if (value.cookie || value.token || value.refreshToken || value.user) {
    uni.removeStorageSync(KEY)
  }
  return null
  // #endif
  // #ifndef MP-WEIXIN
  if (value.cookie) return cookieSession(value)
  // 旧版本把令牌放在本地存储，升级后改走 Cookie，丢掉已保存的令牌
  if (value.token || value.refreshToken || value.user) {
    const migrated = cookieSession(value)
    uni.setStorageSync(KEY, migrated)
    return migrated
  }
  return null
  // #endif
}

function write(value) {
  if (value) uni.setStorageSync(KEY, value)
  else uni.removeStorageSync(KEY)
  listeners.forEach((fn) => fn(value))
}

export function getSession() {
  return read()
}

export function onSessionChange(fn) {
  listeners.push(fn)
}

export function saveSession(payload = {}) {
  const prev = read()
  const times = expiry(payload.expiresIn, prev)
  const user = payload.user || (prev && prev.user) || null
  // #ifdef MP-WEIXIN
  const token = payload.token || (prev && prev.token) || ''
  const refreshToken = payload.refreshToken || (prev && prev.refreshToken) || ''
  if (!token || !refreshToken) {
    write(null)
    return
  }
  write({ token, refreshToken, ...times, user })
  // #endif
  // #ifndef MP-WEIXIN
  write(cookieSession({ ...times, user }))
  // #endif
}

export function saveUser(user) {
  const current = read()
  if (current) write({ ...current, user })
}

export function clearSession() {
  write(null)
}

export const sessionAdapter = {
  // #ifdef MP-WEIXIN
  usesCookie: false,
  getToken: () => {
    const session = read()
    return (session && session.token) || ''
  },
  getRefreshToken: () => {
    const session = read()
    return (session && session.refreshToken) || ''
  },
  // #endif
  // #ifndef MP-WEIXIN
  usesCookie: true,
  getToken: () => (read() ? COOKIE_SESSION : ''),
  getRefreshToken: () => (read() ? COOKIE_SESSION : ''),
  // #endif
  isExpiringSoon: () => {
    const s = read()
    return !!s && !!s.expiresAt && Date.now() >= s.expiresAt - s.buffer
  },
  save: saveSession,
  clear: clearSession,
}
