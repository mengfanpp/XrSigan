import { API_BASE_URL } from './config'
import { ApiError, ErrorCode, createHttpClient } from './http-client'
import { relaunchChangePassword, relaunchLogin } from './nav'
import { COOKIE_SESSION, sessionAdapter } from './session'

function send({ url, method, data, token }) {
  return new Promise((resolve, reject) => {
    // 后端对 GET 请求靠 X-Requested-With 判断是否返回 JSON 错误
    const header = {
      'Content-Type': 'application/json',
      Accept: 'application/json',
      'X-Requested-With': 'XMLHttpRequest',
    }
    if (token && token !== COOKIE_SESSION) header.Authorization = `Bearer ${token}`
    uni.request({
      url: API_BASE_URL + url,
      method,
      data,
      header,
      timeout: 20000,
      withCredentials: true,
      enableCookie: true,
      success: (res) => resolve({ status: res.statusCode, body: res.data }),
      fail: () => reject(new ApiError('网络连接失败，请检查网络后重试', { code: ErrorCode.NETWORK })),
    })
  })
}

const client = createHttpClient({
  send,
  session: sessionAdapter,
  onSessionEnd: relaunchLogin,
  onPasswordExpired: relaunchChangePassword,
})

export const get = (url, options) => client.request({ url, method: 'GET', ...options })
export const post = (url, data, options) => client.request({ url, method: 'POST', data, ...options })
export const put = (url, data, options) => client.request({ url, method: 'PUT', data, ...options })

export { ApiError, ErrorCode, isHandledError } from './http-client'
