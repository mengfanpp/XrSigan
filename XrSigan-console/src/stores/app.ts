import { computed, ref } from 'vue'
import { defineStore } from 'pinia'
import { fetchBootstrap, fetchBranding } from '@/api/bootstrap'
import type { AdminBranding } from '@/types/admin'

const DEFAULT_BRANDING: AdminBranding = {
  systemName: 'XrSigan',
  systemVersion: '',
}

export const useAppStore = defineStore('app', () => {
  const branding = ref<AdminBranding>({ ...DEFAULT_BRANDING })
  const menuPermissions = ref<Record<string, boolean>>({})
  /** 动作权限码集合，如 users.delete / users.status */
  const permissions = ref<Set<string>>(new Set())
  const cmsEnabled = ref(false)
  const workflowEnabled = ref(false)
  const aiEnabled = ref(false)
  const passwordExpired = ref(false)
  const ready = ref(false)

  const systemTitle = computed(
    () => branding.value.systemVersion
      ? `${branding.value.systemName} · v${branding.value.systemVersion}`
      : branding.value.systemName,
  )

  /** 侧栏菜单对应的首页候选（按展示优先级） */
  const HOME_CANDIDATES = [
    'dashboard',
    'ai',
    'ai-knowledge',
    'ai-settings',
    'users',
    'roles',
    'organizations',
    'tags',
    'terms-rules',
    'regions',
    'settings',
    'operation-logs',
    'uploads',
    'processes',
    'tasks',
  ] as const

  function can(menuKey: string) {
    return Boolean(menuPermissions.value[menuKey])
  }

  /** 动作权限：传 `users.delete` 或 (`users`,`delete`) */
  function canPerm(codeOrResource: string, action?: string) {
    const code = action ? `${codeOrResource}.${action}` : codeOrResource
    return permissions.value.has(code)
  }

  const hasAnyMenuAccess = computed(() =>
    Object.values(menuPermissions.value).some(Boolean),
  )

  const CMS_HOME_CANDIDATES: Array<[string, string]> = [
    ['cms-site-settings', '/cms/site-settings'],
    ['cms-menus', '/cms/menus'],
    ['cms-pages', '/cms/pages'],
    ['cms-articles', '/cms/articles'],
    ['cms-banners', '/cms/banners'],
  ]

  /** 登录后 / 无权限回退时的落点；无任何菜单权限时为 /no-access */
  function homePath() {
    for (const key of HOME_CANDIDATES) {
      if (can(key)) return `/${key}`
    }
    if (cmsEnabled.value) {
      for (const [perm, path] of CMS_HOME_CANDIDATES) {
        if (can(perm)) return path
      }
    }
    return '/no-access'
  }

  async function loadBranding() {
    try {
      branding.value = await fetchBranding()
    } catch {
      branding.value = { ...DEFAULT_BRANDING }
    }
  }

  async function loadBootstrap() {
    const data = await fetchBootstrap()
    branding.value = data.branding || { ...DEFAULT_BRANDING }
    menuPermissions.value = data.menuPermissions || {}
    permissions.value = new Set(data.permissions || [])
    cmsEnabled.value = data.cmsEnabled
    workflowEnabled.value = data.workflowEnabled
    aiEnabled.value = Boolean(data.aiEnabled)
    passwordExpired.value = Boolean(data.passwordExpired)
    ready.value = true
    return data
  }

  function reset() {
    menuPermissions.value = {}
    permissions.value = new Set()
    cmsEnabled.value = false
    workflowEnabled.value = false
    aiEnabled.value = false
    passwordExpired.value = false
    ready.value = false
  }

  return {
    branding,
    menuPermissions,
    permissions,
    cmsEnabled,
    workflowEnabled,
    aiEnabled,
    passwordExpired,
    ready,
    systemTitle,
    hasAnyMenuAccess,
    can,
    canPerm,
    homePath,
    loadBranding,
    loadBootstrap,
    reset,
  }
})
