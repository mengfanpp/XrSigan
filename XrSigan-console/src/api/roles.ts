import type { PageResult } from '@/types/admin'
import { requestData } from '@/utils/request'

export interface AdminRole {
  id: string
  code?: string
  name: string
  description?: string
  adminRole?: boolean
  permissionCount?: number
  permissionIds?: string[]
  createdAt?: string | null
  updatedAt?: string | null
}

export interface RoleMeta {
  groupedPermissions: Record<
    string,
    { id: string; name: string; description?: string; action?: string }[]
  >
  resourceNames: Record<string, string>
}

export function fetchRoles(params: { page?: number; size?: number; keyword?: string }) {
  return requestData<PageResult<AdminRole>>({
    url: '/api/v1/admin/roles',
    method: 'GET',
    params,
  })
}

export function fetchRole(id: string) {
  return requestData<AdminRole>({ url: `/api/v1/admin/roles/${id}`, method: 'GET' })
}

export function fetchRoleMeta() {
  return requestData<RoleMeta>({ url: '/api/v1/admin/roles/meta', method: 'GET' })
}

export function createRole(data: { name: string; description?: string; selectedPermissionIds: string[] }) {
  return requestData<AdminRole>({ url: '/api/v1/admin/roles', method: 'POST', data })
}

export function updateRole(
  id: string,
  data: { name: string; description?: string; selectedPermissionIds: string[] },
) {
  return requestData<AdminRole>({ url: `/api/v1/admin/roles/${id}`, method: 'PUT', data })
}

export function deleteRole(id: string) {
  return requestData<void>({ url: `/api/v1/admin/roles/${id}`, method: 'DELETE' })
}
