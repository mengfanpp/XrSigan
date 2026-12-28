<script setup lang="ts">
import { NButton, NIcon, NResult } from 'naive-ui'
import { ShieldOutline } from '@vicons/ionicons5'
import { useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import { useAppStore } from '@/stores/app'

const auth = useAuthStore()
const app = useAppStore()
const router = useRouter()

function logout() {
  auth.logout()
  void router.replace({
    name: 'login',
    query: { reason: '当前账号没有任何管理端菜单权限，请联系管理员分配角色后再登录' },
  })
}
</script>

<template>
  <div class="relative flex min-h-dvh items-center justify-center overflow-hidden px-4 py-10">
    <div class="pointer-events-none absolute inset-0 -z-10 bg-gradient-to-br from-slate-50 via-amber-50/60 to-slate-100" />

    <div class="w-full max-w-lg rounded-2xl bg-white/90 p-8 shadow-xl ring-1 ring-black/5 backdrop-blur">
      <NResult status="403" title="无访问权限">
        <template #icon>
          <div class="mx-auto flex h-16 w-16 items-center justify-center rounded-2xl bg-amber-50 text-amber-600 ring-1 ring-amber-100">
            <NIcon :size="32"><ShieldOutline /></NIcon>
          </div>
        </template>
        <template #default>
          <p class="mx-auto max-w-sm text-sm leading-relaxed text-slate-600">
            账号 <span class="font-medium text-slate-800">{{ auth.displayName }}</span>
            已登录成功，但当前角色未分配任何管理端菜单权限，无法进入系统。
            请联系管理员为您的角色勾选相应权限后再试。
          </p>
          <p class="mt-3 text-xs text-slate-400">
            {{ app.branding.systemName || 'XrSigan' }}
          </p>
        </template>
        <template #footer>
          <NButton type="primary" @click="logout">退出并返回登录</NButton>
        </template>
      </NResult>
    </div>
  </div>
</template>
