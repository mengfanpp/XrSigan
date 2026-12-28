<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import {
  NButton,
  NCard,
  NForm,
  NFormItem,
  NIcon,
  NInput,
  NSelect,
  NSpace,
  NSwitch,
  NTag,
  useDialog,
  useMessage,
} from 'naive-ui'
import { FlashOutline, SaveOutline } from '@vicons/ionicons5'
import {
  fetchAiSettings,
  reindexAiKnowledge,
  saveAiSettings,
  testAiSettings,
  AI_AGENT_PROFILE_OPTIONS,
  normalizeAiAgentProfile,
  type AiSettingsForm,
} from '@/api/ai'

const message = useMessage()
const dialog = useDialog()
const router = useRouter()

const loading = ref(false)
const saving = ref(false)
const testing = ref(false)
const reindexing = ref(false)

const emptyForm = (): AiSettingsForm => ({
  baseUrl: '',
  apiKey: '',
  apiKeyMasked: '',
  apiKeyConfigured: false,
  chatModel: '',
  embeddingModel: '',
  toolsEnabled: true,
  defaultAgentProfile: 'assistant',
  source: 'yaml',
})

const form = reactive<AiSettingsForm>(emptyForm())

async function load() {
  loading.value = true
  try {
    const data = await fetchAiSettings()
    Object.assign(form, data, {
      apiKey: '',
      defaultAgentProfile: normalizeAiAgentProfile(data.defaultAgentProfile),
    })
  } catch (e) {
    message.error(e instanceof Error ? e.message : '加载失败')
  } finally {
    loading.value = false
  }
}

async function onTest() {
  testing.value = true
  try {
    const result = await testAiSettings({
      baseUrl: form.baseUrl,
      apiKey: form.apiKey || undefined,
      chatModel: form.chatModel,
      embeddingModel: form.embeddingModel,
    })
    message.success(
      `连接成功：chat=${result.chatModel || form.chatModel}，embedding 维数=${result.embeddingDimensions ?? '?'}`,
    )
  } catch (e) {
    message.error(e instanceof Error ? e.message : '连接失败')
  } finally {
    testing.value = false
  }
}

function promptReindex() {
  dialog.warning({
    title: '需重建知识库索引',
    content:
      '配置已生效。改动了 API Key / Base URL / Embedding 模型后，旧向量可能失效。重建期间知识检索会短暂不可用，是否现在重建？',
    positiveText: '立即重建',
    negativeText: '稍后（去对话页）',
    onPositiveClick: async () => {
      reindexing.value = true
      try {
        const result = await reindexAiKnowledge()
        message.success(
          result.documentCount === 0
            ? '未找到可索引文档'
            : `已重建：${result.documentCount} 篇 → ${result.chunkCount} 块`,
        )
      } catch (e) {
        message.error(e instanceof Error ? e.message : '重建失败')
      } finally {
        reindexing.value = false
      }
    },
    onNegativeClick: () => {
      void router.push({ name: 'ai' })
    },
  })
}

async function onSave() {
  saving.value = true
  try {
    const saved = await saveAiSettings({
      baseUrl: form.baseUrl,
      apiKey: form.apiKey || '',
      chatModel: form.chatModel,
      embeddingModel: form.embeddingModel,
      toolsEnabled: form.toolsEnabled !== false,
      defaultAgentProfile: normalizeAiAgentProfile(form.defaultAgentProfile),
    })
    Object.assign(form, saved, {
      apiKey: '',
      defaultAgentProfile: normalizeAiAgentProfile(saved.defaultAgentProfile),
    })
    if (saved.needsReindex) {
      message.success('已保存并生效')
      promptReindex()
    } else {
      message.success('已保存并生效')
    }
  } catch (e) {
    message.error(e instanceof Error ? e.message : '保存失败')
  } finally {
    saving.value = false
  }
}

onMounted(() => void load())
</script>

<template>
  <div class="mx-auto w-full max-w-3xl space-y-5" :class="{ 'opacity-60': loading }">
    <div class="flex flex-wrap items-start justify-between gap-3">
      <div>
        <p class="text-sm text-slate-500">
          OpenAI 兼容接口（如通义 DashScope）。保存后立即刷新运行时客户端，无需重启。
        </p>
        <div class="mt-2 flex flex-wrap items-center gap-2 text-sm">
          <span class="text-slate-500">当前来源</span>
          <NTag size="small" :type="form.source === 'database' ? 'success' : 'default'" :bordered="false">
            {{ form.source === 'database' ? '数据库（覆盖 YAML）' : 'YAML / 环境变量' }}
          </NTag>
          <NTag
            v-if="form.apiKeyConfigured"
            size="small"
            type="info"
            :bordered="false"
          >
            Key {{ form.apiKeyMasked || '已配置' }}
          </NTag>
        </div>
      </div>
      <NSpace>
        <NButton :loading="testing" :disabled="saving || reindexing" @click="onTest">
          <template #icon><NIcon><FlashOutline /></NIcon></template>
          测试连接
        </NButton>
        <NButton type="primary" :loading="saving" :disabled="testing || reindexing" @click="onSave">
          <template #icon><NIcon><SaveOutline /></NIcon></template>
          保存
        </NButton>
      </NSpace>
    </div>

    <NCard size="small" title="供应商" :bordered="false" class="ring-1 ring-slate-200/80">
      <NForm class="ai-settings-form" label-placement="left" label-width="120" :show-feedback="false">
        <NFormItem label="Base URL">
          <NInput
            v-model:value="form.baseUrl"
            placeholder="https://dashscope.aliyuncs.com/compatible-mode/v1"
          />
        </NFormItem>
        <NFormItem label="API Key">
          <NInput
            v-model:value="form.apiKey"
            type="password"
            show-password-on="click"
            :placeholder="
              form.apiKeyConfigured
                ? `已配置 ${form.apiKeyMasked || ''}，留空则保留`
                : '必填'
            "
          />
        </NFormItem>
        <NFormItem label="对话模型">
          <NInput v-model:value="form.chatModel" placeholder="qwen-plus" />
        </NFormItem>
        <NFormItem label="Embedding 模型">
          <NInput v-model:value="form.embeddingModel" placeholder="text-embedding-v3" />
        </NFormItem>
        <NFormItem label="默认 Profile">
          <div class="flex w-full flex-col gap-1">
            <NSelect
              v-model:value="form.defaultAgentProfile"
              :options="AI_AGENT_PROFILE_OPTIONS"
            />
            <p class="text-xs text-slate-400">
              新对话默认身份。普通助手只依据知识库文档；运维只读 Agent 可调用只读 Tool 查实时数据。对话页仍可临时切换。
            </p>
          </div>
        </NFormItem>
        <NFormItem label="启用 Tool">
          <div class="flex flex-col gap-1">
            <NSwitch v-model:value="form.toolsEnabled" />
            <p class="text-xs text-slate-400">
              仅「运维只读 Agent」会注册工具。关闭后该 Profile 也无法查实时数据。本地 gemma3 等模型经 Ollama 不支持 tools，必须关闭；qwen2.5 / 通义可开启。
            </p>
          </div>
        </NFormItem>
      </NForm>
      <p class="mt-1 text-xs text-slate-400">
        变更 Embedding 模型或 Key/Base URL 后，请重建知识库索引，否则检索可能失效。重建期间短暂不可用。
      </p>
    </NCard>
  </div>
</template>

<style scoped>
.ai-settings-form :deep(.n-form-item) {
  margin-bottom: 18px;
}

.ai-settings-form :deep(.n-form-item:last-child) {
  margin-bottom: 0;
}
</style>
