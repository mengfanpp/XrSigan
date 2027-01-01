<script setup lang="ts">
import { h, onMounted, onUnmounted, reactive, ref } from 'vue'
import {
  NButton,
  NCard,
  NDataTable,
  NForm,
  NFormItem,
  NIcon,
  NInput,
  NModal,
  NSelect,
  NSpace,
  NTag,
  NUpload,
  useDialog,
  useMessage,
  type DataTableColumns,
  type UploadFileInfo,
} from 'naive-ui'
import {
  CloudUploadOutline,
  CopyOutline,
  OpenOutline,
  RefreshOutline,
  SearchOutline,
  TrashOutline,
} from '@vicons/ionicons5'
import {
  deleteUpload,
  fetchUploadBlob,
  fetchUploadMeta,
  fetchUploads,
  uploadFile,
  type AdminStoredFile,
  type UploadMeta,
} from '@/api/uploads'
import { tableActionIcon } from '@/utils/tableActionIcon'
import { useAppStore } from '@/stores/app'

const message = useMessage()
const dialog = useDialog()
const app = useAppStore()
const loading = ref(false)
const uploading = ref(false)
const showUpload = ref(false)
const rows = ref<AdminStoredFile[]>([])
const total = ref(0)
const meta = ref<UploadMeta | null>(null)
const uploadBizModule = ref('general')
const pendingFile = ref<File | null>(null)
const previewUrls = ref<Record<string, string>>({})

const query = reactive({
  page: 1,
  size: 10,
  keyword: '',
  category: null as string | null,
  storageType: null as string | null,
  bizModule: '',
})

function formatDateTime(value?: string) {
  if (!value) return '—'
  return value.replace('T', ' ').slice(0, 19)
}

function storageLabel(type?: string) {
  if (type === 'aliyun') return '阿里云'
  if (type === 'local') return '本地'
  return type || '—'
}

async function loadMeta() {
  meta.value = await fetchUploadMeta()
}

async function load() {
  loading.value = true
  try {
    const page = await fetchUploads({
      page: query.page - 1,
      size: query.size,
      keyword: query.keyword || undefined,
      category: query.category || undefined,
      storageType: query.storageType || undefined,
      bizModule: query.bizModule || undefined,
    })
    rows.value = page.content || []
    total.value = page.totalElements || 0
    await refreshPreviews(rows.value)
  } catch (e) {
    message.error(e instanceof Error ? e.message : '加载失败')
  } finally {
    loading.value = false
  }
}

function onSearch() {
  query.page = 1
  void load()
}

function onReset() {
  query.keyword = ''
  query.category = null
  query.storageType = null
  query.bizModule = ''
  query.page = 1
  void load()
}

function openUploadModal() {
  uploadBizModule.value = 'general'
  pendingFile.value = null
  showUpload.value = true
}

function onFileChange(options: { fileList: UploadFileInfo[] }) {
  const raw = options.fileList[0]?.file
  pendingFile.value = raw instanceof File ? raw : null
}

async function submitUpload() {
  if (!pendingFile.value) {
    message.warning('请选择文件')
    return
  }
  const max = meta.value?.maxUploadSize
  if (max && pendingFile.value.size > max) {
    message.warning(`文件超过大小限制（${meta.value?.maxUploadSizeLabel || ''}）`)
    return
  }
  uploading.value = true
  try {
    await uploadFile(pendingFile.value, uploadBizModule.value.trim() || 'general')
    message.success('上传成功')
    showUpload.value = false
    await load()
  } catch (e) {
    message.error(e instanceof Error ? e.message : '上传失败')
  } finally {
    uploading.value = false
  }
}

function revokePreviews() {
  Object.values(previewUrls.value).forEach((url) => URL.revokeObjectURL(url))
  previewUrls.value = {}
}

async function refreshPreviews(files: AdminStoredFile[]) {
  revokePreviews()
  const next: Record<string, string> = {}
  await Promise.all(
    files
      .filter((row) => row.previewableImage && row.publicUrl)
      .map(async (row) => {
        try {
          const blob = await fetchUploadBlob(row.publicUrl)
          next[row.id] = URL.createObjectURL(blob)
        } catch {
          /* 预览失败时留空 */
        }
      }),
  )
  previewUrls.value = next
}

async function openFile(row: AdminStoredFile) {
  try {
    const blob = await fetchUploadBlob(row.publicUrl)
    const url = URL.createObjectURL(blob)
    window.open(url, '_blank', 'noopener,noreferrer')
    window.setTimeout(() => URL.revokeObjectURL(url), 60_000)
  } catch (e) {
    message.error(e instanceof Error ? e.message : '打开失败')
  }
}

async function copyUrl(url: string) {
  try {
    await navigator.clipboard.writeText(url)
    message.success('链接已复制')
  } catch {
    message.error('复制失败')
  }
}

function confirmDelete(row: AdminStoredFile) {
  dialog.warning({
    title: '删除文件',
    content: `确定删除「${row.originalName}」吗？将同时删除物理文件。`,
    positiveText: '删除',
    negativeText: '取消',
    onPositiveClick: async () => {
      try {
        await deleteUpload(row.id, true)
        message.success('已删除')
        await load()
      } catch (e) {
        message.error(e instanceof Error ? e.message : '删除失败')
      }
    },
  })
}

const columns: DataTableColumns<AdminStoredFile> = [
  {
    title: '预览',
    key: 'preview',
    width: 72,
    render: (row) => {
      if (row.previewableImage && previewUrls.value[row.id]) {
        return h('img', {
          src: previewUrls.value[row.id],
          alt: row.originalName,
          class: 'h-10 w-10 rounded border border-slate-200 object-contain bg-slate-50',
        })
      }
      const label = row.previewablePdf ? 'PDF' : row.previewableVideo ? '视频' : '文件'
      return h(
        'div',
        {
          class:
            'flex h-10 w-10 items-center justify-center rounded border border-slate-200 bg-slate-50 text-[10px] text-slate-500',
        },
        label,
      )
    },
  },
  {
    title: '文件名',
    key: 'originalName',
    ellipsis: { tooltip: true },
  },
  {
    title: '类型',
    key: 'categoryLabel',
    width: 80,
    render: (row) =>
      h(NTag, { size: 'small', bordered: false }, { default: () => row.categoryLabel || row.category || '—' }),
  },
  {
    title: '存储',
    key: 'storageType',
    width: 80,
    render: (row) => storageLabel(row.storageType),
  },
  {
    title: '业务模块',
    key: 'bizModule',
    width: 100,
    render: (row) => row.bizModule || '—',
  },
  {
    title: '大小',
    key: 'formattedFileSize',
    width: 90,
    render: (row) => row.formattedFileSize || '—',
  },
  {
    title: '上传者',
    key: 'uploadedBy',
    width: 100,
    render: (row) => row.uploadedBy || '—',
  },
  {
    title: '上传时间',
    key: 'createdAt',
    width: 170,
    render: (row) => formatDateTime(row.createdAt),
  },
  {
    title: '操作',
    key: 'actions',
    width: 130,
    render: (row) =>
      h(NSpace, { size: 2 }, {
        default: () => [
          tableActionIcon({
            title: '复制链接',
            icon: CopyOutline,
            onClick: () => void copyUrl(row.publicUrl),
          }),
          tableActionIcon({
            title: '打开',
            icon: OpenOutline,
            onClick: () => void openFile(row),
          }),
          ...(app.canPerm('uploads', 'delete')
            ? [tableActionIcon({
                title: '删除',
                icon: TrashOutline,
                type: 'error',
                onClick: () => confirmDelete(row),
              })]
            : []),
        ],
      }),
  },
]

onMounted(async () => {
  try {
    await loadMeta()
  } catch {
    /* ignore */
  }
  await load()
})

onUnmounted(() => {
  revokePreviews()
})
</script>

<template>
  <div class="mx-auto w-full max-w-6xl space-y-5">
    <div class="flex flex-wrap items-end justify-between gap-3 rounded-xl bg-white p-5 ring-1 ring-slate-200/80">
      <div class="flex min-w-0 flex-1 flex-wrap items-end gap-3">
        <div class="min-w-44 flex-1">
          <div class="mb-1 text-xs text-slate-500">文件名</div>
          <NInput
            v-model:value="query.keyword"
            clearable
            placeholder="原始文件名"
            @keyup.enter="onSearch"
          />
        </div>
        <div class="w-36">
          <div class="mb-1 text-xs text-slate-500">类型</div>
          <NSelect
            v-model:value="query.category"
            clearable
            placeholder="全部"
            :options="(meta?.categories || []).map((c) => ({ label: c.label, value: c.value }))"
          />
        </div>
        <div class="w-36">
          <div class="mb-1 text-xs text-slate-500">存储</div>
          <NSelect
            v-model:value="query.storageType"
            clearable
            placeholder="全部"
            :options="(meta?.storageTypes || []).map((c) => ({ label: c.label, value: c.value }))"
          />
        </div>
        <div class="w-36">
          <div class="mb-1 text-xs text-slate-500">业务模块</div>
          <NInput v-model:value="query.bizModule" clearable placeholder="general" @keyup.enter="onSearch" />
        </div>
      </div>
      <NSpace>
        <NButton type="primary" @click="onSearch">
          <template #icon><NIcon><SearchOutline /></NIcon></template>
          搜索
        </NButton>
        <NButton @click="onReset">
          <template #icon><NIcon><RefreshOutline /></NIcon></template>
          重置
        </NButton>
        <NButton v-if="app.canPerm('uploads', 'create')" type="primary" secondary @click="openUploadModal">
          <template #icon><NIcon><CloudUploadOutline /></NIcon></template>
          上传
        </NButton>
      </NSpace>
    </div>
    <p v-if="meta" class="text-xs text-slate-400">
      单文件上限 {{ meta.maxUploadSizeLabel }} · 默认存储 {{ meta.defaultStorage }}
    </p>

    <NCard size="small">
      <NDataTable
        remote
        :loading="loading"
        :columns="columns"
        :data="rows"
        :bordered="false"
        size="small"
        :pagination="{
          page: query.page,
          pageSize: query.size,
          itemCount: total,
          showSizePicker: true,
          pageSizes: [10, 20, 50],
          prefix: ({ itemCount }) => `共 ${itemCount} 条`,
          onUpdatePage: (p: number) => {
            query.page = p
            load()
          },
          onUpdatePageSize: (s: number) => {
            query.size = s
            query.page = 1
            load()
          },
        }"
      />
    </NCard>

    <NModal
      v-model:show="showUpload"
      preset="card"
      title="上传文件"
      style="width: 480px"
      :mask-closable="false"
    >
      <NForm label-placement="top">
        <NFormItem label="业务模块">
          <NInput v-model:value="uploadBizModule" placeholder="general" />
        </NFormItem>
        <NFormItem :label="`选择文件${meta ? `（最大 ${meta.maxUploadSizeLabel}）` : ''}`">
          <NUpload
            :max="1"
            :default-upload="false"
            accept="*/*"
            @change="onFileChange"
          >
            <NButton>选择文件</NButton>
          </NUpload>
        </NFormItem>
      </NForm>
      <template #footer>
        <div class="flex justify-end gap-2">
          <NButton @click="showUpload = false">取消</NButton>
          <NButton type="primary" :loading="uploading" @click="submitUpload">上传</NButton>
        </div>
      </template>
    </NModal>
  </div>
</template>
