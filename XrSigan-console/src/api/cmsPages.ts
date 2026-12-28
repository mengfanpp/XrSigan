import type { PageResult } from '@/types/admin'
import { requestData } from '@/utils/request'

export interface CmsPage {
  id: string
  slug: string
  title: string
  content: string
  pageType?: string
  sortOrder?: number
  seoTitle?: string
  seoDescription?: string
  seoKeywords?: string
  ogImage?: string
  noIndex?: boolean
  status?: number
  updatedAt?: string
  createdAt?: string
}

export type CmsPagePayload = {
  slug: string
  title: string
  content: string
  sortOrder?: number
  seoTitle?: string
  seoDescription?: string
  seoKeywords?: string
  ogImage?: string
  noIndex?: boolean
}

export function fetchCmsPages(params: {
  page?: number
  size?: number
  keyword?: string
  status?: number
  pageType?: string
}) {
  return requestData<PageResult<CmsPage>>({
    url: '/api/v1/admin/cms/pages',
    method: 'GET',
    params,
  })
}

export function fetchCmsPage(id: string) {
  return requestData<CmsPage>({ url: `/api/v1/admin/cms/pages/${id}`, method: 'GET' })
}

export function createCmsPage(data: CmsPagePayload) {
  return requestData<CmsPage>({ url: '/api/v1/admin/cms/pages', method: 'POST', data })
}

export function updateCmsPage(id: string, data: CmsPagePayload) {
  return requestData<CmsPage>({ url: `/api/v1/admin/cms/pages/${id}`, method: 'PUT', data })
}

export function deleteCmsPage(id: string) {
  return requestData<void>({ url: `/api/v1/admin/cms/pages/${id}`, method: 'DELETE' })
}

export function enableCmsPage(id: string) {
  return requestData<void>({ url: `/api/v1/admin/cms/pages/${id}/enable`, method: 'POST' })
}

export function disableCmsPage(id: string) {
  return requestData<void>({ url: `/api/v1/admin/cms/pages/${id}/disable`, method: 'POST' })
}
