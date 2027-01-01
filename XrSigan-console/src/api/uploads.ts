import type { PageResult } from '@/types/admin'
import { http, requestData } from '@/utils/request'

export interface AdminStoredFile {
  id: string
  originalName: string
  publicUrl: string
  contentType?: string
  fileSize?: number
  formattedFileSize?: string
  category?: string
  categoryLabel?: string
  storageType?: string
  bizModule?: string
  uploadedBy?: string
  previewableImage?: boolean
  previewablePdf?: boolean
  previewableVideo?: boolean
  createdAt?: string
}

export interface UploadMeta {
  categories: { value: string; label: string }[]
  storageTypes: { value: string; label: string }[]
  maxUploadSize: number
  maxUploadSizeLabel: string
  defaultStorage: string
  aliyunEnabled: boolean
}

export function fetchUploads(params: {
  page?: number
  size?: number
  keyword?: string
  category?: string
  storageType?: string
  bizModule?: string
}) {
  return requestData<PageResult<AdminStoredFile>>({
    url: '/api/v1/admin/uploads',
    method: 'GET',
    params,
  })
}

export function fetchUploadMeta() {
  return requestData<UploadMeta>({
    url: '/api/v1/admin/uploads/meta',
    method: 'GET',
  })
}

export function uploadFile(file: File, bizModule = 'general') {
  const form = new FormData()
  form.append('file', file)
  form.append('bizModule', bizModule)
  return requestData<AdminStoredFile>({
    url: '/api/v1/admin/uploads',
    method: 'POST',
    data: form,
    // 去掉默认 application/json，由浏览器自动带 multipart boundary
    headers: { 'Content-Type': undefined as unknown as string },
  })
}

export async function fetchUploadBlob(publicUrl: string): Promise<Blob> {
  const { data } = await http.get<Blob>(publicUrl, { responseType: 'blob' })
  return data
}

export function deleteUpload(id: string, physical = true) {
  return requestData<void>({
    url: `/api/v1/admin/uploads/${id}`,
    method: 'DELETE',
    params: { physical },
  })
}
