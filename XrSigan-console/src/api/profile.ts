import { requestData } from '@/utils/request'

export interface AdminProfile {
  id: string
  username: string
  realName?: string
  email?: string
  phone?: string
  position?: string
  status?: number
  organizationDisplayName?: string | null
  orgName?: string | null
  orgName1?: string | null
  orgName2?: string | null
  roleNames?: string[]
  createdAt?: string
  updatedAt?: string
}

export interface ProfileMeta {
  passwordHint: string
  passwordMinLength: number
}

export function fetchProfile() {
  return requestData<AdminProfile>({ url: '/api/v1/admin/profile', method: 'GET' })
}

export function fetchProfileMeta() {
  return requestData<ProfileMeta>({ url: '/api/v1/admin/profile/meta', method: 'GET' })
}

export function updateProfile(data: {
  realName: string
  email: string
  phone?: string
  position?: string
}) {
  return requestData<AdminProfile>({ url: '/api/v1/admin/profile', method: 'PUT', data })
}

export function changePassword(data: {
  currentPassword: string
  newPassword: string
  confirmPassword: string
}) {
  return requestData<void>({
    url: '/api/v1/admin/profile/change-password',
    method: 'POST',
    data,
  })
}
