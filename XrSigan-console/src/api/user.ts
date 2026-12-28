import type { UserInfo } from '@/types/api'
import { requestData } from '@/utils/request'

export function fetchCurrentUser() {
  return requestData<UserInfo>({
    url: '/api/v1/users/me',
    method: 'GET',
  })
}
