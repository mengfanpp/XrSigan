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
  NTag,
  useMessage,
} from 'naive-ui'
import { ArrowBackOutline, CreateOutline } from '@vicons/ionicons5'
import { fetchTermsRule, type AdminTermsRule } from '@/api/termsRules'

const route = useRoute()
const router = useRouter()
const message = useMessage()
const loading = ref(false)
const rule = ref<AdminTermsRule | null>(null)
const ruleId = computed(() => String(route.params.id || ''))

function formatDateTime(value?: string | null) {
  if (!value) return '—'
  return String(value).replace('T', ' ').slice(0, 16)
}

async function load() {
  loading.value = true
  try {
    rule.value = await fetchTermsRule(ruleId.value)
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
        <NButton
          type="primary"
          @click="router.push({ name: 'terms-rules-edit', params: { id: ruleId } })"
        >
          <template #icon><NIcon><CreateOutline /></NIcon></template>
          编辑
        </NButton>
        <NButton @click="router.push({ name: 'terms-rules' })">
          <template #icon><NIcon><ArrowBackOutline /></NIcon></template>
          返回列表
        </NButton>
      </NSpace>
    </div>

    <NCard size="small" title="基本信息" :loading="loading">
      <NDescriptions label-placement="left" :column="1" bordered size="small">
        <NDescriptionsItem label="标题">{{ rule?.title || '—' }}</NDescriptionsItem>
        <NDescriptionsItem label="访问标识">
          <code class="text-xs text-slate-600">{{ rule?.slug || '—' }}</code>
        </NDescriptionsItem>
        <NDescriptionsItem label="排序">{{ rule?.sortOrder ?? 0 }}</NDescriptionsItem>
        <NDescriptionsItem label="状态">
          <NTag
            size="small"
            :type="rule?.status === 0 ? 'success' : 'warning'"
            :bordered="false"
          >
            {{ rule?.status === 0 ? '启用' : '禁用' }}
          </NTag>
        </NDescriptionsItem>
        <NDescriptionsItem label="创建时间">{{ formatDateTime(rule?.createdAt) }}</NDescriptionsItem>
        <NDescriptionsItem label="更新时间">{{ formatDateTime(rule?.updatedAt) }}</NDescriptionsItem>
      </NDescriptions>
    </NCard>

    <NCard size="small" title="内容">
      <div
        v-if="rule?.content"
        class="prose prose-sm max-w-none text-slate-700"
        v-html="rule.content"
      />
      <div v-else class="text-sm text-slate-500">暂无内容</div>
    </NCard>
  </div>
</template>
