const KEY = 'xrsigan:session'
const MAX_BUFFER_MS = 5 * 60 * 1000
const listeners = []

function read() {
  const value = uni.getStorageSync(KEY)
  return value && value.token ? value : null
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

export function saveSession({ token, refreshToken, expiresIn, user }) {
  const ttl = (Number(expiresIn) || 0) * 1000
  const prev = read()
  write({
    token,
    refreshToken: refreshToken || '',
    expiresAt: ttl ? Date.now() + ttl : 0,
    // 令牌有效期很短时，按十分之一提前刷新
    buffer: Math.min(MAX_BUFFER_MS, ttl / 10),
    user: user || (prev && prev.user) || null,
  })
}

export function saveUser(user) {
  const current = read()
  if (current) write({ ...current, user })
}

export function clearSession() {
  write(null)
}

export const sessionAdapter = {
  getToken: () => (read() || {}).token || '',
  getRefreshToken: () => (read() || {}).refreshToken || '',
  isExpiringSoon: () => {
    const s = read()
    return !!s && !!s.expiresAt && !!s.refreshToken && Date.now() >= s.expiresAt - s.buffer
  },
  save: saveSession,
  clear: clearSession,
}
