import axios, { type AxiosError, type AxiosRequestConfig, type InternalAxiosRequestConfig } from 'axios'
import type { ApiResponse, LoginResult } from '@/types/api'
import { isLicenseDenied, redirectToLicenseBootstrap } from '@/utils/license'
import {
  getAccessToken,
  getRefreshToken,
  isAccessTokenExpiringSoon,
  saveLoginResult,
} from '@/utils/token'

const baseURL = (import.meta.env.VITE_API_BASE_URL as string | undefined)?.replace(/\/$/, '') || ''

export const http = axios.create({
  baseURL,
  timeout: 30000,
  headers: { 'Content-Type': 'application/json' },
})

type RetryConfig = InternalAxiosRequestConfig & { _retry?: boolean }

let refreshing: Promise<string> | null = null

async function refreshAccessToken(): Promise<string> {
  const refreshToken = getRefreshToken()
  if (!refreshToken) {
    throw new Error('Refresh Token 不存在')
  }

  const { data } = await axios.post<ApiResponse<LoginResult>>(
    `${baseURL}/api/v1/auth/refresh`,
    { refreshToken },
    { headers: { 'Content-Type': 'application/json' } },
  )

  if (!data.success || !data.data?.token) {
    throw new Error(data.message || '刷新 Token 失败')
  }

  saveLoginResult(data.data)
  void import('@/stores/auth').then(({ useAuthStore }) => {
    useAuthStore().syncAccessToken(data.data!.token)
  })
  return data.data.token
}

function forceLogout(message?: string): void {
  void import('@/stores/auth').then(({ useAuthStore }) => {
    useAuthStore().logout()
  })
  void import('@/router').then(({ default: router }) => {
    const redirect = router.currentRoute.value.fullPath
    void router.replace({
      name: 'login',
      query:
        redirect && redirect !== '/login'
          ? { redirect, reason: message || undefined }
          : undefined,
    })
  })
}

http.interceptors.request.use(async (config) => {
  const skipAuth = Boolean((config as AxiosRequestConfig & { skipAuth?: boolean }).skipAuth)
  if (skipAuth) return config

  let token = getAccessToken()
  if (token && isAccessTokenExpiringSoon() && getRefreshToken()) {
    try {
      refreshing ??= refreshAccessToken().finally(() => {
        refreshing = null
      })
      token = await refreshing
    } catch {
      // 预刷新失败时仍带旧 token，由响应侧处理
    }
  }

  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

http.interceptors.response.use(
  (response) => {
    const body = response.data as ApiResponse
    if (body && typeof body.success === 'boolean' && !body.success) {
      return Promise.reject(new Error(body.message || '请求失败'))
    }
    return response
  },
  async (error: AxiosError<ApiResponse>) => {
    const config = error.config as RetryConfig | undefined
    const status = error.response?.status

    if (status === 401 && config && !config._retry && !(config as { skipAuth?: boolean }).skipAuth) {
      config._retry = true
      try {
        refreshing ??= refreshAccessToken().finally(() => {
          refreshing = null
        })
        const token = await refreshing
        config.headers.Authorization = `Bearer ${token}`
        return http.request(config)
      } catch {
        forceLogout('登录已过期，请重新登录')
        return Promise.reject(error)
      }
    }

    if (status === 403 && error.response?.data?.errorCode === 'PasswordExpired') {
      void import('@/router').then(({ default: router }) => {
        if (router.currentRoute.value.name !== 'profile') {
          void router.replace({ name: 'profile', query: { expired: 'true' } })
        }
      })
    }

    const message =
      error.response?.data?.message || error.message || '网络请求失败'
    if (isLicenseDenied(status, message)) {
      redirectToLicenseBootstrap()
    }
    return Promise.reject(new Error(message))
  },
)

/** 默认解包 ApiResponse.data */
export async function requestData<T>(config: AxiosRequestConfig & { skipAuth?: boolean }): Promise<T> {
  const { data } = await http.request<ApiResponse<T>>(config)
  return data.data as T
}
