<script setup lang="ts">
import { computed, h, onMounted, reactive, ref, watch } from 'vue'
import {
  NButton,
  NCard,
  NDataTable,
  NDynamicTags,
  NForm,
  NFormItem,
  NIcon,
  NInput,
  NModal,
  NSelect,
  NSpace,
  NTabPane,
  NTabs,
  NTag,
  NUpload,
  useDialog,
  useMessage,
  type DataTableColumns,
  type UploadFileInfo,
} from 'naive-ui'
import { AddOutline, RefreshOutline, SearchOutline, TrashOutline } from '@vicons/ionicons5'
import {
  createAiKnowledgeLibrary,
  deleteAiKnowledgeFile,
  deleteAiKnowledgeLibrary,
  fetchAiKnowledgeDirs,
  fetchAiKnowledgeFiles,
  fetchAiKnowledgeLibraries,
  fetchAiKnowledgeStatus,
  ingestAiKnowledgeFromUrl,
  reindexAiKnowledge,
  saveAiKnowledgeDirs,
  uploadAiKnowledgeFile,
  type AiKnowledgeDirsForm,
  type AiKnowledgeFileItem,
  type AiKnowledgeLibrary,
  type AiKnowledgeStatus,
} from '@/api/ai'

const ACCEPT =
  '.md,.txt,.pdf,.doc,.docx,.xls,.xlsx,text/plain,text/markdown,application/pdf,application/msword,application/vnd.openxmlformats-officedocument.wordprocessingml.document,application/vnd.ms-excel,application/vnd.openxmlformats-officedocument.spreadsheetml.sheet'

const message = useMessage()
const dialog = useDialog()

const loading = ref(false)
const filesLoading = ref(false)
const urlsLoading = ref(false)
const savingDirs = ref(false)
const reindexing = ref(false)
const uploading = ref(false)
const ingestingUrl = ref(false)
const ingestUrl = ref('')
const creatingLib = ref(false)
const showCreateLib = ref(false)
const activeTab = ref('dirs')

const status = ref<AiKnowledgeStatus | null>(null)
const libraries = ref<AiKnowledgeLibrary[]>([])
const selectedLibraryId = ref<string | null>(null)
const dirsForm = ref<AiKnowledgeDirsForm>({ dirs: [] })
const draftDirs = ref<string[]>([])
const files = ref<AiKnowledgeFileItem[]>([])
const filesTotal = ref(0)
const urls = ref<AiKnowledgeFileItem[]>([])
const urlsTotal = ref(0)
const uploadTags = ref<string[]>([])
const urlTags = ref<string[]>([])

const newLib = reactive({
  code: '',
  name: '',
  description: '',
})

const fileQuery = reactive({
  page: 1,
  size: 10,
  keyword: '',
})

const urlQuery = reactive({
  page: 1,
  size: 10,
  keyword: '',
})

const libraryOptions = computed(() =>
  libraries.value.map((lib) => ({
    label: lib.defaultLibrary ? `${lib.name}（默认）` : lib.name,
    value: lib.id,
  })),
)

const selectedLibrary = computed(
  () => libraries.value.find((l) => l.id === selectedLibraryId.value) || null,
)

const statusText = computed(() => {
  const s = status.value
  if (!s) return '加载中…'
  if (s.indexing || reindexing.value) {
    const done = s.indexingChunkDone ?? 0
    const total = s.indexingChunkTotal ?? 0
    const progress = total > 0 ? ` ${done}/${total} 块` : ''
    return s.indexingLibraryId ? `正在重建当前库${progress}…` : `正在重建${progress}…`
  }
  if (s.lastError) return `上次错误：${s.lastError}`
  if (s.lastIndexedAt) {
    return `上次索引 ${s.lastDocumentCount ?? 0} 篇 / ${s.lastChunkCount ?? 0} 块`
  }
  return s.storeFileExists ? '已有向量文件' : '尚未建立索引'
})

function formatSize(bytes?: number) {
  if (bytes == null) return '—'
  if (bytes < 1024) return `${bytes} B`
  if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)} KB`
  return `${(bytes / 1024 / 1024).toFixed(1)} MB`
}

function formatDateTime(value?: string) {
  if (!value) return '—'
  return value.replace('T', ' ').slice(0, 19)
}

function renderTags(row: AiKnowledgeFileItem) {
  return row.tags?.length
    ? h(
        NSpace,
        { size: 4 },
        {
          default: () =>
            row.tags!.map((t) => h(NTag, { size: 'small', bordered: false }, { default: () => t })),
        },
      )
    : '—'
}

function renderDelete(row: AiKnowledgeFileItem) {
  return h(
    NButton,
    {
      quaternary: true,
      type: 'error',
      size: 'small',
      onClick: () => onDelete(row),
    },
    { icon: () => h(NIcon, null, { default: () => h(TrashOutline) }), default: () => '' },
  )
}

const fileColumns = computed<DataTableColumns<AiKnowledgeFileItem>>(() => [
  { title: '文件名', key: 'originalName', ellipsis: { tooltip: true } },
  { title: '类型', key: 'fileExt', width: 72, render: (row) => row.fileExt || '—' },
  { title: '标签', key: 'tags', width: 160, render: renderTags },
  { title: '大小', key: 'sizeBytes', width: 100, render: (row) => formatSize(row.sizeBytes) },
  { title: '上传人', key: 'uploadedBy', width: 100, render: (row) => row.uploadedBy || '—' },
  { title: '上传时间', key: 'createdAt', width: 170, render: (row) => formatDateTime(row.createdAt) },
  { title: '操作', key: 'actions', width: 72, render: renderDelete },
])

const urlColumns = computed<DataTableColumns<AiKnowledgeFileItem>>(() => [
  { title: '标题', key: 'originalName', ellipsis: { tooltip: true }, width: 180 },
  {
    title: 'URL',
    key: 'sourceUrl',
    ellipsis: { tooltip: true },
    render: (row) => row.sourceUrl || '—',
  },
  { title: '标签', key: 'tags', width: 120, render: renderTags },
  { title: '大小', key: 'sizeBytes', width: 90, render: (row) => formatSize(row.sizeBytes) },
  { title: '操作人', key: 'uploadedBy', width: 90, render: (row) => row.uploadedBy || '—' },
  { title: '抓取时间', key: 'createdAt', width: 170, render: (row) => formatDateTime(row.createdAt) },
  { title: '操作', key: 'actions', width: 72, render: renderDelete },
])

async function loadLibraries(preferId?: string | null) {
  libraries.value = await fetchAiKnowledgeLibraries()
  if (!libraries.value.length) {
    selectedLibraryId.value = null
    return
  }
  const prefer = preferId || selectedLibraryId.value
  if (prefer && libraries.value.some((l) => l.id === prefer)) {
    selectedLibraryId.value = prefer
  } else {
    const def = libraries.value.find((l) => l.defaultLibrary) || libraries.value[0]
    selectedLibraryId.value = def.id
  }
}

async function loadShell() {
  loading.value = true
  try {
    const st = await fetchAiKnowledgeStatus()
    status.value = st
    await loadLibraries()
    if (selectedLibraryId.value) {
      await loadDirs()
    }
  } catch (e) {
    message.error(e instanceof Error ? e.message : '加载失败')
  } finally {
    loading.value = false
  }
}

async function loadDirs() {
  if (!selectedLibraryId.value) return
  const dirs = await fetchAiKnowledgeDirs(selectedLibraryId.value)
  dirsForm.value = dirs
  draftDirs.value = [...(dirs.dirs || [])]
}

async function loadUploads() {
  if (!selectedLibraryId.value) return
  filesLoading.value = true
  try {
    const page = await fetchAiKnowledgeFiles({
      page: fileQuery.page - 1,
      size: fileQuery.size,
      keyword: fileQuery.keyword || undefined,
      libraryId: selectedLibraryId.value,
      origin: 'upload',
    })
    files.value = page.content || []
    filesTotal.value = page.totalElements || 0
  } catch (e) {
    message.error(e instanceof Error ? e.message : '加载上传列表失败')
  } finally {
    filesLoading.value = false
  }
}

async function loadUrls() {
  if (!selectedLibraryId.value) return
  urlsLoading.value = true
  try {
    const page = await fetchAiKnowledgeFiles({
      page: urlQuery.page - 1,
      size: urlQuery.size,
      keyword: urlQuery.keyword || undefined,
      libraryId: selectedLibraryId.value,
      origin: 'url',
    })
    urls.value = page.content || []
    urlsTotal.value = page.totalElements || 0
  } catch (e) {
    message.error(e instanceof Error ? e.message : '加载网页列表失败')
  } finally {
    urlsLoading.value = false
  }
}

async function refreshStatus() {
  try {
    status.value = await fetchAiKnowledgeStatus()
  } catch {
    // ignore
  }
}

async function onSaveDirs() {
  if (!selectedLibraryId.value) return
  savingDirs.value = true
  try {
    const saved = await saveAiKnowledgeDirs(draftDirs.value, selectedLibraryId.value)
    dirsForm.value = saved
    draftDirs.value = [...(saved.dirs || [])]
    message.success('目录已保存')
    await handleReindexOutcome(saved, '目录已变更')
    await refreshStatus()
    await loadLibraries(selectedLibraryId.value)
  } catch (e) {
    message.error(e instanceof Error ? e.message : '保存失败')
  } finally {
    savingDirs.value = false
  }
}

function promptReindex(reason: string, libraryId?: string | null) {
  const scope = libraryId ? '当前知识库' : '全部知识库'
  dialog.warning({
    title: '需重建知识库索引',
    content: `${reason}。将重建${scope}；重建期间检索会短暂不可用，是否现在重建？`,
    positiveText: libraryId ? '重建当前库' : '立即重建',
    negativeText: '稍后',
    onPositiveClick: () => onReindex(libraryId),
  })
}

async function handleReindexOutcome(
  result: { needsReindex?: boolean; reindexStarted?: boolean; reindexLibraryId?: string },
  reason: string,
) {
  if (result.reindexStarted) {
    message.info('已在后台重建当前知识库索引…')
    void watchBackgroundReindex()
    return
  }
  if (result.needsReindex) {
    promptReindex(reason, result.reindexLibraryId || selectedLibraryId.value)
  }
}

async function watchBackgroundReindex() {
  reindexing.value = true
  try {
    for (let i = 0; i < 300; i++) {
      await new Promise((r) => setTimeout(r, 2000))
      await refreshStatus()
      if (!status.value?.indexing) {
        if (status.value?.lastError) {
          message.error(`后台重建失败：${status.value.lastError}`)
        } else {
          message.success(
            status.value?.lastDocumentCount
              ? `后台重建完成：${status.value.lastDocumentCount} 篇 → ${status.value.lastChunkCount} 块`
              : '后台重建完成',
          )
          await loadShell()
          if (activeTab.value === 'files') await loadUploads()
          if (activeTab.value === 'urls') await loadUrls()
        }
        return
      }
    }
    message.warning('后台重建仍在进行，可稍后刷新状态')
  } finally {
    reindexing.value = false
  }
}

async function onReindex(libraryId?: string | null) {
  if (reindexing.value) return
  reindexing.value = true
  const poll = window.setInterval(() => {
    void refreshStatus()
  }, 1500)
  try {
    const result = await reindexAiKnowledge(libraryId)
    const scope = result.scope === 'library' ? '当前库' : '全部'
    message.success(
      result.documentCount === 0
        ? `未找到可索引文档（${scope}）`
        : `已重建${scope}：${result.documentCount} 篇 → ${result.chunkCount} 块`,
    )
    await loadShell()
    if (activeTab.value === 'files') await loadUploads()
    if (activeTab.value === 'urls') await loadUrls()
  } catch (e) {
    message.error(e instanceof Error ? e.message : '重建失败')
    await refreshStatus()
  } finally {
    window.clearInterval(poll)
    reindexing.value = false
  }
}

function openCreateLibrary() {
  newLib.code = ''
  newLib.name = ''
  newLib.description = ''
  showCreateLib.value = true
}

async function onCreateLibrary() {
  if (!newLib.code.trim() || !newLib.name.trim()) {
    message.warning('请填写编码与名称')
    return
  }
  creatingLib.value = true
  try {
    const created = await createAiKnowledgeLibrary({
      code: newLib.code.trim(),
      name: newLib.name.trim(),
      description: newLib.description.trim() || undefined,
    })
    message.success('已创建知识库')
    showCreateLib.value = false
    await loadLibraries(created.id)
    await loadDirs()
    files.value = []
    filesTotal.value = 0
    urls.value = []
    urlsTotal.value = 0
    activeTab.value = 'dirs'
  } catch (e) {
    message.error(e instanceof Error ? e.message : '创建失败')
  } finally {
    creatingLib.value = false
  }
}

function onDeleteLibrary() {
  const lib = selectedLibrary.value
  if (!lib || lib.defaultLibrary) {
    message.warning('不能删除默认知识库')
    return
  }
  dialog.warning({
    title: '删除知识库',
    content: `确定删除「${lib.name}」？需先清空目录、上传文件与网页记录。`,
    positiveText: '删除',
    negativeText: '取消',
    onPositiveClick: async () => {
      try {
        await deleteAiKnowledgeLibrary(lib.id)
        message.success('已删除')
        await loadShell()
      } catch (e) {
        message.error(e instanceof Error ? e.message : '删除失败')
      }
    },
  })
}

async function onUploadChange({ file }: { file: UploadFileInfo }) {
  if (file.status !== 'pending' || !file.file) return
  if (uploading.value || reindexing.value || !selectedLibraryId.value) return
  const raw = file.file
  const ext = raw.name.includes('.') ? raw.name.split('.').pop()!.toLowerCase() : ''
  const allowed = ['md', 'txt', 'pdf', 'doc', 'docx', 'xls', 'xlsx']
  if (!allowed.includes(ext)) {
    message.warning('支持 md / txt / pdf / doc / docx / xls / xlsx')
    return
  }
  uploading.value = true
  try {
    const saved = await uploadAiKnowledgeFile(raw, {
      libraryId: selectedLibraryId.value,
      tags: uploadTags.value,
    })
    message.success('已上传')
    fileQuery.page = 1
    await loadUploads()
    await loadLibraries(selectedLibraryId.value)
    await handleReindexOutcome(saved, '已上传新文档')
    await refreshStatus()
  } catch (e) {
    message.error(e instanceof Error ? e.message : '上传失败')
  } finally {
    uploading.value = false
  }
}

async function onIngestUrl() {
  const url = ingestUrl.value.trim()
  if (!url) {
    message.warning('请填写网页 URL')
    return
  }
  if (ingestingUrl.value || reindexing.value || !selectedLibraryId.value) return
  ingestingUrl.value = true
  try {
    const saved = await ingestAiKnowledgeFromUrl({
      url,
      libraryId: selectedLibraryId.value,
      tags: urlTags.value.length ? urlTags.value.join(',') : undefined,
    })
    message.success(
      saved.spaFallback
        ? '已入库（SPA 页面，已用标题/摘要；完整正文请上传文档）'
        : '已抓取入库',
    )
    ingestUrl.value = ''
    urlQuery.page = 1
    await loadUrls()
    await loadLibraries(selectedLibraryId.value)
    await handleReindexOutcome(saved, '已抓取网页入库')
    await refreshStatus()
  } catch (e) {
    message.error(e instanceof Error ? e.message : '抓取失败')
  } finally {
    ingestingUrl.value = false
  }
}

function onDelete(item: AiKnowledgeFileItem) {
  const isUrl = !!item.sourceUrl
  dialog.warning({
    title: isUrl ? '删除网页记录' : '删除上传文件',
    content: isUrl
      ? `确定删除「${item.originalName}」及其抓取内容？删除后需重建索引才会从向量库移除。`
      : `确定删除「${item.originalName}」？删除后需重建索引才会从向量库移除。`,
    positiveText: '删除',
    negativeText: '取消',
    onPositiveClick: async () => {
      try {
        const deleted = await deleteAiKnowledgeFile(item.id)
        message.success('已删除')
        if (isUrl) {
          if (urls.value.length <= 1 && urlQuery.page > 1) urlQuery.page -= 1
          await loadUrls()
        } else {
          if (files.value.length <= 1 && fileQuery.page > 1) fileQuery.page -= 1
          await loadUploads()
        }
        await loadLibraries(selectedLibraryId.value)
        await handleReindexOutcome(deleted, isUrl ? '已删除网页记录' : '已删除文档')
        await refreshStatus()
      } catch (e) {
        message.error(e instanceof Error ? e.message : '删除失败')
      }
    },
  })
}

watch(selectedLibraryId, async (id, prev) => {
  if (!id || id === prev) return
  try {
    await loadDirs()
    files.value = []
    filesTotal.value = 0
    urls.value = []
    urlsTotal.value = 0
    fileQuery.page = 1
    urlQuery.page = 1
    if (activeTab.value === 'files') await loadUploads()
    if (activeTab.value === 'urls') await loadUrls()
  } catch (e) {
    message.error(e instanceof Error ? e.message : '切换知识库失败')
  }
})

watch(activeTab, (tab) => {
  if (tab === 'files' && selectedLibraryId.value) void loadUploads()
  if (tab === 'urls' && selectedLibraryId.value) void loadUrls()
})

onMounted(async () => {
  await loadShell()
  if ((selectedLibrary.value?.uploadCount ?? 0) > 0) {
    activeTab.value = 'files'
    await loadUploads()
  } else if ((selectedLibrary.value?.urlCount ?? 0) > 0) {
    activeTab.value = 'urls'
    await loadUrls()
  }
})
</script>

<template>
  <div class="mx-auto w-full max-w-5xl space-y-4" :class="{ 'opacity-60': loading }">
    <div class="flex flex-wrap items-start justify-between gap-3">
      <div>
        <p class="text-sm text-slate-500">
          先选知识库，再管理目录、上传文件或抓取网页。小库变更可自动后台重建；也可手动重建当前库或全部。
        </p>
        <div class="mt-2 flex flex-wrap items-center gap-2 text-sm">
          <NTag size="small" :bordered="false" type="info">{{ statusText }}</NTag>
          <NTag size="small" :bordered="false">库 {{ status?.libraryCount ?? libraries.length }}</NTag>
          <NTag size="small" :bordered="false">上传 {{ status?.uploadedFileCount ?? 0 }}</NTag>
          <NTag v-if="status?.autoReindexMode" size="small" :bordered="false">
            自动重建 {{ status.autoReindexMode }}
          </NTag>
        </div>
      </div>
      <NSpace>
        <NButton
          :loading="reindexing"
          :disabled="uploading || savingDirs || ingestingUrl || !selectedLibraryId"
          @click="onReindex(selectedLibraryId)"
        >
          <template #icon><NIcon><RefreshOutline /></NIcon></template>
          重建当前库
        </NButton>
        <NButton
          type="primary"
          :loading="reindexing"
          :disabled="uploading || savingDirs || ingestingUrl"
          @click="onReindex(null)"
        >
          <template #icon><NIcon><RefreshOutline /></NIcon></template>
          重建全部
        </NButton>
      </NSpace>
    </div>

    <NCard size="small" :bordered="false" class="ring-1 ring-slate-200/80">
      <div class="flex flex-wrap items-center gap-2">
        <span class="shrink-0 text-sm text-slate-500">当前知识库</span>
        <NSelect
          v-model:value="selectedLibraryId"
          :options="libraryOptions"
          :disabled="!libraryOptions.length"
          placeholder="选择知识库"
          class="min-w-[200px] max-w-sm flex-1"
        />
        <NButton type="primary" secondary @click="openCreateLibrary">
          <template #icon><NIcon><AddOutline /></NIcon></template>
          新建知识库
        </NButton>
        <NButton
          v-if="selectedLibrary && !selectedLibrary.defaultLibrary"
          quaternary
          type="error"
          @click="onDeleteLibrary"
        >
          删除
        </NButton>
      </div>
    </NCard>

    <NModal
      v-model:show="showCreateLib"
      preset="card"
      title="新建知识库"
      style="width: 440px"
      :mask-closable="!creatingLib"
      :closable="!creatingLib"
    >
      <p class="mb-3 text-xs text-slate-400">
        每个知识库是独立资料集合：目录、上传与网页抓取都归属该库。
      </p>
      <NForm label-placement="left" label-width="56">
        <NFormItem label="编码" required>
          <NInput v-model:value="newLib.code" placeholder="如 product（小写字母开头）" />
        </NFormItem>
        <NFormItem label="名称" required>
          <NInput v-model:value="newLib.name" placeholder="如 产品手册" />
        </NFormItem>
        <NFormItem label="说明">
          <NInput v-model:value="newLib.description" type="textarea" placeholder="可选" :rows="2" />
        </NFormItem>
      </NForm>
      <template #footer>
        <div class="flex justify-end gap-2">
          <NButton :disabled="creatingLib" @click="showCreateLib = false">取消</NButton>
          <NButton type="primary" :loading="creatingLib" @click="onCreateLibrary">创建</NButton>
        </div>
      </template>
    </NModal>

    <NCard size="small" :bordered="false" class="ring-1 ring-slate-200/80" content-style="padding-top: 4px">
      <NTabs v-model:value="activeTab" type="line" animated>
        <NTabPane name="dirs" tab="索引目录">
          <p class="mb-3 text-xs text-slate-400">
            目录归属「{{ selectedLibrary?.name || '当前库' }}」。相对路径相对应用工作目录（如 <code>docs</code>）。
          </p>
          <NDynamicTags v-model:value="draftDirs" />
          <div class="mt-4 flex justify-end">
            <NButton
              type="primary"
              :loading="savingDirs"
              :disabled="reindexing || !selectedLibraryId"
              @click="onSaveDirs"
            >
              保存目录
            </NButton>
          </div>
          <p class="mt-3 text-xs text-slate-400">
            另含只读打包知识（归入默认库）：{{ dirsForm.classpathPattern || 'classpath*:ai-knowledge/**/*.md' }}
          </p>
        </NTabPane>

        <NTabPane
          name="files"
          :tab="`上传文件${selectedLibrary?.uploadCount ? ` (${selectedLibrary.uploadCount})` : ''}`"
        >
          <p class="mb-3 text-xs text-slate-400">
            文件会上传到「{{ selectedLibrary?.name || '当前库' }}」。
            支持 md/txt/pdf/doc/docx/xls/xlsx，上限 10MB。
          </p>
          <div class="file-toolbar mb-4">
            <div class="file-toolbar-search">
              <NInput
                v-model:value="fileQuery.keyword"
                clearable
                placeholder="按文件名 / 上传人搜索"
                @keyup.enter="loadUploads"
              />
              <NButton @click="() => { fileQuery.page = 1; void loadUploads() }">
                <template #icon><NIcon><SearchOutline /></NIcon></template>
                搜索
              </NButton>
            </div>
            <NUpload
              class="file-toolbar-upload"
              :accept="ACCEPT"
              :default-upload="false"
              :show-file-list="false"
              :disabled="uploading || reindexing || !selectedLibraryId"
              @change="onUploadChange"
            >
              <NButton type="primary" :loading="uploading">选择文件上传</NButton>
            </NUpload>
          </div>
          <details class="mb-4 rounded-md border border-slate-100 bg-slate-50/80 px-3 py-2">
            <summary class="cursor-pointer select-none text-xs text-slate-500">
              可选：上传时打标签
            </summary>
            <div class="mt-2">
              <NDynamicTags v-model:value="uploadTags" />
            </div>
          </details>
          <NDataTable
            :columns="fileColumns"
            :data="files"
            :loading="filesLoading"
            :bordered="false"
            :pagination="{
              page: fileQuery.page,
              pageSize: fileQuery.size,
              itemCount: filesTotal,
              showSizePicker: true,
              pageSizes: [10, 20, 50],
              onUpdatePage: (p: number) => {
                fileQuery.page = p
                void loadUploads()
              },
              onUpdatePageSize: (s: number) => {
                fileQuery.size = s
                fileQuery.page = 1
                void loadUploads()
              },
            }"
          />
        </NTabPane>

        <NTabPane
          name="urls"
          :tab="`网页抓取${selectedLibrary?.urlCount ? ` (${selectedLibrary.urlCount})` : ''}`"
        >
          <p class="mb-3 text-xs text-slate-400">
            抓取公开 http(s) 页面正文并入库。前端 SPA（如仅有空的 #app）会回退为标题/摘要/结构化数据；完整内容请上传文档。
          </p>
          <div class="mb-4 flex flex-wrap items-center gap-2">
            <NInput
              v-model:value="ingestUrl"
              clearable
              placeholder="https://example.com/docs/page"
              class="min-w-[240px] flex-1"
              :disabled="ingestingUrl || reindexing || !selectedLibraryId"
              @keyup.enter="onIngestUrl"
            />
            <NButton
              type="primary"
              :loading="ingestingUrl"
              :disabled="reindexing || !selectedLibraryId"
              @click="onIngestUrl"
            >
              抓取入库
            </NButton>
          </div>
          <details class="mb-4 rounded-md border border-slate-100 bg-slate-50/80 px-3 py-2">
            <summary class="cursor-pointer select-none text-xs text-slate-500">
              可选：抓取时打标签
            </summary>
            <div class="mt-2">
              <NDynamicTags v-model:value="urlTags" />
            </div>
          </details>
          <div class="mb-3 flex flex-wrap items-center gap-2">
            <NInput
              v-model:value="urlQuery.keyword"
              clearable
              placeholder="按标题 / URL / 操作人搜索"
              class="w-64"
              @keyup.enter="() => { urlQuery.page = 1; void loadUrls() }"
            />
            <NButton @click="() => { urlQuery.page = 1; void loadUrls() }">
              <template #icon><NIcon><SearchOutline /></NIcon></template>
              搜索
            </NButton>
          </div>
          <NDataTable
            :columns="urlColumns"
            :data="urls"
            :loading="urlsLoading"
            :bordered="false"
            :pagination="{
              page: urlQuery.page,
              pageSize: urlQuery.size,
              itemCount: urlsTotal,
              showSizePicker: true,
              pageSizes: [10, 20, 50],
              onUpdatePage: (p: number) => {
                urlQuery.page = p
                void loadUrls()
              },
              onUpdatePageSize: (s: number) => {
                urlQuery.size = s
                urlQuery.page = 1
                void loadUrls()
              },
            }"
          />
        </NTabPane>
      </NTabs>
    </NCard>
  </div>
</template>

<style scoped>
.file-toolbar {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.file-toolbar-search {
  display: flex;
  flex: 1 1 auto;
  align-items: center;
  gap: 8px;
  min-width: 0;
  max-width: 420px;
}

.file-toolbar-search :deep(.n-input) {
  flex: 1 1 auto;
  min-width: 160px;
}

.file-toolbar-upload {
  flex: 0 0 auto;
  display: inline-block !important;
  width: auto !important;
}
</style>
