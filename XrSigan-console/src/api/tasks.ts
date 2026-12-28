import { requestData } from '@/utils/request'

export interface WorkflowTask {
  id: string
  name?: string
  createTime?: string
  assignee?: string
  processInstanceId?: string
  processDefinitionId?: string
  businessType?: string
  businessId?: string
}

export interface TaskListResult {
  mine: boolean
  isAdmin: boolean
  content: WorkflowTask[]
  totalElements: number
}

export function fetchTasks(params?: { mine?: boolean }) {
  return requestData<TaskListResult>({
    url: '/api/v1/admin/tasks',
    method: 'GET',
    params,
  })
}

export function approveTask(taskId: string, comment?: string) {
  return requestData<void>({
    url: `/api/v1/admin/tasks/${taskId}/approve`,
    method: 'POST',
    data: { comment },
  })
}

export function rejectTask(taskId: string, comment: string) {
  return requestData<void>({
    url: `/api/v1/admin/tasks/${taskId}/reject`,
    method: 'POST',
    data: { comment },
  })
}
