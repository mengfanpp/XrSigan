<script setup lang="ts">
import { h, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import {
  NButton,
  NCard,
  NDataTable,
  NIcon,
  NInput,
  NSpace,
  NTag,
  useDialog,
  useMessage,
  type DataTableColumns,
} from 'naive-ui'
import {
  AddOutline,
  CreateOutline,
  EyeOutline,
  PowerOutline,
  RefreshOutline,
  SearchOutline,
  TrashOutline,
} from '@vicons/ionicons5'
import {
  deleteProcess,
  fetchProcesses,
  toggleProcessStatus,
  type ApprovalProcess,
} from '@/api/processes'
import { tableActionIcon } from '@/utils/tableActionIcon'
import { useAppStore } from '@/stores/app'

const router = useRouter()
const app = useAppStore()
const message = useMessage()
const dialog = useDialog()
const loading = ref(false)
const rows = ref<ApprovalProcess[]>([])
const total = ref(0)
const query = reactive({
  page: 1,
  size: 10,
  keyword: '',
  processKey: '',
})

function formatDateTime(value?: string) {
  if (!value) return '—'
  return String(value).replace('T', ' ').slice(0, 16)
}

async function load() {
  loading.value = true
  try {
    const page = await fetchProcesses({
      page: query.page - 1,
      size: query.size,
      keyword: query.keyword || undefined,
      processKey: query.processKey || undefined,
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
  query.keyword = ''
  query.processKey = ''
  query.page = 1
  void load()
}

function confirmDelete(row: ApprovalProcess) {
  dialog.warning({
    title: '删除流程',
    content: `确定删除「${row.name}」吗？`,
    positiveText: '删除',
    negativeText: '取消',
    onPositiveClick: async () => {
      try {
        await deleteProcess(row.id)
        message.success('已删除')
        await load()
      } catch (e) {
        message.error(e instanceof Error ? e.message : '删除失败')
      }
    },
  })
}

async function onToggle(row: ApprovalProcess) {
  try {
    const res = await toggleProcessStatus(row.id)
    message.success(res.isActive ? '已启用' : '已停用')
    await load()
  } catch (e) {
    message.error(e instanceof Error ? e.message : '操作失败')
  }
}

const columns: DataTableColumns<ApprovalProcess> = [
  {
    title: '名称',
    key: 'name',
    ellipsis: { tooltip: true },
    render: (row) =>
      h('div', { class: 'min-w-0' }, [
        h('div', { class: 'truncate font-medium text-slate-800' }, row.name),
        h('div', { class: 'truncate text-xs text-slate-400' }, row.description || '—'),
      ]),
  },
  { title: '标识', key: 'processKey', width: 120, ellipsis: { tooltip: true } },
  { title: '节点数', key: 'nodeCount', width: 80, render: (row) => row.nodeCount ?? 0 },
  {
    title: '状态',
    key: 'isActive',
    width: 80,
    render: (row) =>
      h(
        NTag,
        { size: 'small', type: row.isActive ? 'success' : 'warning', bordered: false },
        { default: () => (row.isActive ? '启用' : '停用') },
      ),
  },
  {
    title: '创建/更新时间',
    key: 'createdAt',
    width: 168,
    render: (row) =>
      h('div', { class: 'leading-5 text-xs text-slate-600' }, [
        h('div', { class: 'whitespace-nowrap' }, formatDateTime(row.createdAt)),
        h('div', { class: 'whitespace-nowrap' }, formatDateTime(row.updatedAt)),
      ]),
  },
  {
    title: '操作',
    key: 'actions',
    width: 150,
    render: (row) =>
      h(NSpace, { size: 2 }, {
        default: () => [
          ...(app.canPerm('processes', 'read')
            ? [tableActionIcon({
                title: '查看',
                icon: EyeOutline,
                onClick: () => router.push({ name: 'processes-detail', params: { id: row.id } }),
              })]
            : []),
          ...(app.canPerm('processes', 'update')
            ? [tableActionIcon({
                title: '编辑',
                icon: CreateOutline,
                onClick: () => router.push({ name: 'processes-edit', params: { id: row.id } }),
              })]
            : []),
          ...(app.canPerm('processes', 'status')
            ? [tableActionIcon({
                title: row.isActive ? '停用' : '启用',
                icon: PowerOutline,
                onClick: () => void onToggle(row),
              })]
            : []),
          ...(app.canPerm('processes', 'delete')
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

onMounted(() => void load())
</script>

<template>
  <div class="mx-auto w-full max-w-6xl space-y-5">
    <div class="flex flex-wrap items-end justify-between gap-3 rounded-xl bg-white p-5 ring-1 ring-slate-200/80">
      <div class="flex min-w-0 flex-1 flex-wrap items-end gap-3">
        <div class="min-w-48 flex-1">
          <div class="mb-1 text-xs text-slate-500">关键词</div>
          <NInput
            v-model:value="query.keyword"
            clearable
            placeholder="名称 / 描述"
            @keyup.enter="onSearch"
          />
        </div>
        <div class="w-44">
          <div class="mb-1 text-xs text-slate-500">流程标识</div>
          <NInput v-model:value="query.processKey" clearable placeholder="如 order" />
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
        <NButton v-if="app.canPerm('processes', 'create')" type="primary" secondary @click="router.push({ name: 'processes-create' })">
          <template #icon><NIcon><AddOutline /></NIcon></template>
          新建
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
