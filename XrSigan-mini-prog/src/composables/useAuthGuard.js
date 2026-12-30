import { useUserStore } from '@/store/user'
import { ROUTES } from '@/utils/nav'

/** 需要登录的页面在 onLoad 中调用，未登录时转到登录页，登录后回来 */
export function requireLogin(route) {
  if (useUserStore().isLoggedIn) return true
  uni.redirectTo({ url: `${ROUTES.login}?redirect=${encodeURIComponent(route)}` })
  return false
}
