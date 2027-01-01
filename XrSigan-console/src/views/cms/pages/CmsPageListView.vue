<script setup lang="ts">
import { h, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import {
  NButton,
  NCard,
  NDataTable,
  NIcon,
  NInput,
  NSelect,
  NSpace,
  NTag,
  useDialog,
  useMessage,
  type DataTableColumns,
} from 'naive-ui'
import {
  AddOutline,
  CreateOutline,
  PowerOutline,
  RefreshOutline,
  SearchOutline,
  TrashOutline,
} from '@vicons/ionicons5'
import {
  deleteCmsPage,
  disableCmsPage,
  enableCmsPage,
  fetchCmsPages,
  type CmsPage,
} from '@/api/cmsPages'
import { tableActionIcon } from '@/utils/tableActionIcon'
import { useAppStore } from '@/stores/app'

const router = useRouter()
const app = useAppStore()
const message = useMessage()
const dialog = useDialog()
const loading = ref(false)
const rows = ref<CmsPage[]>([])
const total = ref(0)
const query = reactive({
  page: 1,
  size: 10,
  keyword: '',
  status: null as number | null,
  pageType: null as string | null,
})

function formatDateTime(value?: string) {
  if (!value) return '—'
  const d = new Date(value)
  if (Number.isNaN(d.getTime())) return value
  return d.toLocaleString('zh-CN', { hour12: false })
}

async function load() {
  loading.value = true
  try {
    const page = await fetchCmsPages({
      page: query.page - 1,
      size: query.size,
      keyword: query.keyword || undefined,
      status: query.status ?? undefined,
      pageType: query.pageType || undefined,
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
  query.status = null
  query.pageType = null
  query.page = 1
  void load()
}

function confirmDelete(row: CmsPage) {
  if (row.pageType === 'system') {
    message.warning('系统页面不可删除')
    return
  }
  dialog.warning({
    title: '删除页面',
    content: `确定删除「${row.title}」吗？`,
    positiveText: '删除',
    negativeText: '取消',
    onPositiveClick: async () => {
      try {
        await deleteCmsPage(row.id)
        message.success('已删除')
        await load()
      } catch (e) {
        message.error(e instanceof Error ? e.message : '删除失败')
      }
    },
  })
}

async function toggleStatus(row: CmsPage) {
  try {
    if (row.status === 0) {
      await disableCmsPage(row.id)
      message.success('已禁用')
    } else {
      await enableCmsPage(row.id)
      message.success('已启用')
    }
    await load()
  } catch (e) {
    message.error(e instanceof Error ? e.message : '操作失败')
  }
}

const columns: DataTableColumns<CmsPage> = [
  {
    title: '标题',
    key: 'title',
    ellipsis: { tooltip: true },
    render: (row) =>
      h('div', { class: 'min-w-0' }, [
        h('div', { class: 'truncate font-medium text-slate-800' }, row.title),
        h('div', { class: 'truncate text-xs text-slate-400' }, `/${row.slug}`),
      ]),
  },
  {
    title: '类型',
    key: 'pageType',
    width: 90,
    render: (row) =>
      h(
        NTag,
        {
          size: 'small',
          type: row.pageType === 'system' ? 'info' : 'default',
          bordered: false,
        },
        { default: () => (row.pageType === 'system' ? '系统' : '自定义') },
      ),
  },
  { title: '排序', key: 'sortOrder', width: 70, render: (row) => row.sortOrder ?? 0 },
  {
    title: '状态',
    key: 'status',
    width: 80,
    render: (row) =>
      h(
        NTag,
        { size: 'small', type: row.status === 0 ? 'success' : 'warning', bordered: false },
        { default: () => (row.status === 0 ? '启用' : '禁用') },
      ),
  },
  {
    title: '更新时间',
    key: 'updatedAt',
    width: 170,
    render: (row) => formatDateTime(row.updatedAt),
  },
  {
    title: '操作',
    key: 'actions',
    width: 130,
    render: (row) =>
      h(NSpace, { size: 2 }, {
        default: () => {
          const actions = []
          if (app.canPerm('cms-pages', 'update')) {
            actions.push(
              tableActionIcon({
                title: '编辑',
                icon: CreateOutline,
                onClick: () => router.push({ name: 'cms-pages-edit', params: { id: row.id } }),
              }),
              tableActionIcon({
                title: row.status === 0 ? '禁用' : '启用',
                icon: PowerOutline,
                onClick: () => void toggleStatus(row),
              }),
            )
          }
          if (row.pageType !== 'system' && app.canPerm('cms-pages', 'delete')) {
            actions.push(
              tableActionIcon({
                title: '删除',
                icon: TrashOutline,
                type: 'error',
                onClick: () => confirmDelete(row),
              }),
            )
          }
          return actions
        },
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
            placeholder="标题 / slug"
            @keyup.enter="onSearch"
          />
        </div>
        <div class="w-36">
          <div class="mb-1 text-xs text-slate-500">类型</div>
          <NSelect
            v-model:value="query.pageType"
            clearable
            placeholder="全部"
            :options="[
              { label: '系统', value: 'system' },
              { label: '自定义', value: 'custom' },
            ]"
          />
        </div>
        <div class="w-36">
          <div class="mb-1 text-xs text-slate-500">状态</div>
          <NSelect
            v-model:value="query.status"
            clearable
            placeholder="全部"
            :options="[
              { label: '启用', value: 0 },
              { label: '禁用', value: -10 },
            ]"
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
        <NButton v-if="app.canPerm('cms-pages', 'create')" type="primary" secondary @click="router.push({ name: 'cms-pages-create' })">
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
