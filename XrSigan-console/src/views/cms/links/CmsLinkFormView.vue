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
  NUpload,
  useMessage,
  type UploadFileInfo,
} from 'naive-ui'
import { SaveOutline } from '@vicons/ionicons5'
import { createCmsLink, fetchCmsLink, updateCmsLink } from '@/api/cmsLinks'
import { uploadCmsImage } from '@/api/cmsBanners'

const route = useRoute()
const router = useRouter()
const message = useMessage()
const editingId = computed(() => (typeof route.params.id === 'string' ? route.params.id : ''))
const isEdit = computed(() => Boolean(editingId.value))
const loading = ref(false)
const saving = ref(false)
const form = reactive({
  name: '',
  url: '',
  logoUrl: '',
  description: '',
  sortOrder: 0,
})

async function load() {
  if (!isEdit.value) return
  loading.value = true
  try {
    const row = await fetchCmsLink(editingId.value)
    form.name = row.name
    form.url = row.url
    form.logoUrl = row.logoUrl || ''
    form.description = row.description || ''
    form.sortOrder = row.sortOrder ?? 0
  } catch (e) {
    message.error(e instanceof Error ? e.message : '加载失败')
  } finally {
    loading.value = false
  }
}

async function onUpload({ file }: { file: UploadFileInfo }) {
  if (!(file.file instanceof File)) return
  try {
    const res = await uploadCmsImage(file.file)
    form.logoUrl = res.url
    message.success('Logo 已上传')
  } catch (e) {
    message.error(e instanceof Error ? e.message : '上传失败')
  }
}

async function onSubmit() {
  if (!form.name.trim() || !form.url.trim()) {
    message.warning('请填写名称和链接')
    return
  }
  saving.value = true
  try {
    const payload = {
      name: form.name.trim(),
      url: form.url.trim(),
      logoUrl: form.logoUrl.trim() || undefined,
      description: form.description.trim() || undefined,
      sortOrder: form.sortOrder,
    }
    if (isEdit.value) {
      await updateCmsLink(editingId.value, payload)
      message.success('已更新')
    } else {
      await createCmsLink(payload)
      message.success('已创建')
    }
    await router.push({ name: 'cms-links' })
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
        <NFormItem label="名称" required>
          <NInput v-model:value="form.name" placeholder="链接名称" />
        </NFormItem>
        <NFormItem label="URL" required>
          <NInput v-model:value="form.url" placeholder="https://" />
        </NFormItem>
        <NFormItem label="Logo">
          <div class="flex w-full flex-col gap-2">
            <NInput v-model:value="form.logoUrl" placeholder="Logo URL，或下方上传" />
            <NUpload :max="1" accept="image/*" :default-upload="false" @change="({ file }) => onUpload({ file })">
              <NButton size="small">上传图片</NButton>
            </NUpload>
            <img
              v-if="form.logoUrl"
              :src="form.logoUrl"
              class="h-16 w-16 rounded border border-slate-200 object-contain"
              alt="logo"
            />
          </div>
        </NFormItem>
        <NFormItem label="描述">
          <NInput v-model:value="form.description" type="textarea" :rows="3" placeholder="可选描述" />
        </NFormItem>
        <NFormItem label="排序">
          <NInputNumber v-model:value="form.sortOrder" :min="0" class="w-40" />
        </NFormItem>
      </NForm>
      <div class="mt-4 flex justify-end gap-2">
        <NButton @click="router.push({ name: 'cms-links' })">取消</NButton>
        <NButton type="primary" :loading="saving" @click="onSubmit">
          <template #icon><NIcon><SaveOutline /></NIcon></template>
          保存
        </NButton>
      </div>
    </NCard>
  </div>
</template>
