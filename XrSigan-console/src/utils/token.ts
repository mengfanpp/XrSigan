import type { LoginResult, UserInfo } from '@/types/api'

const ACCESS_KEY = 'ws_admin_access_token'
const REFRESH_KEY = 'ws_admin_refresh_token'
const EXPIRES_AT_KEY = 'ws_admin_token_expires_at'
const USER_KEY = 'ws_admin_user'

export function getAccessToken(): string | null {
  return localStorage.getItem(ACCESS_KEY)
}

export function getRefreshToken(): string | null {
  return localStorage.getItem(REFRESH_KEY)
}

export function getStoredUser(): UserInfo | null {
  const raw = localStorage.getItem(USER_KEY)
  if (!raw) return null
  try {
    return JSON.parse(raw) as UserInfo
  } catch {
    return null
  }
}

export function isAccessTokenExpiringSoon(thresholdSeconds = 60): boolean {
  const expiresAt = Number(localStorage.getItem(EXPIRES_AT_KEY) || 0)
  if (!expiresAt) return false
  return Date.now() >= expiresAt - thresholdSeconds * 1000
}

export function saveLoginResult(result: LoginResult): void {
  localStorage.setItem(ACCESS_KEY, result.token)
  localStorage.setItem(REFRESH_KEY, result.refreshToken)
  const expiresInMs = (result.expiresIn || 0) * 1000
  localStorage.setItem(EXPIRES_AT_KEY, String(Date.now() + expiresInMs))
  if (result.user) {
    localStorage.setItem(USER_KEY, JSON.stringify(result.user))
  }
}

export function clearAuthStorage(): void {
  localStorage.removeItem(ACCESS_KEY)
  localStorage.removeItem(REFRESH_KEY)
  localStorage.removeItem(EXPIRES_AT_KEY)
  localStorage.removeItem(USER_KEY)
}
