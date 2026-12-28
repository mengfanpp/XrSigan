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
  useMessage,
} from 'naive-ui'
import { SaveOutline } from '@vicons/ionicons5'
import {
  createTermsRule,
  fetchTermsRule,
  updateTermsRule,
} from '@/api/termsRules'
import HtmlEditor from '@/components/HtmlEditor.vue'

const route = useRoute()
const router = useRouter()
const message = useMessage()
const editingId = computed(() => (typeof route.params.id === 'string' ? route.params.id : ''))
const isEdit = computed(() => Boolean(editingId.value))
const loading = ref(false)
const saving = ref(false)

const form = reactive({
  title: '',
  slug: '',
  content: '',
  sortOrder: 0,
})

async function load() {
  if (!isEdit.value) return
  loading.value = true
  try {
    const rule = await fetchTermsRule(editingId.value)
    form.title = rule.title
    form.slug = rule.slug
    form.content = rule.content || ''
    form.sortOrder = rule.sortOrder ?? 0
  } catch (e) {
    message.error(e instanceof Error ? e.message : '加载失败')
  } finally {
    loading.value = false
  }
}

async function onSubmit() {
  if (!form.title.trim() || !form.slug.trim() || !form.content.trim()) {
    message.warning('请填写标题、访问标识和内容')
    return
  }
  if (!/^[a-z0-9]+(?:-[a-z0-9]+)*$/.test(form.slug.trim())) {
    message.warning('访问标识仅允许小写字母、数字与连字符')
    return
  }
  saving.value = true
  try {
    const payload = {
      title: form.title.trim(),
      slug: form.slug.trim(),
      content: form.content,
      sortOrder: form.sortOrder,
    }
    if (isEdit.value) {
      await updateTermsRule(editingId.value, payload)
      message.success('已更新')
    } else {
      await createTermsRule(payload)
      message.success('已创建')
    }
    await router.push({ name: 'terms-rules' })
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
        <NFormItem label="标题" required>
          <NInput v-model:value="form.title" maxlength="200" />
        </NFormItem>
        <NFormItem label="访问标识" required>
          <NInput v-model:value="form.slug" maxlength="64" placeholder="如 user-agreement" />
          <template #feedback>
            <span class="text-slate-400">仅小写字母、数字与连字符；用于公开访问路径</span>
          </template>
        </NFormItem>
        <NFormItem label="排序">
          <NInputNumber v-model:value="form.sortOrder" :min="0" class="w-40" />
        </NFormItem>
        <NFormItem label="内容" required>
          <HtmlEditor v-model="form.content" :height="520" />
        </NFormItem>
      </NForm>
      <div class="flex justify-end gap-3 border-t border-slate-100 bg-slate-50/80 px-6 py-4 md:px-8">
        <NButton @click="router.push({ name: 'terms-rules' })">取消</NButton>
        <NButton type="primary" :loading="saving" @click="onSubmit">
          <template #icon><NIcon><SaveOutline /></NIcon></template>
          保存
        </NButton>
      </div>
    </NCard>
  </div>
</template>
