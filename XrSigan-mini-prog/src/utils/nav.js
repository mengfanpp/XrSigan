export const ROUTES = {
  home: '/pages/index/index',
  my: '/pages/my/my',
  login: '/pages/login/login',
  forgotPassword: '/pages/forgot-password/forgot-password',
  profile: '/pages/profile/profile',
  profileEdit: '/pages/profile/edit',
  changePassword: '/pages/change-password/change-password',
  terms: '/pages/terms/list',
  termsDetail: '/pages/terms/detail',
  about: '/pages/about/about',
  articles: '/pages/articles/list',
  articleDetail: '/pages/articles/detail',
  cmsPage: '/pages/cms/page',
  faq: '/pages/cms/faq',
}

const TAB_ROUTES = [ROUTES.home, ROUTES.my]
const KNOWN_ROUTES = Object.values(ROUTES)

export function currentRoute() {
  const pages = getCurrentPages()
  const page = pages[pages.length - 1]
  return page && page.route ? '/' + page.route.replace(/^\//, '') : ''
}

export function go(url) {
  if (TAB_ROUTES.includes(url)) uni.switchTab({ url })
  else uni.navigateTo({ url })
}

export function back() {
  if (getCurrentPages().length > 1) uni.navigateBack()
  else uni.switchTab({ url: ROUTES.home })
}

export function goLogin(redirect) {
  if (currentRoute() === ROUTES.login) return
  go(redirect ? `${ROUTES.login}?redirect=${encodeURIComponent(redirect)}` : ROUTES.login)
}

export function decodeParam(value) {
  if (!value) return ''
  try {
    return decodeURIComponent(value)
  } catch (e) {
    return value
  }
}

/** 登录成功后回到来源页，只接受站内已知页面 */
export function leaveLogin(redirect) {
  if (redirect && KNOWN_ROUTES.includes(redirect) && redirect !== ROUTES.login) {
    if (TAB_ROUTES.includes(redirect)) uni.switchTab({ url: redirect })
    else uni.redirectTo({ url: redirect })
    return
  }
  back()
}

let endReason = null

export function setEndReason(reason) {
  endReason = reason
}

export function takeEndReason() {
  const reason = endReason
  endReason = null
  return reason
}

export function relaunchLogin(reason) {
  setEndReason(reason)
  uni.reLaunch({ url: ROUTES.login })
}

let redirecting = false

export function relaunchChangePassword() {
  if (redirecting || currentRoute() === ROUTES.changePassword) return
  redirecting = true
  uni.reLaunch({
    url: `${ROUTES.changePassword}?expired=1`,
    complete: () => {
      redirecting = false
    },
  })
}
