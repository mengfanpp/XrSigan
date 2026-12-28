import { requestData } from '@/utils/request'

export interface SystemConfigItem {
  id: string
  configKey: string
  configValue?: string
  description?: string
  valueType: string
  protectedKey?: boolean
}

export interface LoginRateLimitForm {
  enabled: boolean
  failOpen: boolean
  webEnabled: boolean
  webBurstEnabled: boolean
  webBurstLimit: number
  webBurstWindowSeconds: number
  webSustainedEnabled: boolean
  webSustainedLimit: number
  webSustainedWindowSeconds: number
  webBlockSeconds: number
  webMaxFailedAttempts: number
  webLockDurationSeconds: number
  apiEnabled: boolean
  apiBurstEnabled: boolean
  apiBurstLimit: number
  apiBurstWindowSeconds: number
  apiSustainedEnabled: boolean
  apiSustainedLimit: number
  apiSustainedWindowSeconds: number
  apiBlockSeconds: number
  apiMaxFailedAttempts: number
  apiLockDurationSeconds: number
}

export interface SingleSessionForm {
  enabled: boolean
}

export function fetchSettings() {
  return requestData<SystemConfigItem[]>({ url: '/api/v1/admin/settings', method: 'GET' })
}

export function createSetting(data: Partial<SystemConfigItem>) {
  return requestData<SystemConfigItem>({ url: '/api/v1/admin/settings', method: 'POST', data })
}

export function updateSetting(id: string, data: Partial<SystemConfigItem>) {
  return requestData<SystemConfigItem>({
    url: `/api/v1/admin/settings/${id}`,
    method: 'PUT',
    data,
  })
}

export function deleteSetting(id: string) {
  return requestData<void>({ url: `/api/v1/admin/settings/${id}`, method: 'DELETE' })
}

export function fetchLoginRateLimit() {
  return requestData<LoginRateLimitForm>({
    url: '/api/v1/admin/settings/login-ratelimit',
    method: 'GET',
  })
}

export function saveLoginRateLimit(data: LoginRateLimitForm) {
  return requestData<LoginRateLimitForm>({
    url: '/api/v1/admin/settings/login-ratelimit',
    method: 'PUT',
    data,
  })
}

export function fetchSingleSession() {
  return requestData<SingleSessionForm>({
    url: '/api/v1/admin/settings/single-session',
    method: 'GET',
  })
}

export function saveSingleSession(data: SingleSessionForm) {
  return requestData<SingleSessionForm>({
    url: '/api/v1/admin/settings/single-session',
    method: 'PUT',
    data,
  })
}
