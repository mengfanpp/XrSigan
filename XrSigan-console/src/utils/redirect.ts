/** 仅允许同站相对路径，拒绝 //evil、协议相对 URL、绝对 URL */
export function safeInternalPath(path: string | null | undefined, fallback: string): string {
  if (!path) return fallback
  const value = path.trim()
  if (!value.startsWith('/')) return fallback
  if (value.startsWith('//')) return fallback
  if (value.includes('://')) return fallback
  if (value === '/login' || value.startsWith('/login?') || value.startsWith('/login/')) {
    return fallback
  }
  if (value === '/no-access') return fallback
  return value
}
