<script setup lang="ts">
import { computed, onMounted, reactive, ref, watch } from 'vue'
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
import { SaveOutline } from '@vicons/ionicons5'
import {
  createTag,
  fetchTag,
  fetchTagMeta,
  updateTag,
  type TagMeta,
} from '@/api/tags'

const route = useRoute()
const router = useRouter()
const message = useMessage()
const editingId = computed(() => (typeof route.params.id === 'string' ? route.params.id : ''))
const isEdit = computed(() => Boolean(editingId.value))
const loading = ref(false)
const saving = ref(false)
const meta = ref<TagMeta | null>(null)

const form = reactive({
  name: '',
  description: '',
  tagType: '',
  parentId: null as string | null,
  idx: 0,
})

const parentOptions = computed(() => {
  const list = meta.value?.parentOptions || []
  return list
    .filter((o) => {
      if (isEdit.value && o.id === editingId.value) return false
      if (form.tagType && o.tagType !== form.tagType) return false
      return true
    })
    .map((o) => ({ label: o.label || o.name, value: o.id }))
})

watch(
  () => form.tagType,
  () => {
    if (form.parentId && !parentOptions.value.some((o) => o.value === form.parentId)) {
      form.parentId = null
    }
  },
)

async function load() {
  loading.value = true
  try {
    meta.value = await fetchTagMeta()
    if (isEdit.value) {
      const tag = await fetchTag(editingId.value)
      form.name = tag.name
      form.description = tag.description || ''
      form.tagType = tag.tagType
      form.parentId = tag.parentId || null
      form.idx = tag.idx ?? 0
    }
  } catch (e) {
    message.error(e instanceof Error ? e.message : '加载失败')
  } finally {
    loading.value = false
  }
}

async function onSubmit() {
  if (!form.name.trim() || !form.tagType.trim()) {
    message.warning('请填写名称和类型')
    return
  }
  saving.value = true
  try {
    const payload = {
      name: form.name.trim(),
      description: form.description,
      tagType: form.tagType.trim(),
      parentId: form.parentId,
      idx: form.idx,
    }
    if (isEdit.value) {
      await updateTag(editingId.value, payload)
      message.success('已更新')
    } else {
      await createTag(payload)
      message.success('已创建')
    }
    await router.push({ name: 'tags' })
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
          <NInput v-model:value="form.name" maxlength="100" />
        </NFormItem>
        <NFormItem label="类型" required>
          <NSelect
            v-model:value="form.tagType"
            filterable
            tag
            :options="(meta?.tagTypes || []).map((t) => ({ label: t, value: t }))"
            placeholder="选择或输入新类型"
          />
        </NFormItem>
        <NFormItem label="上级标签">
          <NSelect
            v-model:value="form.parentId"
            clearable
            filterable
            :options="parentOptions"
            placeholder="不选则为顶级"
          />
        </NFormItem>
        <NFormItem label="排序">
          <NInputNumber v-model:value="form.idx" :min="0" class="w-40" />
        </NFormItem>
        <NFormItem label="描述">
          <NInput v-model:value="form.description" type="textarea" :rows="3" maxlength="500" />
        </NFormItem>
      </NForm>
      <div class="flex justify-end gap-3 border-t border-slate-100 bg-slate-50/80 px-6 py-4 md:px-8">
        <NButton @click="router.push({ name: 'tags' })">取消</NButton>
        <NButton type="primary" :loading="saving" @click="onSubmit">
          <template #icon><NIcon><SaveOutline /></NIcon></template>
          保存
        </NButton>
      </div>
    </NCard>
  </div>
</template>
