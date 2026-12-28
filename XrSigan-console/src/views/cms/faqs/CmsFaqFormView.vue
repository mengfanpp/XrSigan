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
import { createCmsFaq, fetchCmsFaq, updateCmsFaq } from '@/api/cmsFaqs'

const route = useRoute()
const router = useRouter()
const message = useMessage()
const editingId = computed(() => (typeof route.params.id === 'string' ? route.params.id : ''))
const isEdit = computed(() => Boolean(editingId.value))
const loading = ref(false)
const saving = ref(false)
const form = reactive({
  question: '',
  answer: '',
  category: '',
  sortOrder: 0,
})

async function load() {
  if (!isEdit.value) return
  loading.value = true
  try {
    const row = await fetchCmsFaq(editingId.value)
    form.question = row.question
    form.answer = row.answer
    form.category = row.category || ''
    form.sortOrder = row.sortOrder ?? 0
  } catch (e) {
    message.error(e instanceof Error ? e.message : '加载失败')
  } finally {
    loading.value = false
  }
}

async function onSubmit() {
  if (!form.question.trim() || !form.answer.trim()) {
    message.warning('请填写问题与回答')
    return
  }
  saving.value = true
  try {
    const payload = {
      question: form.question.trim(),
      answer: form.answer.trim(),
      category: form.category.trim() || undefined,
      sortOrder: form.sortOrder,
    }
    if (isEdit.value) {
      await updateCmsFaq(editingId.value, payload)
      message.success('已更新')
    } else {
      await createCmsFaq(payload)
      message.success('已创建')
    }
    await router.push({ name: 'cms-faqs' })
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
        <NFormItem label="问题" required>
          <NInput v-model:value="form.question" placeholder="问题标题" />
        </NFormItem>
        <NFormItem label="回答" required>
          <NInput v-model:value="form.answer" type="textarea" :rows="6" placeholder="回答内容" />
        </NFormItem>
        <NFormItem label="分类">
          <NInput v-model:value="form.category" placeholder="可选分类" />
        </NFormItem>
        <NFormItem label="排序">
          <NInputNumber v-model:value="form.sortOrder" :min="0" class="w-40" />
        </NFormItem>
      </NForm>
      <div class="mt-4 flex justify-end gap-2">
        <NButton @click="router.push({ name: 'cms-faqs' })">取消</NButton>
        <NButton type="primary" :loading="saving" @click="onSubmit">
          <template #icon><NIcon><SaveOutline /></NIcon></template>
          保存
        </NButton>
      </div>
    </NCard>
  </div>
</template>
