const BOOTSTRAP_PAGE = '/license/bootstrap.html'

type LicenseStatus = {
  valid?: boolean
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

export function redirectToLicenseBootstrap(): void {
  if (!window.location.pathname.startsWith('/license/')) {
    window.location.replace(BOOTSTRAP_PAGE)
  }
}
