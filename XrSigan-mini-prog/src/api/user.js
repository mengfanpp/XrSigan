import { get, post, put } from '@/utils/request'
import { sha256Hex } from '@/utils/sha256'

/** 当前用户、权限和模块开关 */
export function fetchBootstrap() {
  return get('/api/v1/admin/bootstrap')
}

export function fetchMe() {
  return get('/api/v1/users/me')
}

export function fetchProfile() {
  return get('/api/v1/admin/profile')
}

export function updateProfile(data) {
  return put('/api/v1/admin/profile', data)
}

export function changePassword({ currentPassword, newPassword, confirmPassword }) {
  return post('/api/v1/admin/profile/change-password', {
    currentPassword: sha256Hex(currentPassword),
    newPassword: sha256Hex(newPassword),
    confirmPassword: sha256Hex(confirmPassword),
  })
}
