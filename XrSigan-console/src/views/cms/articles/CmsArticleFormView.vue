<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import {
  NButton,
  NCard,
  NDatePicker,
  NForm,
  NFormItem,
  NIcon,
  NInput,
  NInputNumber,
  NSelect,
  NSwitch,
  NUpload,
  useMessage,
  type UploadFileInfo,
} from 'naive-ui'
import { SaveOutline } from '@vicons/ionicons5'
import {
  createCmsArticle,
  fetchCmsArticle,
  fetchCmsArticleMeta,
  updateCmsArticle,
  type CmsArticleMeta,
} from '@/api/cmsArticles'
import { uploadCmsImage } from '@/api/cmsBanners'
import HtmlEditor from '@/components/HtmlEditor.vue'

const route = useRoute()
const router = useRouter()
const message = useMessage()
const editingId = computed(() => (typeof route.params.id === 'string' ? route.params.id : ''))
const isEdit = computed(() => Boolean(editingId.value))
const loading = ref(false)
const saving = ref(false)
const meta = ref<CmsArticleMeta | null>(null)
const publishedAtTs = ref<number | null>(null)

const form = reactive({
  slug: '',
  title: '',
  summary: '',
  content: '',
  coverImageUrl: '',
  category: 'news',
  author: '',
  sortOrder: 0,
  seoTitle: '',
  seoDescription: '',
  seoKeywords: '',
  ogImage: '',
  noIndex: false,
})

function pad(n: number) {
  return String(n).padStart(2, '0')
}

function toPublishedAtPayload(ts: number | null): string | null {
  if (ts == null) return null
  const d = new Date(ts)
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}T${pad(d.getHours())}:${pad(d.getMinutes())}:00`
}

function parsePublishedAt(value?: string | number[] | null): number | null {
  if (value == null || value === '') return null
  if (Array.isArray(value)) {
    const [y, m, d, h = 0, min = 0] = value
    return new Date(y, m - 1, d, h, min).getTime()
  }
  const d = new Date(value)
  return Number.isNaN(d.getTime()) ? null : d.getTime()
}

async function load() {
  loading.value = true
  try {
    meta.value = await fetchCmsArticleMeta()
    if (isEdit.value) {
      const row = await fetchCmsArticle(editingId.value)
      form.slug = row.slug
      form.title = row.title
      form.summary = row.summary || ''
      form.content = row.content || ''
      form.coverImageUrl = row.coverImageUrl || ''
      form.category = row.category || 'news'
      form.author = row.author || ''
      form.sortOrder = row.sortOrder ?? 0
      form.seoTitle = row.seoTitle || ''
      form.seoDescription = row.seoDescription || ''
      form.seoKeywords = row.seoKeywords || ''
      form.ogImage = row.ogImage || ''
      form.noIndex = Boolean(row.noIndex)
      publishedAtTs.value = parsePublishedAt(row.publishedAt as string | number[] | null | undefined)
    }
  } catch (e) {
    message.error(e instanceof Error ? e.message : '加载失败')
  } finally {
    loading.value = false
  }
}

async function onUploadCover({ file }: { file: UploadFileInfo }) {
  if (!(file.file instanceof File)) return
  try {
    const res = await uploadCmsImage(file.file)
    form.coverImageUrl = res.url
    message.success('封面已上传')
  } catch (e) {
    message.error(e instanceof Error ? e.message : '上传失败')
  }
}

async function onUploadOg({ file }: { file: UploadFileInfo }) {
  if (!(file.file instanceof File)) return
  try {
    const res = await uploadCmsImage(file.file)
    form.ogImage = res.url
    message.success('OG 图片已上传')
  } catch (e) {
    message.error(e instanceof Error ? e.message : '上传失败')
  }
}

async function onSubmit() {
  if (!form.slug.trim() || !form.title.trim() || !form.content.trim() || !form.category) {
    message.warning('请填写 slug、标题、分类与内容')
    return
  }
  if (!/^[a-z0-9]+(?:-[a-z0-9]+)*$/.test(form.slug.trim())) {
    message.warning('Slug 仅允许小写字母、数字与连字符')
    return
  }
  saving.value = true
  try {
    const payload = {
      slug: form.slug.trim(),
      title: form.title.trim(),
      content: form.content,
      category: form.category,
      summary: form.summary.trim() || undefined,
      coverImageUrl: form.coverImageUrl.trim() || undefined,
      author: form.author.trim() || undefined,
      publishedAt: toPublishedAtPayload(publishedAtTs.value),
      sortOrder: form.sortOrder,
      seoTitle: form.seoTitle.trim() || undefined,
      seoDescription: form.seoDescription.trim() || undefined,
      seoKeywords: form.seoKeywords.trim() || undefined,
      ogImage: form.ogImage.trim() || undefined,
      noIndex: form.noIndex,
    }
    if (isEdit.value) {
      await updateCmsArticle(editingId.value, payload)
      message.success('已更新')
    } else {
      await createCmsArticle(payload)
      message.success('已创建')
    }
    await router.push({ name: 'cms-articles' })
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
          <NInput v-model:value="form.slug" maxlength="100" placeholder="如 company-news" />
          <template #feedback>
            <span class="text-slate-400">仅小写字母、数字与连字符；用于公开访问路径</span>
          </template>
        </NFormItem>
        <NFormItem label="标题" required>
          <NInput v-model:value="form.title" maxlength="200" />
        </NFormItem>
        <NFormItem label="分类" required>
          <NSelect
            v-model:value="form.category"
            :options="(meta?.categories || []).map((c) => ({ label: c.label, value: c.value }))"
          />
        </NFormItem>
        <NFormItem label="摘要">
          <NInput v-model:value="form.summary" type="textarea" :rows="2" maxlength="500" />
        </NFormItem>
        <NFormItem label="封面图">
          <div class="flex w-full flex-col gap-2">
            <NInput v-model:value="form.coverImageUrl" placeholder="图片 URL 或上传" />
            <div class="flex items-center gap-3">
              <NUpload
                :show-file-list="false"
                :default-upload="false"
                accept="image/*"
                @change="({ file }) => onUploadCover({ file })"
              >
                <NButton size="small">上传封面</NButton>
              </NUpload>
              <img
                v-if="form.coverImageUrl"
                :src="form.coverImageUrl"
                alt="cover"
                class="h-16 max-w-[160px] rounded border border-slate-200 object-cover"
              />
            </div>
          </div>
        </NFormItem>
        <NFormItem label="内容" required>
          <HtmlEditor v-model="form.content" :height="400" />
        </NFormItem>
        <div class="grid grid-cols-1 gap-x-4 md:grid-cols-2">
          <NFormItem label="作者">
            <NInput v-model:value="form.author" maxlength="100" />
          </NFormItem>
          <NFormItem label="发布时间">
            <NDatePicker
              v-model:value="publishedAtTs"
              type="datetime"
              clearable
              class="w-full"
            />
          </NFormItem>
        </div>
        <NFormItem label="排序">
          <NInputNumber v-model:value="form.sortOrder" :min="0" class="w-40" />
        </NFormItem>
        <NFormItem label="SEO Title">
          <NInput v-model:value="form.seoTitle" maxlength="200" placeholder="默认使用文章标题" />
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
        <NButton @click="router.push({ name: 'cms-articles' })">取消</NButton>
        <NButton type="primary" :loading="saving" @click="onSubmit">
          <template #icon><NIcon><SaveOutline /></NIcon></template>
          保存
        </NButton>
      </div>
    </NCard>
  </div>
</template>
