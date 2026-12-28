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
  NSwitch,
  NUpload,
  useMessage,
  type UploadFileInfo,
} from 'naive-ui'
import { SaveOutline } from '@vicons/ionicons5'
import {
  createCmsPage,
  fetchCmsPage,
  updateCmsPage,
} from '@/api/cmsPages'
import { uploadCmsImage } from '@/api/cmsBanners'
import HtmlEditor from '@/components/HtmlEditor.vue'

const route = useRoute()
const router = useRouter()
const message = useMessage()
const editingId = computed(() => (typeof route.params.id === 'string' ? route.params.id : ''))
const isEdit = computed(() => Boolean(editingId.value))
const loading = ref(false)
const saving = ref(false)
const systemPage = ref(false)

const form = reactive({
  slug: '',
  title: '',
  content: '',
  sortOrder: 0,
  seoTitle: '',
  seoDescription: '',
  seoKeywords: '',
  ogImage: '',
  noIndex: false,
})

async function load() {
  if (!isEdit.value) return
  loading.value = true
  try {
    const row = await fetchCmsPage(editingId.value)
    form.slug = row.slug
    form.title = row.title
    form.content = row.content || ''
    form.sortOrder = row.sortOrder ?? 0
    form.seoTitle = row.seoTitle || ''
    form.seoDescription = row.seoDescription || ''
    form.seoKeywords = row.seoKeywords || ''
    form.ogImage = row.ogImage || ''
    form.noIndex = Boolean(row.noIndex)
    systemPage.value = row.pageType === 'system'
  } catch (e) {
    message.error(e instanceof Error ? e.message : '加载失败')
  } finally {
    loading.value = false
  }
}

async function onUploadOg({ file }: { file: UploadFileInfo }) {
  if (!(file.file instanceof File)) return
  try {
    const res = await uploadCmsImage(file.file)
    form.ogImage = res.url
    message.success('图片已上传')
  } catch (e) {
    message.error(e instanceof Error ? e.message : '上传失败')
  }
}

async function onSubmit() {
  if (!form.slug.trim() || !form.title.trim() || !form.content.trim()) {
    message.warning('请填写 slug、标题与内容')
    return
  }
  if (!systemPage.value && !/^[a-z0-9]+(?:-[a-z0-9]+)*$/.test(form.slug.trim())) {
    message.warning('Slug 仅允许小写字母、数字与连字符')
    return
  }
  saving.value = true
  try {
    const payload = {
      slug: form.slug.trim(),
      title: form.title.trim(),
      content: form.content,
      sortOrder: form.sortOrder,
      seoTitle: form.seoTitle.trim() || undefined,
      seoDescription: form.seoDescription.trim() || undefined,
      seoKeywords: form.seoKeywords.trim() || undefined,
      ogImage: form.ogImage.trim() || undefined,
      noIndex: form.noIndex,
    }
    if (isEdit.value) {
      await updateCmsPage(editingId.value, payload)
      message.success('已更新')
    } else {
      await createCmsPage(payload)
      message.success('已创建')
    }
    await router.push({ name: 'cms-pages' })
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
      <NForm label-placement="top" class="max-w-3xl">
        <NFormItem label="Slug" required>
          <NInput
            v-model:value="form.slug"
            maxlength="100"
            :disabled="systemPage"
            placeholder="如 about"
          />
          <template #feedback>
            <span class="text-slate-400">
              {{
                systemPage
                  ? '系统页面 slug 不可修改'
                  : '仅小写字母、数字与连字符；用于公开访问路径'
              }}
            </span>
          </template>
        </NFormItem>
        <NFormItem label="标题" required>
          <NInput v-model:value="form.title" maxlength="200" />
        </NFormItem>
        <NFormItem label="内容" required>
          <HtmlEditor v-model="form.content" :height="400" />
        </NFormItem>
        <NFormItem label="排序">
          <NInputNumber v-model:value="form.sortOrder" :min="0" class="w-40" />
        </NFormItem>
        <NFormItem label="SEO Title">
          <NInput v-model:value="form.seoTitle" maxlength="200" placeholder="默认使用页面标题" />
        </NFormItem>
        <NFormItem label="SEO Description">
          <NInput v-model:value="form.seoDescription" type="textarea" :rows="2" maxlength="500" />
        </NFormItem>
        <NFormItem label="SEO Keywords">
          <NInput v-model:value="form.seoKeywords" maxlength="500" />
        </NFormItem>
        <NFormItem label="OG 图片">
          <div class="flex w-full flex-col gap-2">
            <NInput v-model:value="form.ogImage" placeholder="图片 URL 或上传" />
            <NUpload
              :show-file-list="false"
              :default-upload="false"
              accept="image/*"
              @change="({ file }) => onUploadOg({ file })"
            >
              <NButton size="small">上传图片</NButton>
            </NUpload>
          </div>
        </NFormItem>
        <NFormItem label="禁止索引（noindex）">
          <NSwitch v-model:value="form.noIndex" />
        </NFormItem>
      </NForm>
      <div class="mt-4 flex justify-end gap-2">
        <NButton @click="router.push({ name: 'cms-pages' })">取消</NButton>
        <NButton type="primary" :loading="saving" @click="onSubmit">
          <template #icon><NIcon><SaveOutline /></NIcon></template>
          保存
        </NButton>
      </div>
    </NCard>
  </div>
</template>
