import { requestData } from '@/utils/request'

export interface LicenseInfo {
  valid: boolean
  licenseId?: string | null
  customerName?: string | null
  appName?: string | null
  issuedAt?: string | null
  expiresAt?: string | null
  perpetual: boolean
  remainingDays?: number | null
  warningDays: number
  expiringSoon: boolean
  critical: boolean
  fingerprint?: string | null
  canRenew: boolean
}

const URL = '/api/v1/enterprise/license'

export function fetchLicenseInfo() {
  return requestData<LicenseInfo>({ url: URL, method: 'GET' })
}

export function renewLicense(licenseContent: string) {
  return requestData<LicenseInfo>({ url: URL, method: 'PUT', data: { licenseContent } })
}
