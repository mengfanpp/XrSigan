import { defineStore } from 'pinia'
import { computed, ref } from 'vue'
import { fetchBranding } from '@/api/auth'
import { DEFAULT_APP_NAME } from '@/utils/config'
import { versionText } from '@/utils/format'

const KEY = 'xrsigan:branding'

export const useAppStore = defineStore('app', () => {
  const branding = ref(uni.getStorageSync(KEY) || { systemName: '', systemVersion: '', captchaEnabled: true, cmsEnabled: false })
  const loaded = ref(false)

  const appName = computed(() => branding.value.systemName || DEFAULT_APP_NAME)
  const version = computed(() => versionText(branding.value.systemVersion))
  const captchaEnabled = computed(() => !!branding.value.captchaEnabled)
  const cmsEnabled = computed(() => !!branding.value.cmsEnabled)

  function setBranding(value) {
    if (!value) return
    branding.value = value
    loaded.value = true
    uni.setStorageSync(KEY, value)
  }

  async function loadBranding() {
    setBranding(await fetchBranding())
    return branding.value
  }

  function clearCache() {
    uni.removeStorageSync(KEY)
  }

  return { branding, loaded, appName, version, captchaEnabled, cmsEnabled, setBranding, loadBranding, clearCache }
})
