import { computed, ref } from 'vue'
import { defineStore } from 'pinia'
import { loginApi, logoutApi } from '@/api/auth'
import { useAppStore } from '@/stores/app'
import { useLicenseStore } from '@/stores/license'
import type { UserInfo } from '@/types/api'
import { sha256Hex } from '@/utils/hash'
import {
  clearAuthStorage,
  getAccessToken,
  getRefreshToken,
  getStoredUser,
  saveLoginResult,
} from '@/utils/token'

export const useAuthStore = defineStore('auth', () => {
  const accessToken = ref<string | null>(getAccessToken())
  const user = ref<UserInfo | null>(getStoredUser())
  const bootstrapped = ref(false)

  const isAuthenticated = computed(() => Boolean(accessToken.value))
  const displayName = computed(
    () => user.value?.realName || user.value?.username || '用户',
  )

  async function login(
    username: string,
    password: string,
    captcha?: { captcha?: string; captchaId?: string },
  ) {
    const hashedPassword = await sha256Hex(password)
    const result = await loginApi({
      username: username.trim(),
      password: hashedPassword,
      captcha: captcha?.captcha,
      captchaId: captcha?.captchaId,
    })
    saveLoginResult(result)
    accessToken.value = result.token
    user.value = result.user
    const app = useAppStore()
    await app.loadBootstrap()
    if (app.ready && result.user) {
      user.value = result.user
    }
    return result
  }

  function syncAccessToken(token: string | null) {
    accessToken.value = token
  }

  async function loadProfile() {
    if (!accessToken.value) {
      user.value = null
      return null
    }
    const app = useAppStore()
    const bootstrap = await app.loadBootstrap()
    user.value = bootstrap.user
    localStorage.setItem('ws_admin_user', JSON.stringify(bootstrap.user))
    return bootstrap.user
  }

  async function bootstrap() {
    if (bootstrapped.value) return
    try {
      if (accessToken.value) {
        await loadProfile()
      } else {
        await useAppStore().loadBranding()
      }
    } catch {
      logout()
      await useAppStore().loadBranding()
    } finally {
      bootstrapped.value = true
    }
  }

  function logout() {
    const refreshToken = getRefreshToken()
    const token = getAccessToken()
    if (refreshToken || token) {
      void logoutApi(refreshToken || '', token).catch(() => {
        /* 吊销失败不阻断本地登出 */
      })
    }
    clearAuthStorage()
    accessToken.value = null
    user.value = null
    useAppStore().reset()
    useLicenseStore().reset()
  }

  return {
    accessToken,
    user,
    bootstrapped,
    isAuthenticated,
    displayName,
    login,
    syncAccessToken,
    loadProfile,
    bootstrap,
    logout,
  }
})
