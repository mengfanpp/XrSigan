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
import { fetchRole, fetchRoleMeta, type AdminRole, type RoleMeta } from '@/api/roles'

const route = useRoute()
const router = useRouter()
const message = useMessage()
const loading = ref(false)
const role = ref<AdminRole | null>(null)
const meta = ref<RoleMeta | null>(null)

const roleId = computed(() => String(route.params.id || ''))

function formatDateTime(value?: string | null) {
  if (!value) return '—'
  return String(value).replace('T', ' ').slice(0, 16)
}

const grantedGroups = computed(() => {
  if (!role.value || !meta.value) return []
  const selected = new Set(role.value.permissionIds || [])
  return Object.entries(meta.value.groupedPermissions)
    .map(([resource, perms]) => ({
      resource,
      label: meta.value?.resourceNames?.[resource] || resource,
      perms: perms.filter((p) => selected.has(p.id)),
    }))
    .filter((g) => g.perms.length > 0)
})

async function load() {
  loading.value = true
  try {
    const [roleData, metaData] = await Promise.all([fetchRole(roleId.value), fetchRoleMeta()])
    role.value = roleData
    meta.value = metaData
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
          v-if="role && !role.adminRole"
          type="primary"
          @click="router.push({ name: 'roles-edit', params: { id: roleId } })"
        >
          <template #icon><NIcon><CreateOutline /></NIcon></template>
          编辑
        </NButton>
        <NButton @click="router.push({ name: 'roles' })">
          <template #icon><NIcon><ArrowBackOutline /></NIcon></template>
          返回列表
        </NButton>
      </NSpace>
    </div>

    <NCard size="small" title="基本信息" :loading="loading">
      <NDescriptions label-placement="left" :column="1" bordered size="small">
        <NDescriptionsItem label="角色名称">{{ role?.name || '—' }}</NDescriptionsItem>
        <NDescriptionsItem label="编码">{{ role?.code || '—' }}</NDescriptionsItem>
        <NDescriptionsItem label="类型">
          <NTag size="small" :type="role?.adminRole ? 'warning' : 'default'" :bordered="false">
            {{ role?.adminRole ? '系统角色' : '自定义' }}
          </NTag>
        </NDescriptionsItem>
        <NDescriptionsItem label="权限数">{{ role?.permissionCount ?? 0 }}</NDescriptionsItem>
        <NDescriptionsItem label="描述">{{ role?.description || '—' }}</NDescriptionsItem>
        <NDescriptionsItem label="创建时间">{{ formatDateTime(role?.createdAt) }}</NDescriptionsItem>
        <NDescriptionsItem label="更新时间">{{ formatDateTime(role?.updatedAt) }}</NDescriptionsItem>
      </NDescriptions>
    </NCard>

    <NCard size="small" title="已分配权限">
      <div v-if="grantedGroups.length === 0" class="text-sm text-slate-500">暂无权限</div>
      <div v-else class="space-y-4">
        <div v-for="group in grantedGroups" :key="group.resource">
          <div class="mb-2 text-sm font-medium text-slate-800">{{ group.label }}</div>
          <div class="flex flex-wrap gap-2">
            <NTag
              v-for="perm in group.perms"
              :key="perm.id"
              size="small"
              :bordered="false"
              type="info"
            >
              {{ perm.description || perm.name }}
            </NTag>
          </div>
        </div>
      </div>
    </NCard>
  </div>
</template>
