<script setup lang="ts">
import { NButton, NResult } from 'naive-ui'
import { useRouter } from 'vue-router'
import { useAppStore } from '@/stores/app'
import { useAuthStore } from '@/stores/auth'

const router = useRouter()
const app = useAppStore()
const auth = useAuthStore()

function goHome() {
  if (!auth.isAuthenticated) {
    void router.replace({ name: 'login' })
    return
  }
  void router.replace(app.homePath())
}
</script>

<template>
  <div class="relative flex min-h-dvh items-center justify-center overflow-hidden px-4 py-10">
    <div class="pointer-events-none absolute inset-0 -z-10 bg-gradient-to-br from-slate-50 via-sky-50 to-blue-100" />
    <div class="w-full max-w-lg rounded-2xl bg-white/90 p-8 shadow-xl ring-1 ring-black/5 backdrop-blur">
      <NResult status="404" title="页面不存在" description="您访问的页面不存在或已被移除。">
        <template #footer>
          <NButton type="primary" @click="goHome">返回首页</NButton>
        </template>
      </NResult>
      <p class="mt-4 text-center text-xs text-slate-400">
        {{ app.branding.systemName || 'XrSigan' }}
      </p>
    </div>
  </div>
</template>
