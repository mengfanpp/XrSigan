import { computed, ref } from 'vue'
import { defineStore } from 'pinia'
import { fetchLicenseInfo, renewLicense, type LicenseInfo } from '@/api/license'
import { useAppStore } from '@/stores/app'
import { formatLicenseDate, isEnterpriseBackend } from '@/utils/license'

const DISMISS_KEY = 'xs_license_notice_dismissed'

export const useLicenseStore = defineStore('license', () => {
  const info = ref<LicenseInfo | null>(null)
  const dismissed = ref(localStorage.getItem(DISMISS_KEY) || '')
  let pending: Promise<void> | null = null
  let attempted = false
  let generation = 0

  const available = computed(() => info.value !== null)

  /** 关闭后当天不再提醒；换了授权或进入紧急期会重新提醒 */
  function dismissToken() {
    const today = formatLicenseDate(new Date().toISOString())
    return [today, info.value?.licenseId, info.value?.expiresAt, info.value?.critical].join('|')
  }

  const showNotice = computed(
    () => Boolean(info.value?.expiringSoon) && dismissed.value !== dismissToken(),
  )

  function dismissNotice() {
    dismissed.value = dismissToken()
    localStorage.setItem(DISMISS_KEY, dismissed.value)
  }

  function eligible() {
    return isEnterpriseBackend() && useAppStore().can('settings')
  }

  async function refresh() {
    if (!eligible()) return
    const current = generation
    const data = await fetchLicenseInfo()
    if (current === generation) info.value = data ?? null
  }

  /** 每次登录后静默加载一次；失败时保持隐藏 */
  function ensureLoaded() {
    if (attempted || !eligible()) return pending ?? Promise.resolve()
    attempted = true
    pending = refresh()
      .catch(() => undefined)
      .finally(() => {
        pending = null
      })
    return pending
  }

  async function renew(content: string) {
    const current = generation
    const data = await renewLicense(content)
    if (current === generation) info.value = data
  }

  function reset() {
    generation++
    attempted = false
    pending = null
    info.value = null
  }

  return { info, available, showNotice, dismissNotice, refresh, ensureLoaded, renew, reset }
})
