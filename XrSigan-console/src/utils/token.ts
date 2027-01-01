import type { LoginResult, UserInfo } from '@/types/api'

const USER_KEY = 'ws_admin_user'
const SESSION_KEY = 'ws_admin_session'

export function getAccessToken(): string | null {
  return null
}

export function getRefreshToken(): string | null {
  return null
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

export function hasSessionHint(): boolean {
  return localStorage.getItem(SESSION_KEY) === '1'
}

export function isAccessTokenExpiringSoon(_thresholdSeconds = 60): boolean {
  return false
}

export function saveLoginResult(result: LoginResult): void {
  localStorage.setItem(SESSION_KEY, '1')
  if (result.user) {
    localStorage.setItem(USER_KEY, JSON.stringify(result.user))
  }
}

export function clearAuthStorage(): void {
  localStorage.removeItem(SESSION_KEY)
  localStorage.removeItem(USER_KEY)
  localStorage.removeItem('ws_admin_access_token')
  localStorage.removeItem('ws_admin_refresh_token')
  localStorage.removeItem('ws_admin_token_expires_at')
}
