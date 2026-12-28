import type { AdminUser, PageResult, UserFormPayload, UserMeta } from '@/types/admin'
import { requestData } from '@/utils/request'

export function fetchUsers(params: {
  page?: number
  size?: number
  keyword?: string
  department?: string
  status?: number | null
}) {
  return requestData<PageResult<AdminUser>>({
    url: '/api/v1/admin/users',
    method: 'GET',
    params,
  })
}

export function fetchUser(id: string) {
  return requestData<AdminUser>({
    url: `/api/v1/admin/users/${id}`,
    method: 'GET',
  })
}

export async function createUser(data: UserFormPayload) {
  const payload = { ...data }
  if (payload.password) {
    const { sha256Hex } = await import('@/utils/hash')
    payload.password = await sha256Hex(payload.password)
  }
  return requestData<AdminUser>({
    url: '/api/v1/admin/users',
    method: 'POST',
    data: payload,
  })
}

export async function updateUser(id: string, data: UserFormPayload) {
  const payload = { ...data }
  if (payload.password) {
    const { sha256Hex } = await import('@/utils/hash')
    payload.password = await sha256Hex(payload.password)
  }
  return requestData<AdminUser>({
    url: `/api/v1/admin/users/${id}`,
    method: 'PUT',
    data: payload,
  })
}

export function deleteUser(id: string) {
  return requestData<void>({
    url: `/api/v1/admin/users/${id}`,
    method: 'DELETE',
  })
}

export function updateUserStatus(id: string, status: number) {
  return requestData<void>({
    url: `/api/v1/admin/users/${id}/status`,
    method: 'PUT',
    params: { status },
  })
}

export function fetchUserMeta() {
  return requestData<UserMeta>({
    url: '/api/v1/admin/users/meta',
    method: 'GET',
  })
}
