import type { PageResult } from '@/types/admin'
import { requestData } from '@/utils/request'

export interface AdminTag {
  id: string
  name: string
  description?: string
  tagType: string
  parentId?: string | null
  parentName?: string | null
  idx?: number
  status?: number
  createdAt?: string | null
  updatedAt?: string | null
}

export interface TagMeta {
  tagTypes: string[]
  parentOptions: { id: string; name: string; tagType: string; label: string }[]
}

export function fetchTags(params: {
  page?: number
  size?: number
  keyword?: string
  tagType?: string
}) {
  return requestData<PageResult<AdminTag>>({
    url: '/api/v1/admin/tags',
    method: 'GET',
    params,
  })
}

export function fetchTag(id: string) {
  return requestData<AdminTag>({ url: `/api/v1/admin/tags/${id}`, method: 'GET' })
}

export function fetchTagMeta() {
  return requestData<TagMeta>({ url: '/api/v1/admin/tags/meta', method: 'GET' })
}

export function createTag(data: {
  name: string
  description?: string
  tagType: string
  parentId?: string | null
  idx?: number
}) {
  return requestData<AdminTag>({ url: '/api/v1/admin/tags', method: 'POST', data })
}

export function updateTag(
  id: string,
  data: {
    name: string
    description?: string
    tagType: string
    parentId?: string | null
    idx?: number
  },
) {
  return requestData<AdminTag>({ url: `/api/v1/admin/tags/${id}`, method: 'PUT', data })
}

export function deleteTag(id: string) {
  return requestData<void>({ url: `/api/v1/admin/tags/${id}`, method: 'DELETE' })
}
