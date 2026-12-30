const BOOTSTRAP_PAGE = '/license/bootstrap.html'

type LicenseStatus = {
  enabled?: boolean
  valid?: boolean
}

let enterpriseBackend = false

/** 最近一次检查是否确认后端为企业包 */
export function isEnterpriseBackend(): boolean {
  return enterpriseBackend
}

/**
 * 企业包会提供 /api/license/status。社区版没有该接口，保持原登录流程。
 * @return true 表示已跳转到授权页，调用方应停止当前导航
 */
export async function redirectIfUnlicensed(): Promise<boolean> {
  if (window.location.pathname.startsWith('/license/')) {
    return false
  }
  try {
    const response = await fetch('/api/license/status', {
      headers: { Accept: 'application/json' },
    })
    if (!response.ok) {
      return false
    }
    const body = (await response.json()) as LicenseStatus
    enterpriseBackend = body?.enabled === true
    if (body?.valid === false) {
      window.location.replace(BOOTSTRAP_PAGE)
      return true
    }
  } catch {
    return false
  }
  return false
}

export function isLicenseDenied(status: number | undefined, message: string | undefined): boolean {
  return status === 403 && Boolean(message?.includes('License validation failed'))
}

function pad(n: number) {
  return String(n).padStart(2, '0')
}

export function formatLicenseDate(value?: string | null, withTime = false): string {
  if (!value) return '—'
  const d = new Date(value)
  if (Number.isNaN(d.getTime())) return value
  const date = `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`
  return withTime ? `${date} ${pad(d.getHours())}:${pad(d.getMinutes())}` : date
}

export function licenseExpiryMessage(expiresAt?: string | null, remainingDays?: number | null): string {
  const date = formatLicenseDate(expiresAt)
  if (!remainingDays) return `授权已于 ${date} 到期，请尽快更新授权`
  return `授权将于 ${date} 到期，还剩 ${remainingDays} 天，请及时续期`
}

export function redirectToLicenseBootstrap(): void {
  if (!window.location.pathname.startsWith('/license/')) {
    window.location.replace(BOOTSTRAP_PAGE)
  }
}
