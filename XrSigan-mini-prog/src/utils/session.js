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

function read() {
  const value = uni.getStorageSync(KEY)
  if (!value || typeof value !== 'object') return null
  if (value.cookie) return cookieSession(value)
  // 旧版本把令牌放在本地存储，升级后改走 Cookie，丢掉已保存的令牌
  if (value.token || value.refreshToken || value.user) {
    const migrated = cookieSession(value)
    uni.setStorageSync(KEY, migrated)
    return migrated
  }
  return null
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

export function saveSession({ expiresIn, user } = {}) {
  const ttl = (Number(expiresIn) || 0) * 1000
  const prev = read()
  write(cookieSession({
    expiresAt: ttl ? Date.now() + ttl : (prev && prev.expiresAt) || 0,
    buffer: Math.min(MAX_BUFFER_MS, (ttl || (prev && prev.buffer) || 0) / (ttl ? 10 : 1)),
    user: user || (prev && prev.user) || null,
  }))
}

export function saveUser(user) {
  const current = read()
  if (current) write({ ...current, user })
}

export function clearSession() {
  write(null)
}

export const sessionAdapter = {
  usesCookie: true,
  getToken: () => (read() ? COOKIE_SESSION : ''),
  getRefreshToken: () => (read() ? COOKIE_SESSION : ''),
  isExpiringSoon: () => {
    const s = read()
    return !!s && !!s.expiresAt && Date.now() >= s.expiresAt - s.buffer
  },
  save: saveSession,
  clear: clearSession,
}
