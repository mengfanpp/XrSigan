import { computed, ref } from 'vue'
import { defineStore } from 'pinia'
import { loginApi, logoutApi } from '@/api/auth'
import { useAppStore } from '@/stores/app'
import { useLicenseStore } from '@/stores/license'
import type { UserInfo } from '@/types/api'
import {
  clearAuthStorage,
  getStoredUser,
  saveLoginResult,
} from '@/utils/token'

export const useAuthStore = defineStore('auth', () => {
  const sessionActive = ref(false)
  const user = ref<UserInfo | null>(getStoredUser())
  const bootstrapped = ref(false)

  const isAuthenticated = computed(() => sessionActive.value)
  const displayName = computed(
    () => user.value?.realName || user.value?.username || '用户',
  )

  async function login(
    username: string,
    password: string,
    captcha?: { captcha?: string; captchaId?: string },
  ) {
    const result = await loginApi({
      username: username.trim(),
      password,
      captcha: captcha?.captcha,
      captchaId: captcha?.captchaId,
    })
    saveLoginResult(result)
    sessionActive.value = true
    user.value = result.user
    const app = useAppStore()
    await app.loadBootstrap()
    if (app.ready && result.user) {
      user.value = result.user
    }
    return result
  }

  function syncAccessToken(_token: string | null) {
    sessionActive.value = true
  }

  async function loadProfile() {
    const app = useAppStore()
    const bootstrap = await app.loadBootstrap()
    sessionActive.value = true
    user.value = bootstrap.user
    localStorage.setItem('ws_admin_user', JSON.stringify(bootstrap.user))
    return bootstrap.user
  }

  async function bootstrap() {
    if (bootstrapped.value) return
    try {
      await loadProfile()
    } catch {
      clearAuthStorage()
      sessionActive.value = false
      user.value = null
      useAppStore().reset()
      await useAppStore().loadBranding()
    } finally {
      bootstrapped.value = true
    }
  }

  function logout() {
    void logoutApi('', null).catch(() => {
      /* 吊销失败不阻断本地登出 */
    })
    clearAuthStorage()
    sessionActive.value = false
    user.value = null
    useAppStore().reset()
    useLicenseStore().reset()
  }

  return {
    accessToken: sessionActive,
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
