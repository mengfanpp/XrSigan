import type { PageResult } from '@/types/admin'
import { requestData } from '@/utils/request'

export interface AdminTermsRule {
  id: string
  title: string
  slug: string
  content: string
  sortOrder?: number
  status?: number
  createdAt?: string | null
  updatedAt?: string | null
}

export function fetchTermsRules(params: {
  page?: number
  size?: number
  keyword?: string
  status?: number | null
}) {
  return requestData<PageResult<AdminTermsRule>>({
    url: '/api/v1/admin/terms-rules',
    method: 'GET',
    params: {
      page: params.page,
      size: params.size,
      keyword: params.keyword,
      status: params.status ?? undefined,
    },
  })
}

export function fetchTermsRule(id: string) {
  return requestData<AdminTermsRule>({
    url: `/api/v1/admin/terms-rules/${id}`,
    method: 'GET',
  })
}

export function createTermsRule(data: {
  title: string
  slug: string
  content: string
  sortOrder: number
}) {
  return requestData<AdminTermsRule>({
    url: '/api/v1/admin/terms-rules',
    method: 'POST',
    data,
  })
}

export function updateTermsRule(
  id: string,
  data: { title: string; slug: string; content: string; sortOrder: number },
) {
  return requestData<AdminTermsRule>({
    url: `/api/v1/admin/terms-rules/${id}`,
    method: 'PUT',
    data,
  })
}

export function deleteTermsRule(id: string) {
  return requestData<void>({
    url: `/api/v1/admin/terms-rules/${id}`,
    method: 'DELETE',
  })
}

export function enableTermsRule(id: string) {
  return requestData<AdminTermsRule>({
    url: `/api/v1/admin/terms-rules/${id}/enable`,
    method: 'PUT',
  })
}

export function disableTermsRule(id: string) {
  return requestData<AdminTermsRule>({
    url: `/api/v1/admin/terms-rules/${id}/disable`,
    method: 'PUT',
  })
}
