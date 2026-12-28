<script setup lang="ts">
import { computed, nextTick, onMounted, reactive, ref } from 'vue'
import {
  NAvatar,
  NButton,
  NDynamicTags,
  NEmpty,
  NIcon,
  NInput,
  NScrollbar,
  NSelect,
  NSpin,
  NTag,
  useDialog,
  useMessage,
} from 'naive-ui'
import {
  AddOutline,
  ChatbubbleEllipsesOutline,
  PaperPlaneOutline,
  PersonOutline,
  RefreshOutline,
  SparklesOutline,
  TrashOutline,
} from '@vicons/ionicons5'
import {
  deleteAiConversation,
  fetchAiConversation,
  fetchAiConversations,
  fetchAiKnowledgeLibraries,
  fetchAiKnowledgeStatus,
  fetchAiSettings,
  reindexAiKnowledge,
  streamChatAi,
  AI_AGENT_PROFILE_OPTIONS,
  normalizeAiAgentProfile,
  type AiAgentProfile,
  type AiChatMessage,
  type AiChatSource,
  type AiConversationSummary,
  type AiToolEvent,
  type AiKnowledgeLibrary,
  type AiKnowledgeStatus,
} from '@/api/ai'
import { useAppStore } from '@/stores/app'

interface ChatMessage {
  role: 'user' | 'assistant'
  content: string
  streaming?: boolean
  sources?: AiChatSource[]
  tools?: AiToolEvent[]
}

const message = useMessage()
const dialog = useDialog()
const app = useAppStore()

const input = ref('')
const sending = ref(false)
const loading = ref(false)
const reindexing = ref(false)
const knowledge = ref<AiKnowledgeStatus | null>(null)
const libraries = ref<AiKnowledgeLibrary[]>([])
const ragLibraryId = ref<string>('')
const ragTags = ref<string[]>([])
const defaultAgentProfile = ref<AiAgentProfile>('assistant')
const agentProfile = ref<AiAgentProfile>('assistant')
const toolsEnabled = ref(true)
const messages = ref<ChatMessage[]>([])
const conversations = ref<AiConversationSummary[]>([])
const conversationId = ref<string | null>(null)
const listEl = ref<HTMLElement | null>(null)

const libraryOptions = computed(() => [
  { label: '全部知识库', value: '' },
  ...libraries.value.map((lib) => ({
    label: lib.defaultLibrary ? `${lib.name}（默认）` : lib.name,
    value: lib.id,
  })),
])

const knowledgeHint = computed(() => {
  const k = knowledge.value
  if (!k) return '按账号保存在服务端'
  if (k.indexing || reindexing.value) {
    const done = k.indexingChunkDone ?? 0
    const total = k.indexingChunkTotal ?? 0
    return total > 0 ? `正在重建知识库 ${done}/${total} 块…` : '正在重建知识库…'
  }
  if (k.lastChunkCount) return `知识库 ${k.lastDocumentCount ?? 0} 篇 / ${k.lastChunkCount} 块`
  if (k.storeFileExists) return '知识库已就绪'
  return '知识库未索引'
})

const activeTitle = computed(() => {
  if (!conversationId.value) return '新对话'
  return conversations.value.find((c) => c.id === conversationId.value)?.title || 'AI 助手'
})

const activeProfileLabel = computed(() =>
  agentProfile.value === 'ops-readonly' ? '运维只读 Agent' : '普通助手',
)

const profileHint = computed(() => {
  if (agentProfile.value === 'ops-readonly') {
    return toolsEnabled.value
      ? '可调用只读 Tool 查询实时数据'
      : 'Tool 已关闭，无法查询实时数据'
  }
  return '依据知识库文档回答，不查实时数据'
})

function applyToolEvent(messageItem: ChatMessage, event: AiToolEvent) {
  const tools = messageItem.tools ? [...messageItem.tools] : []
  const index = tools.findIndex((item) => item.id === event.id)
  if (index >= 0) {
    tools[index] = { ...tools[index], ...event }
  } else {
    tools.push(event)
  }
  messageItem.tools = tools
}

function toolStatusText(tool: AiToolEvent) {
  if (tool.status === 'start') return `正在${tool.label}`
  if (tool.status === 'error') return `${tool.label}失败`
  return `已完成：${tool.label}`
}

async function scrollToBottom() {
  await nextTick()
  const el = listEl.value
  if (el) el.scrollTop = el.scrollHeight
}

function formatTime(value?: string) {
  if (!value) return ''
  const d = new Date(value)
  if (Number.isNaN(d.getTime())) return ''
  const now = new Date()
  const sameDay =
    d.getFullYear() === now.getFullYear() &&
    d.getMonth() === now.getMonth() &&
    d.getDate() === now.getDate()
  const hm = `${String(d.getHours()).padStart(2, '0')}:${String(d.getMinutes()).padStart(2, '0')}`
  if (sameDay) return hm
  return `${d.getMonth() + 1}/${d.getDate()} ${hm}`
}

/** 轻量 Markdown：仅助手气泡使用，输出已转义 HTML */
function renderAssistantHtml(text: string): string {
  const escaped = text
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')

  const blocks = escaped.split(/\n{2,}/)
  const html = blocks
    .map((block) => {
      const lines = block.split('\n')
      const isList = lines.every((line) => /^[-*]\s+/.test(line.trim()) || line.trim() === '')
      if (isList && lines.some((line) => /^[-*]\s+/.test(line.trim()))) {
        const items = lines
          .filter((line) => /^[-*]\s+/.test(line.trim()))
          .map((line) => {
            const item = line.replace(/^[-*]\s+/, '')
            return `<li>${inlineMd(item)}</li>`
          })
          .join('')
        return `<ul>${items}</ul>`
      }
      return `<p>${lines.map((line) => inlineMd(line)).join('<br/>')}</p>`
    })
    .join('')

  return html || '<p></p>'
}

function inlineMd(text: string): string {
  return text
    .replace(/`([^`]+)`/g, '<code>$1</code>')
    .replace(/\*\*(.+?)\*\*/g, '<strong>$1</strong>')
}

async function refreshConversations() {
  conversations.value = await fetchAiConversations()
}

async function refreshKnowledgeStatus() {
  try {
    knowledge.value = await fetchAiKnowledgeStatus()
  } catch {
    knowledge.value = null
  }
}

async function refreshLibraries() {
  try {
    libraries.value = await fetchAiKnowledgeLibraries()
  } catch {
    libraries.value = []
  }
}

async function refreshAgentDefaults() {
  try {
    const settings = await fetchAiSettings()
    defaultAgentProfile.value = normalizeAiAgentProfile(settings.defaultAgentProfile)
    toolsEnabled.value = settings.toolsEnabled !== false
    if (!conversationId.value) {
      agentProfile.value = defaultAgentProfile.value
    }
  } catch {
    defaultAgentProfile.value = 'assistant'
    toolsEnabled.value = true
  }
}

function confirmReindex() {
  if (sending.value || reindexing.value) return
  const scopeLib = ragLibraryId.value
  dialog.warning({
    title: '重建知识库索引',
    content: scopeLib
      ? '将仅重建当前对话所选知识库并调用 Embedding API。确定继续？'
      : '将重建全部知识库并调用 Embedding API，可能需要几十秒到数分钟。确定继续？',
    positiveText: scopeLib ? '重建当前库' : '重建全部',
    negativeText: '取消',
    onPositiveClick: () => {
      void runReindex(scopeLib)
    },
  })
}

async function runReindex(libraryId?: string | null) {
  reindexing.value = true
  const poll = window.setInterval(() => {
    void refreshKnowledgeStatus()
  }, 1500)
  try {
    const result = await reindexAiKnowledge(libraryId)
    await refreshKnowledgeStatus()
    const scope = result.scope === 'library' ? '当前库' : '全部'
    if (!result.documentCount) {
      message.warning(`未找到可索引文档（${scope}）`)
    } else {
      message.success(`已重建${scope}：${result.documentCount} 篇 → ${result.chunkCount} 块`)
    }
  } catch (e) {
    message.error(e instanceof Error ? e.message : '重建失败')
    await refreshKnowledgeStatus()
  } finally {
    window.clearInterval(poll)
    reindexing.value = false
  }
}

async function openConversation(id: string) {
  if (sending.value || conversationId.value === id) return
  loading.value = true
  try {
    const detail = await fetchAiConversation(id)
    conversationId.value = detail.id
    agentProfile.value = normalizeAiAgentProfile(detail.agentProfile)
    messages.value = (detail.messages || []).map((m: AiChatMessage) => ({
      role: m.role,
      content: m.content,
      sources: m.sources,
      tools: m.tools,
    }))
    await scrollToBottom()
  } catch (e) {
    message.error(e instanceof Error ? e.message : '加载会话失败')
  } finally {
    loading.value = false
  }
}

function startNewChat() {
  if (sending.value) return
  conversationId.value = null
  messages.value = []
  agentProfile.value = defaultAgentProfile.value
}

async function removeConversation(id: string, ev?: Event) {
  ev?.stopPropagation()
  if (sending.value) return
  try {
    await deleteAiConversation(id)
    if (conversationId.value === id) {
      startNewChat()
    }
    await refreshConversations()
  } catch (e) {
    message.error(e instanceof Error ? e.message : '删除失败')
  }
}

async function send() {
  const text = input.value.trim()
  if (!text || sending.value) return
  if (!app.aiEnabled) {
    message.warning('AI 模块未启用（app.ai.enabled）')
    return
  }

  messages.value.push({ role: 'user', content: text })
  const assistant = reactive<ChatMessage>({ role: 'assistant', content: '', streaming: true })
  messages.value.push(assistant)
  input.value = ''
  sending.value = true
  await scrollToBottom()

  try {
    await streamChatAi(
      text,
      {
        onConversation: (id) => {
          conversationId.value = id
        },
        onSources: (sources) => {
          assistant.sources = sources
        },
        onTool: (event) => {
          applyToolEvent(assistant, event)
          void scrollToBottom()
        },
        onDelta: (chunk) => {
          assistant.content += chunk
          void scrollToBottom()
        },
        onError: (err) => {
          if (!assistant.content) {
            assistant.content = `调用失败：${err}`
          }
          message.error(err)
        },
      },
      conversationId.value,
      {
        libraryId: ragLibraryId.value || undefined,
        tags: ragTags.value,
        agentProfile: agentProfile.value,
      },
    )
    if (!assistant.content) {
      assistant.content = '（空回复）'
    }
    await refreshConversations()
  } catch (e) {
    const err = e instanceof Error ? e.message : '请检查后端 AI 配置与权限'
    message.error(err)
    assistant.content = assistant.content || `调用失败：${err}`
  } finally {
    assistant.streaming = false
    sending.value = false
    await scrollToBottom()
  }
}

function onKeydown(e: KeyboardEvent) {
  if (e.key === 'Enter' && !e.shiftKey) {
    e.preventDefault()
    void send()
  }
}

onMounted(async () => {
  if (!app.aiEnabled) return
  try {
    await Promise.all([
      refreshConversations(),
      refreshKnowledgeStatus(),
      refreshLibraries(),
      refreshAgentDefaults(),
    ])
    const latest = conversations.value[0]
    if (latest) {
      await openConversation(latest.id)
    }
  } catch (e) {
    message.error(e instanceof Error ? e.message : '加载历史失败')
  }
})
</script>

<template>
  <div class="ai-shell">
    <aside class="history-panel">
      <div class="history-head">
        <div class="history-brand">
          <span class="history-brand-icon">
            <NIcon :component="SparklesOutline" :size="18" />
          </span>
          <div>
            <div class="history-brand-title">对话记录</div>
            <div class="history-brand-sub">{{ knowledgeHint }}</div>
          </div>
        </div>
        <NButton
          type="primary"
          secondary
          block
          :disabled="sending || reindexing"
          class="new-chat-btn"
          @click="startNewChat"
        >
          <template #icon>
            <NIcon :component="AddOutline" />
          </template>
          新对话
        </NButton>
        <NButton
          quaternary
          block
          size="small"
          :loading="reindexing"
          :disabled="sending || !app.aiEnabled"
          @click="confirmReindex"
        >
          <template #icon>
            <NIcon :component="RefreshOutline" />
          </template>
          重建知识库索引
        </NButton>
      </div>

      <NScrollbar class="history-scroll">
        <div class="history-list">
          <NEmpty v-if="!conversations.length" description="还没有历史会话" size="small" />
          <div
            v-for="c in conversations"
            :key="c.id"
            class="history-item"
            :class="{ active: conversationId === c.id, disabled: sending }"
            @click="openConversation(c.id)"
          >
            <span class="history-dot" aria-hidden="true" />
            <div class="history-body">
              <div class="history-title">{{ c.title }}</div>
              <div class="history-time">
                {{ normalizeAiAgentProfile(c.agentProfile) === 'ops-readonly' ? '运维只读' : '普通助手' }}
                · {{ formatTime(c.updatedAt) }}
              </div>
            </div>
            <NButton
              quaternary
              circle
              size="tiny"
              class="history-delete"
              :disabled="sending"
              @click="removeConversation(c.id, $event)"
            >
              <template #icon>
                <NIcon :component="TrashOutline" />
              </template>
            </NButton>
          </div>
        </div>
      </NScrollbar>
    </aside>

    <section class="chat-panel">
      <header class="chat-header">
        <div class="chat-header-main">
          <NAvatar round :size="36" class="chat-header-avatar">
            <NIcon :component="SparklesOutline" />
          </NAvatar>
          <div class="min-w-0">
            <div class="chat-header-title">{{ activeTitle }}</div>
            <div class="chat-header-sub">{{ activeProfileLabel }} · {{ profileHint }}</div>
          </div>
        </div>
        <NTag v-if="app.aiEnabled" size="small" round type="success" :bordered="false">
          已启用
        </NTag>
        <NTag v-else size="small" round type="warning" :bordered="false">未启用</NTag>
      </header>

      <div ref="listEl" class="chat-body">
        <NSpin :show="loading" class="chat-spin">
          <div v-if="!messages.length && !loading" class="chat-empty">
            <div class="chat-empty-icon">
              <NIcon :component="ChatbubbleEllipsesOutline" :size="28" />
            </div>
            <h3>开始一段新对话</h3>
            <p>{{ profileHint }}。可以问产品功能、配置说明，或让助手帮你整理思路。</p>
            <div class="chat-suggestions">
              <button type="button" class="suggestion" @click="input = 'XrSigan 都有哪些功能？'">
                XrSigan 有哪些功能？
              </button>
              <button type="button" class="suggestion" @click="input = '如何启用工作流模块？'">
                如何启用工作流？
              </button>
              <button
                v-if="agentProfile === 'ops-readonly'"
                type="button"
                class="suggestion"
                @click="input = '现在系统有多少用户？知识库索引状态如何？'"
              >
                用户数和知识库状态？
              </button>
              <button
                v-if="agentProfile === 'ops-readonly'"
                type="button"
                class="suggestion"
                @click="input = '知识库现在要不要重建索引？请先查状态和配置再给建议。'"
              >
                知识库要不要重建？
              </button>
            </div>
          </div>

          <div v-else class="message-list">
            <article
              v-for="(m, i) in messages"
              :key="i"
              class="message-row"
              :class="m.role === 'user' ? 'message-row-user' : 'message-row-assistant'"
            >
              <NAvatar
                round
                :size="32"
                class="message-avatar"
                :class="m.role === 'user' ? 'message-avatar-user' : 'message-avatar-assistant'"
              >
                <NIcon :component="m.role === 'user' ? PersonOutline : SparklesOutline" />
              </NAvatar>

              <div class="message-bubble">
                <div class="message-label">{{ m.role === 'user' ? '我' : '助手' }}</div>
                <div v-if="m.role === 'assistant' && m.tools?.length" class="message-tools">
                  <div
                    v-for="tool in m.tools"
                    :key="tool.id"
                    class="message-tool"
                    :class="`message-tool-${tool.status}`"
                  >
                    <span class="message-tool-dot" aria-hidden="true" />
                    <span>{{ toolStatusText(tool) }}</span>
                    <span v-if="tool.arguments" class="message-tool-meta">{{ tool.arguments }}</span>
                    <span v-if="tool.status !== 'start' && tool.summary" class="message-tool-meta">
                      {{ tool.summary }}
                    </span>
                    <span v-if="tool.status === 'error' && tool.error" class="message-tool-meta">
                      {{ tool.error }}
                    </span>
                  </div>
                </div>
                <div
                  v-if="m.role === 'assistant' && m.streaming && !m.content && !m.tools?.length"
                  class="message-content message-thinking"
                >
                  正在思考…
                </div>
                <div
                  v-else-if="m.role === 'assistant' && !m.streaming && m.content"
                  class="message-content md"
                  v-html="renderAssistantHtml(m.content)"
                />
                <div v-else-if="m.content" class="message-content">{{ m.content }}</div>
                <span v-if="m.streaming" class="cursor" aria-hidden="true" />
                <div v-if="m.role === 'assistant' && m.sources?.length" class="message-sources">
                  <div class="message-sources-label">来源</div>
                  <ul class="message-sources-list">
                    <li v-for="(s, si) in m.sources" :key="`${s.title}-${si}`" :title="s.source || s.title">
                      {{ s.title }}
                    </li>
                  </ul>
                </div>
              </div>
            </article>
          </div>
        </NSpin>
      </div>

      <footer class="composer">
        <div class="composer-filters">
          <span class="composer-filter-label">Agent</span>
          <NSelect
            v-model:value="agentProfile"
            :options="AI_AGENT_PROFILE_OPTIONS"
            size="small"
            class="composer-profile"
            :disabled="sending || !app.aiEnabled"
          />
          <span class="composer-filter-label">检索范围</span>
          <NSelect
            v-model:value="ragLibraryId"
            :options="libraryOptions"
            clearable
            size="small"
            placeholder="全部知识库"
            class="composer-lib"
            :disabled="sending || !app.aiEnabled"
          />
          <details class="composer-tag-details">
            <summary>可选标签</summary>
            <NDynamicTags
              v-model:value="ragTags"
              size="small"
              :disabled="sending || !app.aiEnabled"
            />
          </details>
        </div>
        <div class="composer-box">
          <NInput
            v-model:value="input"
            type="textarea"
            :autosize="{ minRows: 1, maxRows: 6 }"
            placeholder="问点什么…"
            :disabled="sending || !app.aiEnabled"
            class="composer-input"
            @keydown="onKeydown"
          />
          <NButton
            type="primary"
            circle
            size="large"
            class="composer-send"
            :loading="sending"
            :disabled="!input.trim() || !app.aiEnabled"
            @click="send"
          >
            <template #icon>
              <NIcon :component="PaperPlaneOutline" />
            </template>
          </NButton>
        </div>
        <p class="composer-hint">优先选知识库限定范围；标签仅可选的库内细筛。回答来自远端大模型，重要操作请以系统数据为准。</p>
      </footer>
    </section>
  </div>
</template>

<style scoped>
.ai-shell {
  --ai-primary: #2563eb;
  --ai-primary-soft: #eff6ff;
  --ai-border: rgba(15, 23, 42, 0.08);
  --ai-shadow: 0 10px 30px rgba(15, 23, 42, 0.06);
  max-width: 1180px;
  margin: 0 auto;
  height: calc(100vh - 112px);
  min-height: 560px;
  display: grid;
  grid-template-columns: 280px minmax(0, 1fr);
  gap: 16px;
}

.history-panel,
.chat-panel {
  background: #fff;
  border: 1px solid var(--ai-border);
  border-radius: 16px;
  box-shadow: var(--ai-shadow);
  overflow: hidden;
  min-height: 0;
}

.history-panel {
  display: flex;
  flex-direction: column;
}

.history-head {
  padding: 18px 16px 12px;
  border-bottom: 1px solid var(--ai-border);
}

.history-brand {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 14px;
}

.history-brand-icon {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 36px;
  height: 36px;
  border-radius: 12px;
  background: linear-gradient(135deg, #dbeafe, #eff6ff);
  color: var(--ai-primary);
}

.history-brand-title {
  font-size: 14px;
  font-weight: 600;
  color: #0f172a;
}

.history-brand-sub {
  margin-top: 2px;
  font-size: 12px;
  color: #64748b;
}

.new-chat-btn {
  border-radius: 10px;
  margin-bottom: 8px;
}

.history-scroll {
  flex: 1;
  min-height: 0;
}

.history-list {
  padding: 10px;
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.history-item {
  position: relative;
  display: grid;
  grid-template-columns: auto 1fr auto;
  align-items: center;
  gap: 10px;
  padding: 10px 12px;
  border-radius: 12px;
  cursor: pointer;
  transition: background 0.15s ease, transform 0.15s ease;
}

.history-item:hover {
  background: #f8fafc;
}

.history-item.active {
  background: var(--ai-primary-soft);
}

.history-item.disabled {
  pointer-events: none;
  opacity: 0.65;
}

.history-dot {
  width: 8px;
  height: 8px;
  border-radius: 999px;
  background: #cbd5e1;
}

.history-item.active .history-dot {
  background: var(--ai-primary);
  box-shadow: 0 0 0 4px rgba(37, 99, 235, 0.15);
}

.history-title {
  font-size: 13px;
  line-height: 1.45;
  color: #0f172a;
  overflow: hidden;
  text-overflow: ellipsis;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
}

.history-time {
  margin-top: 4px;
  font-size: 11px;
  color: #94a3b8;
}

.history-delete {
  opacity: 0;
  transition: opacity 0.15s ease;
}

.history-item:hover .history-delete,
.history-item.active .history-delete {
  opacity: 1;
}

.chat-panel {
  display: flex;
  flex-direction: column;
  min-width: 0;
}

.chat-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 16px 20px;
  border-bottom: 1px solid var(--ai-border);
  background: linear-gradient(180deg, #ffffff 0%, #fbfdff 100%);
}

.chat-header-main {
  display: flex;
  align-items: center;
  gap: 12px;
  min-width: 0;
}

.chat-header-avatar {
  background: linear-gradient(135deg, #2563eb, #3b82f6);
  color: #fff;
}

.chat-header-title {
  font-size: 15px;
  font-weight: 600;
  color: #0f172a;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.chat-header-sub {
  margin-top: 2px;
  font-size: 12px;
  color: #94a3b8;
}

.chat-body {
  flex: 1;
  min-height: 0;
  overflow: auto;
  padding: 20px;
  background:
    radial-gradient(circle at top right, rgba(37, 99, 235, 0.05), transparent 38%),
    #f8fafc;
}

.chat-spin {
  min-height: 100%;
}

.chat-empty {
  min-height: 360px;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  text-align: center;
  padding: 24px;
}

.chat-empty-icon {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 64px;
  height: 64px;
  border-radius: 20px;
  background: #fff;
  color: var(--ai-primary);
  box-shadow: var(--ai-shadow);
  margin-bottom: 16px;
}

.chat-empty h3 {
  margin: 0;
  font-size: 18px;
  color: #0f172a;
}

.chat-empty p {
  margin: 8px 0 0;
  max-width: 420px;
  font-size: 14px;
  line-height: 1.6;
  color: #64748b;
}

.chat-suggestions {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  justify-content: center;
  margin-top: 20px;
}

.suggestion {
  border: 1px solid var(--ai-border);
  background: #fff;
  color: #334155;
  border-radius: 999px;
  padding: 8px 14px;
  font-size: 13px;
  cursor: pointer;
  transition: border-color 0.15s ease, box-shadow 0.15s ease, transform 0.15s ease;
}

.suggestion:hover {
  border-color: rgba(37, 99, 235, 0.35);
  box-shadow: 0 6px 18px rgba(37, 99, 235, 0.08);
  transform: translateY(-1px);
}

.message-list {
  display: flex;
  flex-direction: column;
  gap: 18px;
}

.message-row {
  display: flex;
  gap: 10px;
  align-items: flex-start;
  max-width: 860px;
}

.message-row-user {
  margin-left: auto;
  flex-direction: row-reverse;
}

.message-avatar {
  flex-shrink: 0;
}

.message-avatar-user {
  background: #e2e8f0;
  color: #475569;
}

.message-avatar-assistant {
  background: linear-gradient(135deg, #2563eb, #3b82f6);
  color: #fff;
}

.message-bubble {
  max-width: min(720px, 100%);
  padding: 12px 14px;
  border-radius: 16px;
  position: relative;
}

.message-row-user .message-bubble {
  background: linear-gradient(135deg, #2563eb, #3b82f6);
  color: #fff;
  border-bottom-right-radius: 6px;
}

.message-row-assistant .message-bubble {
  background: #fff;
  color: #0f172a;
  border: 1px solid var(--ai-border);
  border-bottom-left-radius: 6px;
  box-shadow: 0 4px 14px rgba(15, 23, 42, 0.04);
}

.message-label {
  font-size: 11px;
  letter-spacing: 0.02em;
  opacity: 0.65;
  margin-bottom: 6px;
}

.message-content {
  font-size: 14px;
  line-height: 1.65;
  white-space: pre-wrap;
  word-break: break-word;
}

.message-tools {
  display: flex;
  flex-direction: column;
  gap: 6px;
  margin-bottom: 8px;
}

.message-tool {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 6px;
  font-size: 12px;
  color: #475569;
}

.message-tool-dot {
  width: 7px;
  height: 7px;
  border-radius: 999px;
  background: #94a3b8;
}

.message-tool-start .message-tool-dot {
  background: #2563eb;
  box-shadow: 0 0 0 4px rgba(37, 99, 235, 0.12);
}

.message-tool-end .message-tool-dot {
  background: #16a34a;
}

.message-tool-error .message-tool-dot {
  background: #dc2626;
}

.message-tool-meta {
  color: #64748b;
}

.message-thinking {
  color: #64748b;
}

.message-sources {
  margin-top: 10px;
  padding-top: 8px;
  border-top: 1px dashed rgba(15, 23, 42, 0.1);
}

.message-sources-label {
  font-size: 11px;
  color: #64748b;
  margin-bottom: 4px;
}

.message-sources-list {
  margin: 0;
  padding-left: 1.1em;
  font-size: 12px;
  line-height: 1.5;
  color: #475569;
}

.message-sources-list li {
  margin: 2px 0;
  word-break: break-all;
}

.message-content.md :deep(p) {
  margin: 0 0 0.75em;
}

.message-content.md :deep(p:last-child) {
  margin-bottom: 0;
}

.message-content.md :deep(ul) {
  margin: 0.25em 0 0.75em;
  padding-left: 1.25em;
}

.message-content.md :deep(li) {
  margin: 0.35em 0;
}

.message-content.md :deep(code) {
  font-family: ui-monospace, SFMono-Regular, Menlo, Monaco, Consolas, monospace;
  font-size: 0.92em;
  padding: 0.12em 0.35em;
  border-radius: 6px;
  background: #f1f5f9;
}

.message-content.md :deep(strong) {
  font-weight: 600;
  color: inherit;
}

.composer {
  padding: 14px 18px 16px;
  border-top: 1px solid var(--ai-border);
  background: #fff;
}

.composer-filters {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
  margin-bottom: 10px;
}

.composer-filter-label {
  font-size: 12px;
  color: #64748b;
}

.composer-lib {
  width: 180px;
}

.composer-profile {
  width: 168px;
}

.composer-tag-details {
  font-size: 12px;
  color: #64748b;
}

.composer-tag-details summary {
  cursor: pointer;
  user-select: none;
}

.composer-tag-details[open] {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
}

.composer-box {
  display: grid;
  grid-template-columns: 1fr auto;
  gap: 10px;
  align-items: end;
  padding: 10px 10px 10px 14px;
  border: 1px solid var(--ai-border);
  border-radius: 18px;
  background: #f8fafc;
  transition: border-color 0.15s ease, box-shadow 0.15s ease;
}

.composer-box:focus-within {
  border-color: rgba(37, 99, 235, 0.35);
  box-shadow: 0 0 0 4px rgba(37, 99, 235, 0.08);
  background: #fff;
}

.composer-input :deep(.n-input__border),
.composer-input :deep(.n-input__state-border) {
  display: none;
}

.composer-input :deep(.n-input-wrapper) {
  padding: 0 !important;
  background: transparent !important;
}

.composer-input :deep(textarea) {
  padding: 4px 0 !important;
  background: transparent !important;
}

.composer-send {
  box-shadow: 0 8px 18px rgba(37, 99, 235, 0.25);
}

.composer-hint {
  margin: 8px 4px 0;
  font-size: 12px;
  color: #94a3b8;
}

.cursor {
  display: inline-block;
  width: 2px;
  height: 1em;
  margin-left: 2px;
  vertical-align: -0.15em;
  background: currentColor;
  animation: blink 1s steps(1) infinite;
}

@keyframes blink {
  50% {
    opacity: 0;
  }
}

@media (max-width: 960px) {
  .ai-shell {
    grid-template-columns: 1fr;
    height: auto;
    min-height: calc(100vh - 112px);
  }

  .history-panel {
    max-height: 220px;
  }

  .message-row {
    max-width: 100%;
  }
}
</style>
