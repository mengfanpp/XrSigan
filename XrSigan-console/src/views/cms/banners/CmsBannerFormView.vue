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
  NUpload,
  useMessage,
  type UploadFileInfo,
} from 'naive-ui'
import { SaveOutline } from '@vicons/ionicons5'
import {
  createCmsBanner,
  fetchCmsBanner,
  fetchCmsBannerMeta,
  updateCmsBanner,
  uploadCmsImage,
  type CmsBannerMeta,
} from '@/api/cmsBanners'

const route = useRoute()
const router = useRouter()
const message = useMessage()
const editingId = computed(() => (typeof route.params.id === 'string' ? route.params.id : ''))
const isEdit = computed(() => Boolean(editingId.value))
const loading = ref(false)
const saving = ref(false)
const meta = ref<CmsBannerMeta | null>(null)
const form = reactive({
  title: '',
  imageUrl: '',
  linkUrl: '',
  linkTarget: '_self',
  position: 'home',
  sortOrder: 0,
})

async function load() {
  loading.value = true
  try {
    meta.value = await fetchCmsBannerMeta()
    if (isEdit.value) {
      const row = await fetchCmsBanner(editingId.value)
      form.title = row.title || ''
      form.imageUrl = row.imageUrl
      form.linkUrl = row.linkUrl || ''
      form.linkTarget = row.linkTarget || '_self'
      form.position = row.position || 'home'
      form.sortOrder = row.sortOrder ?? 0
    }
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
    form.imageUrl = res.url
    message.success('图片已上传')
  } catch (e) {
    message.error(e instanceof Error ? e.message : '上传失败')
  }
}

async function onSubmit() {
  if (!form.imageUrl.trim() || !form.position.trim()) {
    message.warning('请填写图片与展示位置')
    return
  }
  saving.value = true
  try {
    const payload = {
      title: form.title.trim() || undefined,
      imageUrl: form.imageUrl.trim(),
      linkUrl: form.linkUrl.trim() || undefined,
      linkTarget: form.linkTarget,
      position: form.position,
      sortOrder: form.sortOrder,
    }
    if (isEdit.value) {
      await updateCmsBanner(editingId.value, payload)
      message.success('已更新')
    } else {
      await createCmsBanner(payload)
      message.success('已创建')
    }
    await router.push({ name: 'cms-banners' })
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
        <NFormItem label="标题">
          <NInput v-model:value="form.title" placeholder="可选标题" />
        </NFormItem>
        <NFormItem label="图片" required>
          <div class="flex w-full flex-col gap-2">
            <NInput v-model:value="form.imageUrl" placeholder="图片 URL，或下方上传" />
            <NUpload :max="1" accept="image/*" :default-upload="false" @change="({ file }) => onUpload({ file })">
              <NButton size="small">上传图片</NButton>
            </NUpload>
            <img
              v-if="form.imageUrl"
              :src="form.imageUrl"
              class="h-28 max-w-md rounded border border-slate-200 object-contain"
              alt="banner"
            />
          </div>
        </NFormItem>
        <NFormItem label="跳转链接">
          <NInput v-model:value="form.linkUrl" placeholder="可选 https://" />
        </NFormItem>
        <NFormItem label="打开方式">
          <NSelect
            v-model:value="form.linkTarget"
            :options="(meta?.linkTargets || []).map((t) => ({ label: t.label, value: t.value }))"
          />
        </NFormItem>
        <NFormItem label="展示位置" required>
          <NSelect
            v-model:value="form.position"
            :options="(meta?.positions || []).map((p) => ({ label: p.label, value: p.value }))"
          />
        </NFormItem>
        <NFormItem label="排序">
          <NInputNumber v-model:value="form.sortOrder" :min="0" class="w-40" />
        </NFormItem>
      </NForm>
      <div class="mt-4 flex justify-end gap-2">
        <NButton @click="router.push({ name: 'cms-banners' })">取消</NButton>
        <NButton type="primary" :loading="saving" @click="onSubmit">
          <template #icon><NIcon><SaveOutline /></NIcon></template>
          保存
        </NButton>
      </div>
    </NCard>
  </div>
</template>
