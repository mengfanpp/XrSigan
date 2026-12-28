<script setup lang="ts">
import { NCard, NTag } from 'naive-ui'
import { useAuthStore } from '@/stores/auth'
import { useAppStore } from '@/stores/app'

const auth = useAuthStore()
const app = useAppStore()
</script>

<template>
  <div class="mx-auto max-w-4xl space-y-4">
    <NCard title="仪表板">
      <p class="mb-3 text-slate-600">
        欢迎使用 {{ app.branding.systemName }}。管理端正在按旧后台能力逐模块对齐。
      </p>
      <div class="flex flex-wrap gap-2">
        <NTag type="success" size="small">JWT 已登录</NTag>
        <NTag v-if="app.cmsEnabled" size="small">CMS 已启用</NTag>
        <NTag v-if="app.workflowEnabled" size="small">工作流已启用</NTag>
        <NTag v-if="app.aiEnabled" size="small">AI 已启用</NTag>
      </div>
    </NCard>

    <NCard title="当前用户">
      <dl class="grid gap-3 text-sm sm:grid-cols-2">
        <div>
          <dt class="text-slate-500">用户名</dt>
          <dd class="font-medium">{{ auth.user?.username || '—' }}</dd>
        </div>
        <div>
          <dt class="text-slate-500">姓名</dt>
          <dd class="font-medium">{{ auth.user?.realName || '—' }}</dd>
        </div>
        <div>
          <dt class="text-slate-500">邮箱</dt>
          <dd class="font-medium">{{ auth.user?.email || '—' }}</dd>
        </div>
        <div>
          <dt class="text-slate-500">部门</dt>
          <dd class="font-medium">{{ auth.user?.orgName || '—' }}</dd>
        </div>
      </dl>
    </NCard>
  </div>
</template>
