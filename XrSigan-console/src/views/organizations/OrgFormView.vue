<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import {
  NButton,
  NCard,
  NForm,
  NFormItem,
  NIcon,
  NInput,
  NInputNumber,
  NSelect,
  useMessage,
} from 'naive-ui'
import { ArrowBackOutline, SaveOutline } from '@vicons/ionicons5'
import {
  createOrganization,
  fetchOrgMeta,
  fetchOrganization,
  fetchOrganizations,
  updateOrganization,
  type AdminOrganization,
  type OrgMeta,
} from '@/api/organizations'
import OrgTreePicker from '@/components/OrgTreePicker.vue'

const route = useRoute()
const router = useRouter()
const message = useMessage()
const editingId = computed(() => (typeof route.params.id === 'string' ? route.params.id : ''))
const isEdit = computed(() => Boolean(editingId.value))
const loading = ref(false)
const saving = ref(false)
const meta = ref<OrgMeta | null>(null)
const orgTree = ref<AdminOrganization[]>([])
const parentDisplayName = ref<string | null>(null)

const form = reactive({
  name: '',
  orgCode: '',
  orgType: 'DEPARTMENT',
  parentId: null as string | null,
  manager: '',
  phone: '',
  email: '',
  address: '',
  sortOrder: 0,
  remarks: '',
})

const excludeIds = computed(() => {
  if (!isEdit.value || !editingId.value) return [] as string[]
  const ids: string[] = []
  const collect = (nodes: AdminOrganization[], target: string): boolean => {
    for (const n of nodes) {
      if (n.id === target) {
        ids.push(n.id)
        const stack = [...(n.children || [])]
        while (stack.length) {
          const cur = stack.pop()!
          ids.push(cur.id)
          if (cur.children?.length) stack.push(...cur.children)
        }
        return true
      }
      if (n.children?.length && collect(n.children, target)) return true
    }
    return false
  }
  collect(orgTree.value, editingId.value)
  return ids
})

async function load() {
  loading.value = true
  try {
    const [metaData, treeData] = await Promise.all([
      fetchOrgMeta(isEdit.value ? editingId.value : undefined),
      fetchOrganizations(),
    ])
    meta.value = metaData
    orgTree.value = treeData || []

    if (isEdit.value) {
      const org = await fetchOrganization(editingId.value)
      form.name = org.name
      form.orgCode = org.orgCode || ''
      form.orgType = org.orgType || 'DEPARTMENT'
      form.parentId = org.parentId || null
      form.manager = org.manager || ''
      form.phone = org.phone || ''
      form.email = org.email || ''
      form.address = org.address || ''
      form.sortOrder = org.sortOrder ?? 0
      form.remarks = org.remarks || ''
      parentDisplayName.value = org.parentName || null
    } else {
      const q = route.query.parentId
      if (typeof q === 'string' && q) {
        form.parentId = q
      }
    }
  } catch (e) {
    message.error(e instanceof Error ? e.message : '加载失败')
  } finally {
    loading.value = false
  }
}

async function onSubmit() {
  if (!form.name.trim()) {
    message.warning('请填写组织名称')
    return
  }
  saving.value = true
  try {
    const payload = {
      name: form.name.trim(),
      orgCode: form.orgCode || null,
      orgType: form.orgType,
      parentId: form.parentId,
      manager: form.manager || null,
      phone: form.phone || null,
      email: form.email || null,
      address: form.address || null,
      sortOrder: form.sortOrder,
      remarks: form.remarks || null,
    }
    if (isEdit.value) {
      await updateOrganization(editingId.value, payload)
      message.success('已更新')
    } else {
      await createOrganization(payload)
      message.success('已创建')
    }
    await router.push({ name: 'organizations' })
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
    <NCard size="small" :loading="loading" content-style="padding: 0">
      <NForm label-placement="left" label-width="96" class="px-6 py-5 md:px-8" @submit.prevent="onSubmit">
        <NFormItem label="名称" required>
          <NInput v-model:value="form.name" />
        </NFormItem>
        <NFormItem label="编码">
          <NInput v-model:value="form.orgCode" placeholder="可选，唯一" />
        </NFormItem>
        <NFormItem label="类型" required>
          <NSelect
            v-model:value="form.orgType"
            :options="(meta?.orgTypes || []).map((t) => ({ label: t.label, value: t.value }))"
          />
        </NFormItem>
        <NFormItem label="上级组织">
          <OrgTreePicker
            v-model="form.parentId"
            v-model:display-name="parentDisplayName"
            :tree="orgTree"
            :exclude-ids="excludeIds"
            placeholder="不选则为顶级"
          />
        </NFormItem>
        <NFormItem label="排序">
          <NInputNumber v-model:value="form.sortOrder" :min="0" class="w-40" />
        </NFormItem>
        <NFormItem label="负责人">
          <NInput v-model:value="form.manager" />
        </NFormItem>
        <NFormItem label="电话">
          <NInput v-model:value="form.phone" />
        </NFormItem>
        <NFormItem label="邮箱">
          <NInput v-model:value="form.email" />
        </NFormItem>
        <NFormItem label="地址">
          <NInput v-model:value="form.address" />
        </NFormItem>
        <NFormItem label="备注">
          <NInput v-model:value="form.remarks" type="textarea" :rows="3" />
        </NFormItem>
      </NForm>

      <div class="flex justify-end gap-3 border-t border-slate-100 bg-slate-50/80 px-6 py-4 md:px-8">
        <NButton @click="router.push({ name: 'organizations' })">
          <template #icon><NIcon><ArrowBackOutline /></NIcon></template>
          取消
        </NButton>
        <NButton type="primary" :loading="saving" @click="onSubmit">
          <template #icon><NIcon><SaveOutline /></NIcon></template>
          保存
        </NButton>
      </div>
    </NCard>
  </div>
</template>
