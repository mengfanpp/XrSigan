import type { PageResult } from '@/types/admin'
import { http, requestData } from '@/utils/request'
import { getAccessToken } from '@/utils/token'

export interface AdminOperationLog {
  id: string
  userId?: string | null
  operatorName?: string
  operation?: string
  resourceType?: string
  resourceTypeLabel?: string
  resourceId?: string | null
  ipAddress?: string
  details?: string
  userAgent?: string
  createdAt?: string
}

export interface OperationLogMeta {
  resourceTypes: Record<string, string>
}

export interface ExportTaskStatus {
  taskId: string
  status: string
  fileName?: string
  totalRecords?: number
  processedRecords?: number
  progress?: number
  errorMessage?: string
}

export function fetchOperationLogs(params: {
  page?: number
  size?: number
  resourceType?: string
  operatorKeyword?: string
  startDate?: string
  endDate?: string
}) {
  return requestData<PageResult<AdminOperationLog>>({
    url: '/api/v1/admin/operation-logs',
    method: 'GET',
    params,
  })
}

export function fetchOperationLogMeta() {
  return requestData<OperationLogMeta>({
    url: '/api/v1/admin/operation-logs/meta',
    method: 'GET',
  })
}

export function startOperationLogExport(params: {
  resourceType?: string
  operatorKeyword?: string
  startDate?: string
  endDate?: string
}) {
  return requestData<{ taskId: string; status: string }>({
    url: '/api/v1/admin/operation-logs/export',
    method: 'POST',
    params,
  })
}

export function fetchExportStatus(taskId: string) {
  return requestData<ExportTaskStatus>({
    url: `/api/v1/admin/operation-logs/export/${taskId}`,
    method: 'GET',
  })
}

export async function downloadExportFile(taskId: string, fallbackName = 'operation-logs.xlsx') {
  const { data, headers } = await http.get(`/api/v1/admin/operation-logs/export/${taskId}/download`, {
    responseType: 'blob',
    headers: { Authorization: `Bearer ${getAccessToken() || ''}` },
  })
  const disposition = headers['content-disposition'] as string | undefined
  let filename = fallbackName
  if (disposition) {
    const match = /filename\*?=(?:UTF-8''|")?([^";]+)/i.exec(disposition)
    if (match?.[1]) {
      filename = decodeURIComponent(match[1].replace(/"/g, ''))
    }
  }
  const url = URL.createObjectURL(data as Blob)
  const a = document.createElement('a')
  a.href = url
  a.download = filename
  a.click()
  URL.revokeObjectURL(url)
}
