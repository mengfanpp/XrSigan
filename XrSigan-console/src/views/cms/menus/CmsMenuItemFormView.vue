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
  NSwitch,
  useMessage,
} from 'naive-ui'
import { SaveOutline } from '@vicons/ionicons5'
import {
  createCmsMenuItem,
  fetchCmsMenuItem,
  fetchCmsMenuParentOptions,
  updateCmsMenuItem,
  type CmsMenuParentOption,
} from '@/api/cmsMenus'

const route = useRoute()
const router = useRouter()
const message = useMessage()

const menuId = computed(() => (typeof route.params.menuId === 'string' ? route.params.menuId : ''))
const editingId = computed(() => (typeof route.params.itemId === 'string' ? route.params.itemId : ''))
const isEdit = computed(() => Boolean(editingId.value))
const loading = ref(false)
const saving = ref(false)
const parentOptions = ref<CmsMenuParentOption[]>([])

const form = reactive({
  title: '',
  urlType: 'internal',
  url: '',
  target: '_self',
  sortOrder: 0,
  visible: true,
  parentId: '' as string,
})

const parentSelectOptions = computed(() => [
  { label: '（顶级）', value: '' },
  ...parentOptions.value.map((o) => ({
    label: `${'—'.repeat(o.depth)} ${o.label}`.trim(),
    value: o.id,
  })),
])

async function load() {
  if (!menuId.value) return
  loading.value = true
  try {
    parentOptions.value = await fetchCmsMenuParentOptions(
      menuId.value,
      isEdit.value ? editingId.value : undefined,
    )
    if (isEdit.value) {
      const row = await fetchCmsMenuItem(editingId.value)
      form.title = row.title
      form.urlType = row.urlType || 'internal'
      form.url = row.url
      form.target = row.target || '_self'
      form.sortOrder = row.sortOrder ?? 0
      form.visible = row.visible !== false
      form.parentId = row.parentId || ''
    } else if (typeof route.query.parentId === 'string') {
      form.parentId = route.query.parentId
    }
  } catch (e) {
    message.error(e instanceof Error ? e.message : '加载失败')
  } finally {
    loading.value = false
  }
}

async function onSubmit() {
  if (!form.title.trim() || !form.url.trim() || !form.urlType) {
    message.warning('请填写标题、链接类型与地址')
    return
  }
  saving.value = true
  try {
    const payload = {
      title: form.title.trim(),
      urlType: form.urlType,
      url: form.url.trim(),
      target: form.target || '_self',
      sortOrder: form.sortOrder,
      visible: form.visible,
      parentId: form.parentId || null,
    }
    if (isEdit.value) {
      await updateCmsMenuItem(editingId.value, payload)
      message.success('已更新')
    } else {
      await createCmsMenuItem(menuId.value, payload)
      message.success('已创建')
    }
    await router.push({ name: 'cms-menus-items', params: { menuId: menuId.value } })
  } catch (e) {
    message.error(e instanceof Error ? e.message : '保存失败')
  } finally {
    saving.value = false
  }
}

onMounted(() => void load())
</script>

<template>
  <div class="mx-auto w-full max-w-6xl">
    <NCard size="small" :loading="loading">
      <NForm label-placement="top" class="max-w-xl">
        <NFormItem label="标题" required>
          <NInput v-model:value="form.title" maxlength="100" />
        </NFormItem>
        <NFormItem label="父级菜单">
          <NSelect
            v-model:value="form.parentId"
            :options="parentSelectOptions"
            clearable
            placeholder="顶级"
          />
          <template #feedback>
            <span class="text-slate-400">最多三级；不可选自身或其子级</span>
          </template>
        </NFormItem>
        <NFormItem label="链接类型" required>
          <NSelect
            v-model:value="form.urlType"
            :options="[
              { label: '站内链接', value: 'internal' },
              { label: '外部链接', value: 'external' },
            ]"
          />
        </NFormItem>
        <NFormItem label="链接地址" required>
          <NInput
            v-model:value="form.url"
            maxlength="500"
            :placeholder="form.urlType === 'external' ? 'https://...' : '/about'"
          />
        </NFormItem>
        <NFormItem label="打开方式">
          <NSelect
            v-model:value="form.target"
            :options="[
              { label: '当前窗口', value: '_self' },
              { label: '新窗口', value: '_blank' },
            ]"
          />
        </NFormItem>
        <NFormItem label="排序">
          <NInputNumber v-model:value="form.sortOrder" :min="0" class="w-40" />
        </NFormItem>
        <NFormItem label="显示">
          <NSwitch v-model:value="form.visible" />
        </NFormItem>
      </NForm>
      <div class="mt-4 flex justify-end gap-2">
        <NButton @click="router.push({ name: 'cms-menus-items', params: { menuId } })">取消</NButton>
        <NButton type="primary" :loading="saving" @click="onSubmit">
          <template #icon><NIcon><SaveOutline /></NIcon></template>
          保存
        </NButton>
      </div>
    </NCard>
  </div>
</template>
