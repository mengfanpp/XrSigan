import { requestData } from '@/utils/request'

export interface AdminOrganization {
  id: string
  name: string
  orgCode?: string
  orgType?: string
  orgTypeLabel?: string
  parentId?: string
  parentName?: string
  manager?: string
  phone?: string
  email?: string
  address?: string
  sortOrder?: number
  remarks?: string
  children?: AdminOrganization[]
}

export interface OrgTreeOption {
  key: string
  label: string
  children?: OrgTreeOption[]
}

export interface OrgMeta {
  parentOptions: { id: string; name: string; label: string }[]
  parentTree?: OrgTreeOption[]
  orgTypes: { value: string; label: string }[]
}

export function fetchOrganizationOptions() {
  return requestData<{ id: string; name: string }[]>({
    url: '/api/v1/admin/organizations/options',
    method: 'GET',
  })
}

export function fetchOrganizations(keyword?: string) {
  return requestData<AdminOrganization[]>({
    url: '/api/v1/admin/organizations',
    method: 'GET',
    params: keyword ? { keyword } : undefined,
  })
}

export function fetchOrganization(id: string) {
  return requestData<AdminOrganization>({
    url: `/api/v1/admin/organizations/${id}`,
    method: 'GET',
  })
}

export function fetchOrgMeta(excludeId?: string) {
  return requestData<OrgMeta>({
    url: '/api/v1/admin/organizations/meta',
    method: 'GET',
    params: excludeId ? { excludeId } : undefined,
  })
}

export function createOrganization(data: Record<string, unknown>) {
  return requestData<AdminOrganization>({
    url: '/api/v1/admin/organizations',
    method: 'POST',
    data,
  })
}

export function updateOrganization(id: string, data: Record<string, unknown>) {
  return requestData<AdminOrganization>({
    url: `/api/v1/admin/organizations/${id}`,
    method: 'PUT',
    data,
  })
}

export function deleteOrganization(id: string) {
  return requestData<void>({
    url: `/api/v1/admin/organizations/${id}`,
    method: 'DELETE',
  })
}
