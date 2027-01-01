import { get, post } from '@/utils/request'
import { sha256Hex } from '@/utils/sha256'

const PUBLIC = { auth: false }

export function fetchBranding() {
  return get('/api/v1/public/branding', PUBLIC)
}

export function fetchCaptcha() {
  return get('/api/v1/auth/captcha', PUBLIC)
}

export function login({ username, password, captcha, captchaId }) {
  return post('/api/v1/auth/login', { username, password: sha256Hex(password), captcha, captchaId }, PUBLIC)
}

export function logout(refreshToken, accessToken) {
  return post('/api/v1/auth/logout', { refreshToken, accessToken }, PUBLIC)
}

export function fetchPasswordPolicy() {
  return get('/api/v1/auth/password-policy', PUBLIC)
}

export function sendResetCode(email) {
  return post('/api/v1/auth/forgot-password/send-code', { email }, PUBLIC)
}

export function resetPassword({ email, verificationCode, newPassword, confirmPassword }) {
  return post(
    '/api/v1/auth/forgot-password/reset',
    { email, verificationCode, newPassword: sha256Hex(newPassword), confirmPassword: sha256Hex(confirmPassword) },
    PUBLIC,
  )
}
