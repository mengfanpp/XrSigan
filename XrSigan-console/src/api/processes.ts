import type { PageResult } from '@/types/admin'
import { requestData } from '@/utils/request'

export interface ApprovalProcess {
  id: string
  name: string
  description?: string
  processKey: string
  isActive?: boolean
  nodeCount?: number
  createdAt?: string
  updatedAt?: string
  nodes?: ApprovalNode[]
}

export interface ApprovalNode {
  id?: string
  nodeName: string
  nodeOrder?: number
  nodeType: string
  approverType: string
  approverId?: string | null
  isRequired?: boolean
}

export interface ProcessMeta {
  users: { id: string; label: string; username?: string }[]
  roles: { id: string; label: string; name?: string }[]
  nodeTypes: { value: string; label: string }[]
  approverTypes: { value: string; label: string }[]
}

export type ProcessPayload = {
  name: string
  processKey: string
  description?: string
  nodes: ApprovalNode[]
}

export function fetchProcesses(params: {
  page?: number
  size?: number
  keyword?: string
  processKey?: string
  sortBy?: string
  sortDir?: string
}) {
  return requestData<PageResult<ApprovalProcess>>({
    url: '/api/v1/admin/processes',
    method: 'GET',
    params,
  })
}

export function fetchProcessMeta() {
  return requestData<ProcessMeta>({ url: '/api/v1/admin/processes/meta', method: 'GET' })
}

export function fetchProcess(id: string) {
  return requestData<ApprovalProcess>({ url: `/api/v1/admin/processes/${id}`, method: 'GET' })
}

export function createProcess(data: ProcessPayload) {
  return requestData<ApprovalProcess>({ url: '/api/v1/admin/processes', method: 'POST', data })
}

export function updateProcess(id: string, data: ProcessPayload) {
  return requestData<ApprovalProcess>({ url: `/api/v1/admin/processes/${id}`, method: 'PUT', data })
}

export function deleteProcess(id: string) {
  return requestData<void>({ url: `/api/v1/admin/processes/${id}`, method: 'DELETE' })
}

export function toggleProcessStatus(id: string) {
  return requestData<{ id: string; isActive: boolean }>({
    url: `/api/v1/admin/processes/${id}/toggle-status`,
    method: 'POST',
  })
}
