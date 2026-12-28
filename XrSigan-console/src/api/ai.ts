import type { PageResult } from '@/types/admin'
import { requestData } from '@/utils/request'
import { getAccessToken } from '@/utils/token'

const baseURL = (import.meta.env.VITE_API_BASE_URL as string | undefined)?.replace(/\/$/, '') || ''

export interface AiChatSource {
  title: string
  source?: string
  libraryId?: string
  fileExt?: string
}

export interface AiChatResult {
  reply: string
  conversationId?: string
  agentProfile?: AiAgentProfile | string
  sources?: AiChatSource[]
}

export type AiAgentProfile = 'assistant' | 'ops-readonly'

export const AI_AGENT_PROFILE_OPTIONS: { label: string; value: AiAgentProfile }[] = [
  { label: '普通助手', value: 'assistant' },
  { label: '运维只读 Agent', value: 'ops-readonly' },
]

export function normalizeAiAgentProfile(value?: string | null): AiAgentProfile {
  return value === 'ops-readonly' || value === 'ops' ? 'ops-readonly' : 'assistant'
}

export interface AiConversationSummary {
  id: string
  title: string
  updatedAt?: string
  agentProfile?: AiAgentProfile | string
}

export interface AiChatMessage {
  id?: string
  role: 'user' | 'assistant'
  content: string
  createdAt?: string
  sources?: AiChatSource[]
  tools?: AiToolEvent[]
}

export type AiToolEventStatus = 'start' | 'end' | 'error'

export interface AiToolEvent {
  id: string
  name: string
  label: string
  status: AiToolEventStatus
  arguments?: string
  summary?: string
  error?: string
}

export interface AiConversationDetail extends AiConversationSummary {
  messages: AiChatMessage[]
}

export interface AiChatStreamHandlers {
  onDelta: (chunk: string) => void
  onConversation?: (conversationId: string) => void
  onSources?: (sources: AiChatSource[]) => void
  onTool?: (event: AiToolEvent) => void
  onDone?: () => void
  onError?: (message: string) => void
}

export function fetchAiConversations() {
  return requestData<AiConversationSummary[]>({
    url: '/api/v1/admin/ai/conversations',
    method: 'GET',
  })
}

export function fetchAiConversation(id: string) {
  return requestData<AiConversationDetail>({
    url: `/api/v1/admin/ai/conversations/${id}`,
    method: 'GET',
  })
}

export function deleteAiConversation(id: string) {
  return requestData<void>({
    url: `/api/v1/admin/ai/conversations/${id}`,
    method: 'DELETE',
  })
}

export interface AiKnowledgeStatus {
  indexing: boolean
  indexingLibraryId?: string | null
  storeFileExists: boolean
  storePath?: string
  lastIndexedAt?: string | null
  lastDocumentCount?: number
  lastChunkCount?: number
  lastError?: string | null
  extraDirs?: string[]
  uploadDir?: string
  uploadedFileCount?: number
  libraryCount?: number
  autoReindexMode?: 'async' | 'prompt' | 'off' | string
  indexingChunkDone?: number
  indexingChunkTotal?: number
}

export interface AiReindexResult {
  documentCount: number
  chunkCount: number
  storePath?: string
  skippedReuse?: boolean
  libraryId?: string | null
  scope?: 'library' | 'all' | string
}

export interface AiKnowledgeLibrary {
  id: string
  code: string
  name: string
  description?: string
  dirs?: string[]
  fileCount?: number
  uploadCount?: number
  urlCount?: number
  createdAt?: string
  defaultLibrary?: boolean
}

export interface AiKnowledgeDirsForm {
  dirs: string[]
  libraryId?: string
  libraryCode?: string
  source?: string
  classpathPattern?: string
  uploadDir?: string
  allowedExtensions?: string[]
  needsReindex?: boolean
  reindexStarted?: boolean
  reindexLibraryId?: string
  autoReindexMode?: string
}

export interface AiKnowledgeFileItem {
  id: string
  libraryId?: string
  originalName: string
  storedName?: string
  fileExt?: string
  contentType?: string
  sizeBytes?: number
  uploadedBy?: string
  tags?: string[]
  sourceUrl?: string
  origin?: 'upload' | 'url' | string
  createdAt?: string
  needsReindex?: boolean
  reindexStarted?: boolean
  reindexLibraryId?: string
  autoReindexMode?: string
  spaFallback?: boolean
}

export function fetchAiKnowledgeStatus() {
  return requestData<AiKnowledgeStatus>({
    url: '/api/v1/admin/ai/knowledge/status',
    method: 'GET',
  })
}

/** 重建可能较久：调 Embedding API，单独加长超时。libraryId 空=全量。 */
export function reindexAiKnowledge(libraryId?: string | null) {
  return requestData<AiReindexResult>({
    url: '/api/v1/admin/ai/knowledge/reindex',
    method: 'POST',
    params: libraryId ? { libraryId } : undefined,
    timeout: 600_000,
  })
}

export function fetchAiKnowledgeLibraries() {
  return requestData<AiKnowledgeLibrary[]>({
    url: '/api/v1/admin/ai/knowledge/libraries',
    method: 'GET',
  })
}

export function createAiKnowledgeLibrary(data: { code: string; name: string; description?: string }) {
  return requestData<AiKnowledgeLibrary>({
    url: '/api/v1/admin/ai/knowledge/libraries',
    method: 'POST',
    data,
  })
}

export function updateAiKnowledgeLibrary(
  id: string,
  data: { name: string; description?: string },
) {
  return requestData<AiKnowledgeLibrary>({
    url: `/api/v1/admin/ai/knowledge/libraries/${id}`,
    method: 'PUT',
    data,
  })
}

export function deleteAiKnowledgeLibrary(id: string) {
  return requestData<void>({
    url: `/api/v1/admin/ai/knowledge/libraries/${id}`,
    method: 'DELETE',
  })
}

export function fetchAiKnowledgeDirs(libraryId?: string) {
  const url = libraryId
    ? `/api/v1/admin/ai/knowledge/libraries/${libraryId}/dirs`
    : '/api/v1/admin/ai/knowledge/dirs'
  return requestData<AiKnowledgeDirsForm>({
    url,
    method: 'GET',
  })
}

export function saveAiKnowledgeDirs(dirs: string[], libraryId?: string) {
  const url = libraryId
    ? `/api/v1/admin/ai/knowledge/libraries/${libraryId}/dirs`
    : '/api/v1/admin/ai/knowledge/dirs'
  return requestData<AiKnowledgeDirsForm>({
    url,
    method: 'PUT',
    data: { dirs },
  })
}

export function fetchAiKnowledgeFiles(params?: {
  page?: number
  size?: number
  keyword?: string
  libraryId?: string
  tag?: string
  origin?: 'all' | 'upload' | 'url'
}) {
  return requestData<PageResult<AiKnowledgeFileItem>>({
    url: '/api/v1/admin/ai/knowledge/files',
    method: 'GET',
    params: {
      page: params?.page ?? 0,
      size: params?.size ?? 10,
      keyword: params?.keyword || undefined,
      libraryId: params?.libraryId || undefined,
      tag: params?.tag || undefined,
      origin: params?.origin || undefined,
    },
  })
}

export function uploadAiKnowledgeFile(
  file: File,
  options?: { libraryId?: string; tags?: string[] },
) {
  const form = new FormData()
  form.append('file', file)
  if (options?.libraryId) {
    form.append('libraryId', options.libraryId)
  }
  if (options?.tags?.length) {
    form.append('tags', options.tags.join(','))
  }
  return requestData<AiKnowledgeFileItem>({
    url: '/api/v1/admin/ai/knowledge/files',
    method: 'POST',
    data: form,
    headers: { 'Content-Type': undefined as unknown as string },
    timeout: 120_000,
  })
}

export function ingestAiKnowledgeFromUrl(data: {
  url: string
  libraryId?: string
  tags?: string
}) {
  return requestData<AiKnowledgeFileItem & { needsReindex?: boolean; sourceUrl?: string }>({
    url: '/api/v1/admin/ai/knowledge/files/from-url',
    method: 'POST',
    data: {
      url: data.url,
      libraryId: data.libraryId || undefined,
      tags: data.tags || undefined,
    },
    timeout: 60_000,
  })
}

export function deleteAiKnowledgeFile(id: string) {
  return requestData<{ needsReindex?: boolean; reindexStarted?: boolean; reindexLibraryId?: string }>({
    url: `/api/v1/admin/ai/knowledge/files/${id}`,
    method: 'DELETE',
  })
}

export interface AiSettingsForm {
  baseUrl: string
  apiKey?: string
  apiKeyMasked?: string
  apiKeyConfigured?: boolean
  chatModel: string
  embeddingModel: string
  /** 部分本地模型（gemma3）不支持 Tool，需关闭 */
  toolsEnabled?: boolean
  /** 新对话默认：assistant | ops-readonly */
  defaultAgentProfile?: AiAgentProfile | string
  source?: 'yaml' | 'database' | string
  needsReindex?: boolean
}

export interface AiSettingsTestResult {
  ok: boolean
  chatModel?: string
  embeddingModel?: string
  embeddingDimensions?: number
  chatPreview?: string
}

export function fetchAiSettings() {
  return requestData<AiSettingsForm>({
    url: '/api/v1/admin/ai/settings',
    method: 'GET',
  })
}

export function saveAiSettings(data: AiSettingsForm) {
  return requestData<AiSettingsForm>({
    url: '/api/v1/admin/ai/settings',
    method: 'PUT',
    data,
  })
}

export function testAiSettings(data: Partial<AiSettingsForm>) {
  return requestData<AiSettingsTestResult>({
    url: '/api/v1/admin/ai/settings/test',
    method: 'POST',
    data,
    timeout: 60_000,
  })
}

export interface AiChatFilter {
  libraryId?: string | null
  tags?: string[]
  agentProfile?: AiAgentProfile | string | null
}

/**
 * SSE 流式对话。不用 axios：需要边收边渲染，且 EventSource 不支持 POST + body。
 */
export async function streamChatAi(
  message: string,
  handlers: AiChatStreamHandlers,
  conversationId?: string | null,
  filter?: AiChatFilter,
): Promise<void> {
  const token = getAccessToken()
  const response = await fetch(`${baseURL}/api/v1/admin/ai/chat/stream`, {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      Accept: 'text/event-stream',
      ...(token ? { Authorization: `Bearer ${token}` } : {}),
    },
    body: JSON.stringify({
      message,
      ...(conversationId ? { conversationId } : {}),
      ...(filter?.libraryId ? { libraryId: filter.libraryId } : {}),
      ...(filter?.tags?.length ? { tags: filter.tags } : {}),
      ...(filter?.agentProfile ? { agentProfile: filter.agentProfile } : {}),
    }),
  })

  if (!response.ok) {
    let detail = `请求失败（${response.status}）`
    try {
      const body = await response.json()
      if (body?.message) detail = body.message
    } catch {
      // ignore non-json error body
    }
    throw new Error(detail)
  }
  if (!response.body) {
    throw new Error('浏览器未提供可读流')
  }

  const reader = response.body.getReader()
  const decoder = new TextDecoder()
  let buffer = ''
  let eventName = 'message'
  let dataLines: string[] = []

  const flushEvent = () => {
    if (!dataLines.length) {
      eventName = 'message'
      return
    }
    const data = dataLines.join('\n')
    dataLines = []
    const name = eventName
    eventName = 'message'
    if (name === 'delta' && data) {
      handlers.onDelta(data)
    } else if (name === 'sources' && data) {
      try {
        const parsed = JSON.parse(data) as AiChatSource[]
        if (Array.isArray(parsed) && parsed.length) {
          handlers.onSources?.(parsed)
        }
      } catch {
        // ignore malformed sources payload
      }
    } else if (name === 'tool' && data) {
      try {
        const parsed = JSON.parse(data) as AiToolEvent
        if (parsed?.name && parsed?.status) {
          handlers.onTool?.(parsed)
        }
      } catch {
        // ignore malformed tool payload
      }
    } else if (name === 'error') {
      handlers.onError?.(data || '模型调用失败')
    } else if (name === 'start' || name === 'done') {
      if (data) handlers.onConversation?.(data)
      if (name === 'done') handlers.onDone?.()
    }
  }

  while (true) {
    const { value, done } = await reader.read()
    buffer += decoder.decode(value || new Uint8Array(), { stream: !done })
    const lines = buffer.split(/\r?\n/)
    buffer = done ? '' : (lines.pop() ?? '')

    for (const line of lines) {
      if (line === '') {
        flushEvent()
        continue
      }
      if (line.startsWith(':')) continue
      if (line.startsWith('event:')) {
        eventName = line.slice(6).trim()
        continue
      }
      if (line.startsWith('data:')) {
        dataLines.push(line.slice(5).replace(/^ /, ''))
      }
    }
    if (done) {
      flushEvent()
      break
    }
  }
}
