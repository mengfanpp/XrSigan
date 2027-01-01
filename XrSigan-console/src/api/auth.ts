import type { LoginResult } from '@/types/api'
import { requestData } from '@/utils/request'

export type LoginPayload = {
  username: string
  password: string
  captcha?: string
  captchaId?: string
}

export type CaptchaChallenge = {
  captchaId: string
  imageBase64: string
  expiresIn: number
}

export type PasswordPolicy = {
  passwordHint: string
  passwordMinLength: number
}

export function loginApi(payload: LoginPayload) {
  return requestData<LoginResult>({
    url: '/api/v1/auth/login',
    method: 'POST',
    data: payload,
    skipAuth: true,
  })
}

export function fetchCaptchaApi() {
  return requestData<CaptchaChallenge>({
    url: '/api/v1/auth/captcha',
    method: 'GET',
    skipAuth: true,
  })
}

export function fetchPasswordPolicyApi() {
  return requestData<PasswordPolicy>({
    url: '/api/v1/auth/password-policy',
    method: 'GET',
    skipAuth: true,
  })
}

export function sendForgotPasswordCodeApi(email: string) {
  return requestData<void>({
    url: '/api/v1/auth/forgot-password/send-code',
    method: 'POST',
    data: { email },
    skipAuth: true,
  })
}

export function resetForgotPasswordApi(payload: {
  email: string
  verificationCode: string
  newPassword: string
  confirmPassword: string
}) {
  return requestData<void>({
    url: '/api/v1/auth/forgot-password/reset',
    method: 'POST',
    data: payload,
    skipAuth: true,
  })
}

export function refreshTokenApi(_refreshToken?: string) {
  return requestData<LoginResult>({
    url: '/api/v1/auth/refresh',
    method: 'POST',
    data: {},
    skipAuth: true,
  })
}

export function logoutApi(_refreshToken?: string, _accessToken?: string | null) {
  return requestData<void>({
    url: '/api/v1/auth/logout',
    method: 'POST',
    data: {},
    skipAuth: true,
  })
}

export function validateTokenApi() {
  return requestData<boolean>({
    url: '/api/v1/auth/validate',
    method: 'GET',
  })
}
