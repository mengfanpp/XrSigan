import type { PageResult } from '@/types/admin'
import { requestData } from '@/utils/request'

export interface CmsLink {
  id: string
  name: string
  url: string
  logoUrl?: string
  description?: string
  sortOrder?: number
  status?: number
  updatedAt?: string
}

export function fetchCmsLinks(params: {
  page?: number
  size?: number
  keyword?: string
  status?: number
}) {
  return requestData<PageResult<CmsLink>>({
    url: '/api/v1/admin/cms/links',
    method: 'GET',
    params,
  })
}

export function fetchCmsLink(id: string) {
  return requestData<CmsLink>({ url: `/api/v1/admin/cms/links/${id}`, method: 'GET' })
}

export function createCmsLink(data: {
  name: string
  url: string
  logoUrl?: string
  description?: string
  sortOrder?: number
}) {
  return requestData<CmsLink>({ url: '/api/v1/admin/cms/links', method: 'POST', data })
}

export function updateCmsLink(
  id: string,
  data: { name: string; url: string; logoUrl?: string; description?: string; sortOrder?: number },
) {
  return requestData<CmsLink>({ url: `/api/v1/admin/cms/links/${id}`, method: 'PUT', data })
}

export function deleteCmsLink(id: string) {
  return requestData<void>({ url: `/api/v1/admin/cms/links/${id}`, method: 'DELETE' })
}

export function enableCmsLink(id: string) {
  return requestData<void>({ url: `/api/v1/admin/cms/links/${id}/enable`, method: 'POST' })
}

export function disableCmsLink(id: string) {
  return requestData<void>({ url: `/api/v1/admin/cms/links/${id}/disable`, method: 'POST' })
}
