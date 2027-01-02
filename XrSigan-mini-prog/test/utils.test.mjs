import { test } from 'node:test'
import assert from 'node:assert/strict'
import { ApiError, ErrorCode, LICENSE_DENIED_MESSAGE, createHttpClient } from '../src/utils/http-client.js'
import { validateNewPassword } from '../src/utils/password.js'
import { sanitizeHtml, stripLeadingTitle } from '../src/utils/rich-text.js'
import { ICONS, iconSrc } from '../src/utils/icons.js'

test('图标 data URI 编码正确', () => {
  for (const name of Object.keys(ICONS)) {
    const svg = Buffer.from(iconSrc(name).split(',')[1], 'base64').toString()
    assert.ok(svg.startsWith('<svg') && svg.endsWith('</svg>'))
  }
})

const ok = (data) => ({ status: 200, body: { success: true, data } })
const fail = (status, errorCode, message = 'err') => ({ status, body: { success: false, errorCode, message } })

function setup(handler, { expiring = false } = {}) {
  const state = { token: 't1', refreshToken: 'r1', expiring, ended: [], expired: [], calls: [] }
  const client = createHttpClient({
    send: async (req) => {
      state.calls.push(req.url)
      await new Promise((r) => setTimeout(r, 1))
      return handler(req, state)
    },
    session: {
      getToken: () => state.token,
      getRefreshToken: () => state.refreshToken,
      isExpiringSoon: () => state.expiring,
      save: (d) => Object.assign(state, { token: d.token, refreshToken: d.refreshToken, expiring: false }),
      clear: () => Object.assign(state, { token: '', refreshToken: '' }),
    },
    onSessionEnd: (r) => state.ended.push(r.code),
    onPasswordExpired: (m) => state.expired.push(m),
  })
  return { state, get: (url = '/api/x') => client.request({ url }) }
}

const isRefresh = (req) => req.url.endsWith('/refresh')

test('并发 401 只刷新一次并重试', async () => {
  const { state, get } = setup((req) =>
    isRefresh(req) ? ok({ token: 't2', refreshToken: 'r2' }) : req.token === 't2' ? ok(1) : fail(401, 'Unauthorized'),
  )
  assert.deepEqual(await Promise.all([get(), get(), get()]), [1, 1, 1])
  assert.equal(state.calls.filter((u) => u.endsWith('/refresh')).length, 1)
})

test('被踢下线和账号禁用不刷新，只通知一次', async () => {
  for (const code of [ErrorCode.KICKED, ErrorCode.DISABLED]) {
    const { state, get } = setup(() => fail(401, code))
    await Promise.allSettled([get(), get()])
    assert.deepEqual(state.ended, [code])
    assert.ok(!state.calls.some((u) => u.endsWith('/refresh')))
  }
})

test('刷新失败时识别原因', async () => {
  const cases = [
    [fail(200, 'SessionKicked'), ErrorCode.KICKED],
    [fail(200, undefined, '用户已被禁用'), ErrorCode.DISABLED],
    [fail(200, undefined, 'Refresh Token无效或已过期'), ErrorCode.UNAUTHORIZED],
    [fail(200, undefined, 'Refresh Token不能为空'), ErrorCode.UNAUTHORIZED],
  ]
  for (const [res, code] of cases) {
    const { state, get } = setup(() => res, { expiring: true })
    await assert.rejects(get(), { code: ErrorCode.SESSION_ENDED })
    assert.deepEqual(state.ended, [code])
  }
})

test('刷新遇到网络或服务故障时保留登录', async () => {
  const handlers = [
    () => { throw new ApiError('net', { code: ErrorCode.NETWORK }) },
    () => ({ status: 502, body: 'Bad Gateway' }),
    () => fail(200, undefined, '刷新Token失败'),
  ]
  for (const h of handlers) {
    const { state, get } = setup(h, { expiring: true })
    await assert.rejects(get())
    assert.equal(state.token, 't1')
    assert.deepEqual(state.ended, [])
  }
})

test('重试后仍 401 则结束会话', async () => {
  const { state, get } = setup((req) =>
    isRefresh(req) ? ok({ token: 't2', refreshToken: 'r2' }) : fail(401, 'Unauthorized'),
  )
  await assert.rejects(get(), { code: ErrorCode.SESSION_ENDED })
  assert.deepEqual(state.ended, [ErrorCode.UNAUTHORIZED])
})

test('刷新期间退出登录不会恢复会话', async () => {
  const { state, get } = setup((req, s) => {
    s.token = s.refreshToken = ''
    return ok({ token: 't2', refreshToken: 'r2' })
  }, { expiring: true })
  await assert.rejects(get())
  assert.equal(state.token, '')
})

test('Cookie 会话刷新不把刷新令牌写进请求体', async () => {
  const state = { token: 'cookie-session', refreshToken: 'cookie-session', expiring: true, ended: [], calls: [] }
  const client = createHttpClient({
    send: async (req) => {
      state.calls.push(req)
      if (req.url.endsWith('/refresh')) {
        assert.deepEqual(req.data, {})
        return ok({ token: 't2', refreshToken: 'r2', expiresIn: 60 })
      }
      return req.token === 't2' || req.token === 'cookie-session' ? ok(1) : fail(401, 'Unauthorized')
    },
    session: {
      usesCookie: true,
      getToken: () => state.token,
      getRefreshToken: () => state.refreshToken,
      isExpiringSoon: () => state.expiring,
      save: () => Object.assign(state, { token: 'cookie-session', refreshToken: 'cookie-session', expiring: false }),
      clear: () => Object.assign(state, { token: '', refreshToken: '' }),
    },
    onSessionEnd: (r) => state.ended.push(r.code),
    onPasswordExpired: () => {},
  })
  assert.equal(await client.request({ url: '/api/x' }), 1)
  assert.ok(state.calls.some((req) => req.url.endsWith('/refresh')))
})

test('密码过期触发跳转', async () => {
  const { state, get } = setup(() => fail(403, 'PasswordExpired', '过期'))
  await assert.rejects(get(), { code: ErrorCode.PASSWORD_EXPIRED })
  assert.deepEqual(state.expired, ['过期'])
})

test('公开接口密码过期不跳转改密', async () => {
  const expired = []
  const client = createHttpClient({
    send: async () => fail(403, 'PasswordExpired', '过期'),
    session: {
      getToken: () => '',
      getRefreshToken: () => '',
      isExpiringSoon: () => false,
      save: () => {},
      clear: () => {},
    },
    onSessionEnd: () => {},
    onPasswordExpired: (m) => expired.push(m),
  })
  await assert.rejects(client.request({ url: '/api/v1/cms/site', auth: false }), { code: ErrorCode.PASSWORD_EXPIRED })
  assert.deepEqual(expired, [])
})

test('企业授权失效时给出中文提示', async () => {
  const { get } = setup(() => ({ status: 403, body: { message: 'License validation failed' } }))
  await assert.rejects(get(), { message: LICENSE_DENIED_MESSAGE, code: ErrorCode.LICENSE, status: 403 })

  const client = createHttpClient({
    send: async () => ({ status: 403, body: 'License validation failed' }),
    session: {
      getToken: () => '',
      getRefreshToken: () => '',
      isExpiringSoon: () => false,
      save: () => {},
      clear: () => {},
    },
    onSessionEnd: () => {},
    onPasswordExpired: () => {},
  })
  await assert.rejects(
    client.request({ url: '/api/v1/public/branding', auth: false }),
    { message: LICENSE_DENIED_MESSAGE, code: ErrorCode.LICENSE },
  )
})

test('读取全局异常处理返回的错误信息', async () => {
  const { get } = setup(() => ({ status: 400, body: { code: 400, type: 'ValidationError', message: '不存在' } }))
  await assert.rejects(get(), { message: '不存在', code: 'ValidationError' })
})

test('密码规则校验', () => {
  const policy = {
    passwordHint: 'hint',
    passwordMinLength: 8,
    rule: { minLength: 8, maxLength: 50, requireDigit: true, requireLowercase: true, requireUppercase: true, requireSpecialChar: true },
  }
  assert.equal(validateNewPassword(policy, 'Abcdef1!', 'Abcdef1!'), '')
  assert.equal(validateNewPassword(policy, 'abcdefgh', 'abcdefgh'), 'hint')
  assert.notEqual(validateNewPassword(policy, 'Abcdef1!', 'Abcdef1?'), '')
  assert.equal(validateNewPassword({ passwordMinLength: 6 }, 'abcdef', 'abcdef'), '')
})

test('富文本清洗', () => {
  const dirty = '<p onclick="x()">a<script>alert(1)</script></p><img src=x onerror=alert(1)><a href="javascript:alert(1)">b</a><scr<script></script>ipt>c</scr</p>ipt><img/src="https://a/b.png"/onerror="1"><span style="color:red;background:url(x)">d</span>'
  const clean = sanitizeHtml(dirty)
  assert.doesNotMatch(clean, /<script|onerror|onclick|javascript:|url\(/)
  assert.match(clean, /<span style="color:red;">d<\/span>/)
  assert.match(sanitizeHtml('<img src="/files/a.png">', 'https://h'), /src="https:\/\/h\/files\/a.png"/)
  assert.equal(stripLeadingTitle('<h2>隐私政策</h2><p>x</p>', '隐私政策'), '<p>x</p>')
})
