/** 与后端 ApiResponse 对齐 */
export interface ApiResponse<T = unknown> {
  success: boolean
  message: string
  data?: T
  errorCode?: string
}

export interface UserInfo {
  id?: string
  username: string
  realName?: string
  email?: string
  phone?: string
  orgName?: string
  orgName1?: string
  orgName2?: string
}

export interface LoginResult {
  token: string
  refreshToken: string
  tokenType?: string
  expiresIn: number
  user: UserInfo
}
