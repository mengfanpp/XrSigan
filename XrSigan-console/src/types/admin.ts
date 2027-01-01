import type { UserInfo } from '@/types/api'

export interface AdminBranding {
  systemName: string
  systemVersion: string
  captchaEnabled?: boolean
  cmsEnabled?: boolean
}

export interface AdminBootstrap {
  branding: AdminBranding
  cmsEnabled: boolean
  workflowEnabled: boolean
  aiEnabled?: boolean
  menuPermissions: Record<string, boolean>
  /** 动作权限码，如 users.delete */
  permissions?: string[]
  user: UserInfo
  passwordExpired?: boolean
}

export interface AdminUser {
  id: string
  username: string
  realName?: string
  email?: string
  phone?: string
  gender?: number | null
  position?: string
  status?: number
  superAdmin?: boolean
  organizationDisplayName?: string
  organizationId?: string
  roleNames?: string[]
  roleIds?: string[]
  createdAt?: string | null
  updatedAt?: string | null
}

export interface PageResult<T> {
  content: T[]
  totalElements: number
  totalPages: number
  number: number
  size: number
}

export interface UserFormPayload {
  id?: string
  username: string
  password?: string
  email: string
  realName: string
  phone?: string
  gender?: number | null
  position?: string
  status: number
  organizationId?: string | null
  roleIds: string[]
}

export interface UserMeta {
  passwordHint: string
  passwordMinLength: number
  roles: { id: string; name: string; description?: string }[]
  organizations: { id: string; name: string; label: string }[]
}
