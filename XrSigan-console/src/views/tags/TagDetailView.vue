<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import {
  NButton,
  NCard,
  NDescriptions,
  NDescriptionsItem,
  NIcon,
  NSpace,
  useMessage,
} from 'naive-ui'
import { CreateOutline } from '@vicons/ionicons5'
import { fetchTag, type AdminTag } from '@/api/tags'

const route = useRoute()
const router = useRouter()
const message = useMessage()
const loading = ref(false)
const tag = ref<AdminTag | null>(null)
const tagId = computed(() => String(route.params.id || ''))

function formatDateTime(value?: string | null) {
  if (!value) return '—'
  return String(value).replace('T', ' ').slice(0, 16)
}

async function load() {
  loading.value = true
  try {
    tag.value = await fetchTag(tagId.value)
  } catch (e) {
    message.error(e instanceof Error ? e.message : '加载失败')
  } finally {
    loading.value = false
  }
}

onMounted(() => void load())
</script>

<template>
  <div class="mx-auto w-full max-w-6xl space-y-4">
    <div class="flex justify-end">
      <NSpace>
        <NButton type="primary" @click="router.push({ name: 'tags-edit', params: { id: tagId } })">
          <template #icon><NIcon><CreateOutline /></NIcon></template>
          编辑
        </NButton>
        <NButton @click="router.push({ name: 'tags' })">返回</NButton>
      </NSpace>
    </div>
    <NCard size="small" title="标签详情" :loading="loading">
      <NDescriptions label-placement="left" :column="1" bordered size="small">
        <NDescriptionsItem label="名称">{{ tag?.name || '—' }}</NDescriptionsItem>
        <NDescriptionsItem label="类型">{{ tag?.tagType || '—' }}</NDescriptionsItem>
        <NDescriptionsItem label="上级">{{ tag?.parentName || '—' }}</NDescriptionsItem>
        <NDescriptionsItem label="排序">{{ tag?.idx ?? 0 }}</NDescriptionsItem>
        <NDescriptionsItem label="描述">{{ tag?.description || '—' }}</NDescriptionsItem>
        <NDescriptionsItem label="创建时间">{{ formatDateTime(tag?.createdAt) }}</NDescriptionsItem>
        <NDescriptionsItem label="更新时间">{{ formatDateTime(tag?.updatedAt) }}</NDescriptionsItem>
      </NDescriptions>
    </NCard>
  </div>
</template>
