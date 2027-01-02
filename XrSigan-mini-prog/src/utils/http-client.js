export const ErrorCode = {
  NETWORK: 'NetworkError',
  UNAUTHORIZED: 'Unauthorized',
  KICKED: 'SessionKicked',
  DISABLED: 'AccountDisabled',
  PASSWORD_EXPIRED: 'PasswordExpired',
  SESSION_ENDED: 'SessionEnded',
  LICENSE: 'LicenseInvalid',
}

export const LICENSE_DENIED_MESSAGE = '系统授权已失效，请联系管理员更新授权'

const MESSAGES = {
  [ErrorCode.KICKED]: '账号已在其他设备登录，请重新登录',
  [ErrorCode.DISABLED]: '账号已被禁用，请联系管理员',
  [ErrorCode.UNAUTHORIZED]: '登录已过期，请重新登录',
}

export class ApiError extends Error {
  constructor(message, { status = 0, code = '' } = {}) {
    super(message)
    this.name = 'ApiError'
    this.status = status
    this.code = code
  }
}

/** 这类错误已由全局处理（跳转登录或改密页），页面不必再提示 */
export function isHandledError(err) {
  return !!err && (err.code === ErrorCode.SESSION_ENDED || err.code === ErrorCode.PASSWORD_EXPIRED)
}

function isApiResponse(body) {
  return !!body && typeof body === 'object' && typeof body.success === 'boolean'
}

function bodyText(body) {
  if (typeof body === 'string') return body
  if (body && typeof body === 'object') {
    return [body.message, body.error, body.msg].filter((v) => typeof v === 'string').join(' ')
  }
  return ''
}

/** 企业版授权失效时，业务接口返回 403 且正文含 License validation failed */
export function isLicenseDenied(status, body) {
  return status === 403 && bodyText(body).includes('License validation failed')
}

function toError(status, body) {
  if (isLicenseDenied(status, body)) {
    return new ApiError(LICENSE_DENIED_MESSAGE, { status, code: ErrorCode.LICENSE })
  }
  if (isApiResponse(body)) {
    return new ApiError(body.message || '请求失败', { status, code: body.errorCode || body.code || '' })
  }
  // 全局异常处理返回 { code, type, message }
  if (body && typeof body === 'object' && typeof body.message === 'string' && body.message) {
    return new ApiError(body.message, { status, code: body.type || '' })
  }
  return new ApiError(status >= 500 ? '服务暂时不可用，请稍后再试' : `请求失败（${status}）`, { status })
}

function isRefreshAuthFailure(body) {
  const code = body.errorCode || body.code || ''
  const message = body.message || ''
  return code === ErrorCode.KICKED
    || code === ErrorCode.DISABLED
    || /无效|过期|禁用|其他设备|类型错误|用户不存在|重新登录|不能为空/.test(message)
}

function sessionEndReason(code, message) {
  if (code === ErrorCode.KICKED) return ErrorCode.KICKED
  // 刷新接口在账号被禁用时只返回文字，没有错误码
  if (code === ErrorCode.DISABLED || /已被禁用/.test(message || '')) return ErrorCode.DISABLED
  return ErrorCode.UNAUTHORIZED
}

/**
 * 与平台无关的请求客户端。
 * @param {object} deps
 * @param {(req) => Promise<{status:number, body:any}>} deps.send 网络失败时 reject
 * @param {{getToken, getRefreshToken, isExpiringSoon, save, clear}} deps.session
 * @param {(reason:{code:string, message:string}) => void} deps.onSessionEnd
 * @param {(message:string) => void} deps.onPasswordExpired
 */
export function createHttpClient({ send, session, onSessionEnd, onPasswordExpired }) {
  let refreshing = null

  function endSession(code, message) {
    const reason = { code: sessionEndReason(code, message) }
    reason.message = MESSAGES[reason.code]
    if (session.getToken()) {
      session.clear()
      onSessionEnd(reason)
    }
    return new ApiError(reason.message, { status: 401, code: ErrorCode.SESSION_ENDED })
  }

  async function doRefresh() {
    const refreshToken = session.getRefreshToken()
    if (!refreshToken) throw endSession(ErrorCode.UNAUTHORIZED)

    const { status, body } = await send({
      url: '/api/v1/auth/refresh',
      method: 'POST',
      data: session.usesCookie ? {} : { refreshToken },
    })
    // 刷新期间用户已退出或换了账号，丢弃结果
    if (session.getRefreshToken() !== refreshToken) {
      throw new ApiError(MESSAGES[ErrorCode.UNAUTHORIZED], { status: 401, code: ErrorCode.SESSION_ENDED })
    }
    if (status === 200 && isApiResponse(body) && body.success && body.data
        && (body.data.token || session.usesCookie)) {
      session.save(body.data)
      return body.data.token || session.getToken()
    }
    // 服务端故障、限流或非鉴权失败时保留登录状态
    if (status >= 500 || status === 429 || !isApiResponse(body)) throw toError(status, body)
    if (!isRefreshAuthFailure(body)) throw toError(status, body)
    throw endSession(body.errorCode, body.message)
  }

  // 刷新令牌只能用一次，并发请求必须共用同一次刷新
  function refresh() {
    if (!refreshing) {
      refreshing = doRefresh().finally(() => {
        refreshing = null
      })
    }
    return refreshing
  }

  function unwrap({ status, body }, auth = true) {
    if (status >= 200 && status < 300 && isApiResponse(body) && body.success) return body.data
    const err = toError(status, body)
    // 公开接口即使带着过期会话 Cookie，也不把浏览者赶到改密页
    if (auth && status === 403 && err.code === ErrorCode.PASSWORD_EXPIRED) onPasswordExpired(err.message)
    throw err
  }

  async function request({ url, method = 'GET', data, auth = true }) {
    if (!auth) return unwrap(await send({ url, method, data }), false)

    let token = session.getToken()
    if (!token) throw new ApiError('请先登录', { status: 401, code: ErrorCode.UNAUTHORIZED })

    if (session.isExpiringSoon()) token = await refresh()

    let res = await send({ url, method, data, token })
    if (res.status !== 401) return unwrap(res)

    const body = res.body || {}
    const current = session.getToken()
    if (!current) throw endSession(body.errorCode, body.message)
    if (current === token && (body.errorCode === ErrorCode.KICKED || body.errorCode === ErrorCode.DISABLED)) {
      throw endSession(body.errorCode, body.message)
    }

    // 其他请求已经刷新过时直接用新令牌
    token = current !== token ? current : await refresh()
    res = await send({ url, method, data, token })
    if (res.status === 401) {
      const retryBody = res.body || {}
      throw endSession(retryBody.errorCode, retryBody.message)
    }
    return unwrap(res)
  }

  return { request }
}
