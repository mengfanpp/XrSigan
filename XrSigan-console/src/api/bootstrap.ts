import type { AdminBootstrap, AdminBranding } from '@/types/admin'
import { requestData } from '@/utils/request'

export function fetchBranding() {
  return requestData<AdminBranding>({
    url: '/api/v1/public/branding',
    method: 'GET',
    skipAuth: true,
  })
}

export function fetchBootstrap() {
  return requestData<AdminBootstrap>({
    url: '/api/v1/admin/bootstrap',
    method: 'GET',
  })
}
