<script setup lang="ts">
import { h, onMounted, reactive, ref } from 'vue'
import {
  NButton,
  NCard,
  NDataTable,
  NDatePicker,
  NIcon,
  NInput,
  NSelect,
  NSpace,
  NTag,
  useMessage,
  type DataTableColumns,
} from 'naive-ui'
import { DownloadOutline, RefreshOutline, SearchOutline } from '@vicons/ionicons5'
import {
  downloadExportFile,
  fetchExportStatus,
  fetchOperationLogMeta,
  fetchOperationLogs,
  startOperationLogExport,
  type AdminOperationLog,
} from '@/api/operationLogs'
import { useAppStore } from '@/stores/app'

const message = useMessage()
const app = useAppStore()
const loading = ref(false)
const exporting = ref(false)
const rows = ref<AdminOperationLog[]>([])
const total = ref(0)
const resourceTypeOptions = ref<{ label: string; value: string }[]>([])
const query = reactive({
  page: 1,
  size: 10,
  resourceType: null as string | null,
  operatorKeyword: '',
  dateRange: null as [number, number] | null,
})

function formatDateTime(value?: string) {
  if (!value) return '—'
  return value.replace('T', ' ').slice(0, 19)
}

function toDateParam(ms: number) {
  const d = new Date(ms)
  const y = d.getFullYear()
  const m = String(d.getMonth() + 1).padStart(2, '0')
  const day = String(d.getDate()).padStart(2, '0')
  return `${y}-${m}-${day}`
}

function filterParams() {
  return {
    resourceType: query.resourceType || undefined,
    operatorKeyword: query.operatorKeyword || undefined,
    startDate: query.dateRange ? toDateParam(query.dateRange[0]) : undefined,
    endDate: query.dateRange ? toDateParam(query.dateRange[1]) : undefined,
  }
}

async function loadMeta() {
  const meta = await fetchOperationLogMeta()
  resourceTypeOptions.value = Object.entries(meta.resourceTypes || {}).map(([value, label]) => ({
    value,
    label,
  }))
}

async function load() {
  loading.value = true
  try {
    const page = await fetchOperationLogs({
      page: query.page - 1,
      size: query.size,
      ...filterParams(),
    })
    rows.value = page.content || []
    total.value = page.totalElements || 0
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
  query.resourceType = null
  query.operatorKeyword = ''
  query.dateRange = null
  query.page = 1
  void load()
}

async function onExport() {
  exporting.value = true
  try {
    const started = await startOperationLogExport(filterParams())
    const taskId = started.taskId
    message.info('导出任务已创建，正在处理…')
    for (let i = 0; i < 60; i++) {
      await new Promise((r) => setTimeout(r, 1000))
      const status = await fetchExportStatus(taskId)
      if (status.status === 'COMPLETED') {
        await downloadExportFile(taskId, status.fileName || 'operation-logs.xlsx')
        message.success('导出完成')
        return
      }
      if (status.status === 'FAILED') {
        throw new Error(status.errorMessage || '导出失败')
      }
    }
    throw new Error('导出超时，请稍后重试')
  } catch (e) {
    message.error(e instanceof Error ? e.message : '导出失败')
  } finally {
    exporting.value = false
  }
}

function operationType(op?: string): 'default' | 'success' | 'warning' | 'error' | 'info' {
  if (!op) return 'default'
  if (op.includes('创建') || op.includes('新增')) return 'success'
  if (op.includes('删除')) return 'error'
  if (op.includes('更新') || op.includes('修改')) return 'warning'
  if (op.includes('审批')) return 'info'
  return 'default'
}

const columns: DataTableColumns<AdminOperationLog> = [
  {
    title: '操作时间',
    key: 'createdAt',
    width: 170,
    render: (row) => formatDateTime(row.createdAt),
  },
  { title: '操作人', key: 'operatorName', width: 120, render: (row) => row.operatorName || '—' },
  {
    title: '操作',
    key: 'operation',
    width: 100,
    render: (row) =>
      h(NTag, { size: 'small', type: operationType(row.operation), bordered: false }, {
        default: () => row.operation || '—',
      }),
  },
  {
    title: '资源类型',
    key: 'resourceTypeLabel',
    width: 120,
    render: (row) => row.resourceTypeLabel || row.resourceType || '—',
  },
  {
    title: '资源 ID',
    key: 'resourceId',
    ellipsis: { tooltip: true },
    render: (row) => row.resourceId || '—',
  },
  { title: 'IP', key: 'ipAddress', width: 130, render: (row) => row.ipAddress || '—' },
]

onMounted(async () => {
  try {
    await loadMeta()
  } catch {
    /* ignore */
  }
  await load()
})
</script>

<template>
  <div class="mx-auto w-full max-w-6xl space-y-5">
    <div class="flex flex-wrap items-end justify-between gap-3 rounded-xl bg-white p-5 ring-1 ring-slate-200/80">
      <div class="flex min-w-0 flex-1 flex-wrap items-end gap-3">
        <div class="min-w-40 flex-1">
          <div class="mb-1 text-xs text-slate-500">操作人</div>
          <NInput
            v-model:value="query.operatorKeyword"
            clearable
            placeholder="用户名 / 姓名"
            @keyup.enter="onSearch"
          />
        </div>
        <div class="w-48">
          <div class="mb-1 text-xs text-slate-500">资源类型</div>
          <NSelect
            v-model:value="query.resourceType"
            clearable
            filterable
            placeholder="全部"
            :options="resourceTypeOptions"
          />
        </div>
        <div class="w-72">
          <div class="mb-1 text-xs text-slate-500">时间范围</div>
          <NDatePicker
            v-model:value="query.dateRange"
            type="daterange"
            clearable
            class="w-full"
          />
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
        <NButton v-if="app.canPerm('operation-logs', 'list')" type="primary" secondary :loading="exporting" @click="onExport">
          <template #icon><NIcon><DownloadOutline /></NIcon></template>
          导出
        </NButton>
      </NSpace>
    </div>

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
  </div>
</template>
