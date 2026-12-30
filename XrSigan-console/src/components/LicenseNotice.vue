<script setup lang="ts">
import { onBeforeUnmount, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { NAlert, NButton } from 'naive-ui'
import { useLicenseStore } from '@/stores/license'
import { licenseExpiryMessage } from '@/utils/license'

const REFRESH_MS = 60 * 60 * 1000

const route = useRoute()
const router = useRouter()
const license = useLicenseStore()
let timer: number | undefined

onMounted(() => {
  // 页面长时间不刷新时，也要能进入提醒期
  timer = window.setInterval(() => {
    if (license.available) void license.refresh().catch(() => undefined)
  }, REFRESH_MS)
})
onBeforeUnmount(() => window.clearInterval(timer))
</script>

<template>
  <NAlert
    v-if="license.showNotice && license.info && route.name !== 'settings-license'"
    :type="license.info.critical ? 'error' : 'warning'"
    closable
    :bordered="false"
    class="!rounded-none"
    @close="license.dismissNotice()"
  >
    <div class="flex flex-wrap items-center justify-between gap-2 pr-4">
      <span>{{ licenseExpiryMessage(license.info.expiresAt, license.info.remainingDays) }}</span>
      <NButton
        text
        :type="license.info.critical ? 'error' : 'warning'"
        @click="router.push({ name: 'settings-license' })"
      >
        查看授权
      </NButton>
    </div>
  </NAlert>
</template>
