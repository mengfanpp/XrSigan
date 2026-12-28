<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import {
  NButton,
  NCard,
  NCheckbox,
  NForm,
  NFormItem,
  NInput,
  useMessage,
} from 'naive-ui'
import { createRole, fetchRole, fetchRoleMeta, updateRole, type RoleMeta } from '@/api/roles'

const route = useRoute()
const router = useRouter()
const message = useMessage()
const editingId = computed(() => (typeof route.params.id === 'string' ? route.params.id : ''))
const isEdit = computed(() => Boolean(editingId.value))
const loading = ref(false)
const saving = ref(false)
const meta = ref<RoleMeta | null>(null)
const form = reactive({
  name: '',
  description: '',
  selectedPermissionIds: [] as string[],
})

type ResourceEntry = {
  resource: string
  label: string
  perms: { id: string; name: string; description?: string; action?: string }[]
}

const resourceEntries = computed<ResourceEntry[]>(() => {
  if (!meta.value) return []
  return Object.entries(meta.value.groupedPermissions).map(([resource, perms]) => ({
    resource,
    label: meta.value?.resourceNames?.[resource] || resource,
    perms,
  }))
})

function moduleChecked(entry: ResourceEntry) {
  return entry.perms.length > 0 && entry.perms.every((p) => form.selectedPermissionIds.includes(p.id))
}

function moduleIndeterminate(entry: ResourceEntry) {
  const count = entry.perms.filter((p) => form.selectedPermissionIds.includes(p.id)).length
  return count > 0 && count < entry.perms.length
}

function toggleModule(entry: ResourceEntry, checked: boolean) {
  const ids = new Set(form.selectedPermissionIds)
  if (checked) {
    entry.perms.forEach((p) => ids.add(p.id))
  } else {
    entry.perms.forEach((p) => ids.delete(p.id))
  }
  form.selectedPermissionIds = [...ids]
}

async function load() {
  loading.value = true
  try {
    meta.value = await fetchRoleMeta()
    if (isEdit.value) {
      const role = await fetchRole(editingId.value)
      form.name = role.name
      form.description = role.description || ''
      form.selectedPermissionIds = role.permissionIds || []
    }
  } catch (e) {
    message.error(e instanceof Error ? e.message : '加载失败')
  } finally {
    loading.value = false
  }
}

async function onSubmit() {
  if (!form.name.trim()) {
    message.warning('请填写角色名称')
    return
  }
  saving.value = true
  try {
    const payload = {
      name: form.name.trim(),
      description: form.description,
      selectedPermissionIds: form.selectedPermissionIds,
    }
    if (isEdit.value) {
      await updateRole(editingId.value, payload)
      message.success('角色已更新')
    } else {
      await createRole(payload)
      message.success('角色已创建')
    }
    await router.push({ name: 'roles' })
  } catch (e) {
    message.error(e instanceof Error ? e.message : '保存失败')
  } finally {
    saving.value = false
  }
}

onMounted(() => void load())
</script>

<template>
  <div class="mx-auto w-full max-w-6xl space-y-4">
    <NCard size="small" :loading="loading">
      <template #header>
        <div class="text-base font-medium">基本信息</div>
      </template>
      <NForm label-placement="top" class="max-w-3xl" @submit.prevent="onSubmit">
        <NFormItem label="角色名称" required>
          <NInput v-model:value="form.name" maxlength="50" placeholder="请输入角色名称" />
          <template #feedback>
            <span class="text-slate-400">角色的显示名称</span>
          </template>
        </NFormItem>
        <NFormItem label="角色描述">
          <NInput
            v-model:value="form.description"
            type="textarea"
            :rows="3"
            maxlength="500"
            placeholder="请输入角色描述"
          />
          <template #feedback>
            <span class="text-slate-400">简要描述该角色的职责和权限</span>
          </template>
        </NFormItem>
      </NForm>
    </NCard>

    <NCard size="small" title="权限分配" content-style="padding-bottom: 0">
      <div class="max-h-[28rem] space-y-5 overflow-auto rounded-lg border border-slate-200 p-4">
        <div v-for="entry in resourceEntries" :key="entry.resource" class="space-y-2">
          <NCheckbox
            :checked="moduleChecked(entry)"
            :indeterminate="moduleIndeterminate(entry)"
            @update:checked="(v) => toggleModule(entry, v)"
          >
            <span class="font-medium text-slate-800">{{ entry.label }}</span>
          </NCheckbox>
          <div class="ml-6 grid gap-2 sm:grid-cols-2 lg:grid-cols-3">
            <NCheckbox
              v-for="perm in entry.perms"
              :key="perm.id"
              :checked="form.selectedPermissionIds.includes(perm.id)"
              @update:checked="
                (checked) => {
                  const ids = new Set(form.selectedPermissionIds)
                  if (checked) ids.add(perm.id)
                  else ids.delete(perm.id)
                  form.selectedPermissionIds = [...ids]
                }
              "
            >
              {{ perm.description || perm.name }}
            </NCheckbox>
          </div>
        </div>
      </div>

      <div class="mt-5 -mx-4 flex justify-end gap-3 border-t border-slate-100 bg-slate-50/80 px-4 py-4">
        <NButton @click="router.push({ name: 'roles' })">取消</NButton>
        <NButton type="primary" :loading="saving" @click="onSubmit">保存</NButton>
      </div>
    </NCard>
  </div>
</template>
