<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import {
  NButton,
  NCard,
  NDescriptions,
  NDescriptionsItem,
  NIcon,
  NSpace,
  NTag,
  useMessage,
} from 'naive-ui'
import { ArrowBackOutline, CreateOutline } from '@vicons/ionicons5'
import { fetchUser } from '@/api/users'
import type { AdminUser } from '@/types/admin'
import { useAppStore } from '@/stores/app'

const route = useRoute()
const router = useRouter()
const app = useAppStore()
const message = useMessage()
const loading = ref(false)
const user = ref<AdminUser | null>(null)
const userId = computed(() => String(route.params.id || ''))

function formatDateTime(value?: string | null) {
  if (!value) return '—'
  return String(value).replace('T', ' ').slice(0, 16)
}

function genderText(value?: number | null) {
  if (value === 0) return '女'
  if (value === 1) return '男'
  return '—'
}

async function load() {
  loading.value = true
  try {
    user.value = await fetchUser(userId.value)
  } catch (e) {
    message.error(e instanceof Error ? e.message : '加载失败')
  } finally {
    loading.value = false
  }
}

onMounted(() => void load())
</script>

<template>
  <div class="mx-auto w-full max-w-6xl space-y-4">
    <div class="flex justify-end">
      <NSpace>
        <NButton
          v-if="user && !user.superAdmin && app.canPerm('users', 'update')"
          type="primary"
          @click="router.push({ name: 'users-edit', params: { id: userId } })"
        >
          <template #icon><NIcon><CreateOutline /></NIcon></template>
          编辑
        </NButton>
        <NButton @click="router.push({ name: 'users' })">
          <template #icon><NIcon><ArrowBackOutline /></NIcon></template>
          返回列表
        </NButton>
      </NSpace>
    </div>

    <NCard size="small" title="基本信息" :loading="loading">
      <NDescriptions label-placement="left" :column="1" bordered size="small">
        <NDescriptionsItem label="用户名">{{ user?.username || '—' }}</NDescriptionsItem>
        <NDescriptionsItem label="姓名">{{ user?.realName || '—' }}</NDescriptionsItem>
        <NDescriptionsItem label="邮箱">{{ user?.email || '—' }}</NDescriptionsItem>
        <NDescriptionsItem label="手机">{{ user?.phone || '—' }}</NDescriptionsItem>
        <NDescriptionsItem label="性别">{{ genderText(user?.gender) }}</NDescriptionsItem>
        <NDescriptionsItem label="职位">{{ user?.position || '—' }}</NDescriptionsItem>
        <NDescriptionsItem label="组织机构">{{ user?.organizationDisplayName || '—' }}</NDescriptionsItem>
        <NDescriptionsItem label="角色">
          <div v-if="user?.roleNames?.length" class="flex flex-wrap gap-2">
            <NTag
              v-for="name in user.roleNames"
              :key="name"
              size="small"
              :bordered="false"
            >
              {{ name }}
            </NTag>
          </div>
          <span v-else>—</span>
        </NDescriptionsItem>
        <NDescriptionsItem label="状态">
          <NTag
            size="small"
            :type="user?.status === 0 ? 'success' : 'warning'"
            :bordered="false"
          >
            {{ user?.status === 0 ? '启用' : '禁用' }}
          </NTag>
        </NDescriptionsItem>
        <NDescriptionsItem label="创建时间">{{ formatDateTime(user?.createdAt) }}</NDescriptionsItem>
        <NDescriptionsItem label="更新时间">{{ formatDateTime(user?.updatedAt) }}</NDescriptionsItem>
      </NDescriptions>
    </NCard>
  </div>
</template>
