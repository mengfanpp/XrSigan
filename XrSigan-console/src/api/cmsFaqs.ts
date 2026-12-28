import type { PageResult } from '@/types/admin'
import { requestData } from '@/utils/request'

export interface CmsFaq {
  id: string
  question: string
  answer: string
  category?: string
  sortOrder?: number
  status?: number
  updatedAt?: string
}

export function fetchCmsFaqs(params: {
  page?: number
  size?: number
  keyword?: string
  status?: number
}) {
  return requestData<PageResult<CmsFaq>>({
    url: '/api/v1/admin/cms/faqs',
    method: 'GET',
    params,
  })
}

export function fetchCmsFaq(id: string) {
  return requestData<CmsFaq>({ url: `/api/v1/admin/cms/faqs/${id}`, method: 'GET' })
}

export function createCmsFaq(data: {
  question: string
  answer: string
  category?: string
  sortOrder?: number
}) {
  return requestData<CmsFaq>({ url: '/api/v1/admin/cms/faqs', method: 'POST', data })
}

export function updateCmsFaq(
  id: string,
  data: { question: string; answer: string; category?: string; sortOrder?: number },
) {
  return requestData<CmsFaq>({ url: `/api/v1/admin/cms/faqs/${id}`, method: 'PUT', data })
}

export function deleteCmsFaq(id: string) {
  return requestData<void>({ url: `/api/v1/admin/cms/faqs/${id}`, method: 'DELETE' })
}

export function enableCmsFaq(id: string) {
  return requestData<void>({ url: `/api/v1/admin/cms/faqs/${id}/enable`, method: 'POST' })
}

export function disableCmsFaq(id: string) {
  return requestData<void>({ url: `/api/v1/admin/cms/faqs/${id}/disable`, method: 'POST' })
}
