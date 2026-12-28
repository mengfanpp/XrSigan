import type { PageResult } from '@/types/admin'
import { requestData } from '@/utils/request'

export interface CmsArticle {
  id: string
  slug: string
  title: string
  summary?: string
  content: string
  coverImageUrl?: string
  category: string
  categoryLabel?: string
  author?: string
  publishedAt?: string | null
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

export interface CmsArticleMeta {
  categories: { value: string; label: string }[]
}

export type CmsArticlePayload = {
  slug: string
  title: string
  content: string
  category: string
  summary?: string
  coverImageUrl?: string
  author?: string
  publishedAt?: string | null
  sortOrder?: number
  seoTitle?: string
  seoDescription?: string
  seoKeywords?: string
  ogImage?: string
  noIndex?: boolean
}

export function fetchCmsArticles(params: {
  page?: number
  size?: number
  keyword?: string
  status?: number
  category?: string
}) {
  return requestData<PageResult<CmsArticle>>({
    url: '/api/v1/admin/cms/articles',
    method: 'GET',
    params,
  })
}

export function fetchCmsArticleMeta() {
  return requestData<CmsArticleMeta>({
    url: '/api/v1/admin/cms/articles/meta',
    method: 'GET',
  })
}

export function fetchCmsArticle(id: string) {
  return requestData<CmsArticle>({ url: `/api/v1/admin/cms/articles/${id}`, method: 'GET' })
}

export function createCmsArticle(data: CmsArticlePayload) {
  return requestData<CmsArticle>({ url: '/api/v1/admin/cms/articles', method: 'POST', data })
}

export function updateCmsArticle(id: string, data: CmsArticlePayload) {
  return requestData<CmsArticle>({ url: `/api/v1/admin/cms/articles/${id}`, method: 'PUT', data })
}

export function deleteCmsArticle(id: string) {
  return requestData<void>({ url: `/api/v1/admin/cms/articles/${id}`, method: 'DELETE' })
}

export function enableCmsArticle(id: string) {
  return requestData<void>({ url: `/api/v1/admin/cms/articles/${id}/enable`, method: 'POST' })
}

export function disableCmsArticle(id: string) {
  return requestData<void>({ url: `/api/v1/admin/cms/articles/${id}/disable`, method: 'POST' })
}
