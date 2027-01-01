import { defineStore } from 'pinia'
import { computed, ref } from 'vue'
import * as authApi from '@/api/auth'
import { fetchBootstrap, fetchMe, fetchProfile } from '@/api/user'
import { orgText } from '@/utils/format'
import { clearSession, getSession, onSessionChange, saveSession, saveUser } from '@/utils/session'
import { useAppStore } from './app'

export const PERMISSIONS = {
  profileRead: 'profile.read',
  profileUpdate: 'profile.update',
  profilePassword: 'profile.password',
}

export const useUserStore = defineStore('user', () => {
  const initial = getSession()
  const token = ref(initial ? initial.token : '')
  const user = ref(initial ? initial.user : null)
  const permissions = ref([])
  const modules = ref({ cms: false, workflow: false, ai: false })
  const ready = ref(false)
  let loading = null

  onSessionChange((s) => {
    token.value = s ? s.token : ''
    user.value = s ? s.user : null
    if (!s) {
      permissions.value = []
      modules.value = { cms: false, workflow: false, ai: false }
      ready.value = false
    }
  })

  const isLoggedIn = computed(() => !!token.value)
  const displayName = computed(() => (user.value && (user.value.realName || user.value.username)) || '')
  const initialChar = computed(() => (Array.from(displayName.value)[0] || 'U').toUpperCase())
  const organization = computed(() => orgText(user.value))
  const roles = computed(() => (user.value && user.value.roleNames) || [])

  const can = (code) => permissions.value.includes(code)

  async function login(form) {
    const result = await authApi.login(form)
    saveSession(result)
    return result
  }

  async function doLoad() {
    const username = user.value && user.value.username
    const boot = await fetchBootstrap()
    // /users/me 受密码过期拦截，借此在进入首页时就发现过期
    const me = await fetchMe()
    const granted = boot.permissions || []
    let profile = null
    if (granted.includes(PERMISSIONS.profileRead)) profile = await fetchProfile()
    if (!token.value || (username && me.username !== username)) return null

    useAppStore().setBranding(boot.branding)
    permissions.value = granted
    modules.value = { cms: !!boot.cmsEnabled, workflow: !!boot.workflowEnabled, ai: !!boot.aiEnabled }
    ready.value = true
    saveUser({ ...me, ...(profile || {}) })
    return user.value
  }

  function load() {
    if (!token.value) return Promise.resolve(null)
    if (!loading) {
      loading = doLoad().finally(() => {
        loading = null
      })
    }
    return loading
  }

  function ensureLoaded() {
    return ready.value ? Promise.resolve(user.value) : load()
  }

  function setProfile(profile) {
    saveUser({ ...user.value, ...profile })
  }

  async function logout() {
    const s = getSession()
    clearSession()
    if (s && (s.refreshToken || s.token)) {
      try {
        await authApi.logout(s.refreshToken, s.token)
      } catch (e) {
        // 服务端吊销失败不影响本地退出
      }
    }
  }

  return {
    user, permissions, modules, ready, isLoggedIn, displayName, initialChar, organization, roles,
    can, login, load, ensureLoaded, setProfile, logout,
  }
})
