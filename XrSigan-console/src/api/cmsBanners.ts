import type { PageResult } from '@/types/admin'
import { requestData } from '@/utils/request'

export interface CmsBanner {
  id: string
  title?: string
  imageUrl: string
  linkUrl?: string
  linkTarget?: string
  position: string
  sortOrder?: number
  status?: number
  updatedAt?: string
}

export interface CmsBannerMeta {
  positions: { value: string; label: string }[]
  linkTargets: { value: string; label: string }[]
}

export function fetchCmsBanners(params: {
  page?: number
  size?: number
  keyword?: string
  status?: number
  position?: string
}) {
  return requestData<PageResult<CmsBanner>>({
    url: '/api/v1/admin/cms/banners',
    method: 'GET',
    params,
  })
}

export function fetchCmsBannerMeta() {
  return requestData<CmsBannerMeta>({ url: '/api/v1/admin/cms/banners/meta', method: 'GET' })
}

export function fetchCmsBanner(id: string) {
  return requestData<CmsBanner>({ url: `/api/v1/admin/cms/banners/${id}`, method: 'GET' })
}

export function createCmsBanner(data: {
  title?: string
  imageUrl: string
  linkUrl?: string
  linkTarget?: string
  position: string
  sortOrder?: number
}) {
  return requestData<CmsBanner>({ url: '/api/v1/admin/cms/banners', method: 'POST', data })
}

export function updateCmsBanner(
  id: string,
  data: {
    title?: string
    imageUrl: string
    linkUrl?: string
    linkTarget?: string
    position: string
    sortOrder?: number
  },
) {
  return requestData<CmsBanner>({ url: `/api/v1/admin/cms/banners/${id}`, method: 'PUT', data })
}

export function deleteCmsBanner(id: string) {
  return requestData<void>({ url: `/api/v1/admin/cms/banners/${id}`, method: 'DELETE' })
}

export function enableCmsBanner(id: string) {
  return requestData<void>({ url: `/api/v1/admin/cms/banners/${id}/enable`, method: 'POST' })
}

export function disableCmsBanner(id: string) {
  return requestData<void>({ url: `/api/v1/admin/cms/banners/${id}/disable`, method: 'POST' })
}

export function uploadCmsImage(file: File) {
  const form = new FormData()
  form.append('file', file)
  return requestData<{ url: string }>({
    url: '/api/v1/admin/cms/upload/image',
    method: 'POST',
    data: form,
    headers: { 'Content-Type': undefined as unknown as string },
  })
}
