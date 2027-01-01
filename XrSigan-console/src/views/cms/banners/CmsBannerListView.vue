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
  deleteCmsBanner,
  disableCmsBanner,
  enableCmsBanner,
  fetchCmsBannerMeta,
  fetchCmsBanners,
  type CmsBanner,
  type CmsBannerMeta,
} from '@/api/cmsBanners'
import { tableActionIcon } from '@/utils/tableActionIcon'
import { useAppStore } from '@/stores/app'

const router = useRouter()
const app = useAppStore()
const message = useMessage()
const dialog = useDialog()
const loading = ref(false)
const rows = ref<CmsBanner[]>([])
const total = ref(0)
const meta = ref<CmsBannerMeta | null>(null)
const query = reactive({
  page: 1,
  size: 10,
  keyword: '',
  status: null as number | null,
  position: null as string | null,
})

async function loadMeta() {
  meta.value = await fetchCmsBannerMeta()
}

async function load() {
  loading.value = true
  try {
    const page = await fetchCmsBanners({
      page: query.page - 1,
      size: query.size,
      keyword: query.keyword || undefined,
      status: query.status ?? undefined,
      position: query.position || undefined,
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
  query.position = null
  query.page = 1
  void load()
}

function confirmDelete(row: CmsBanner) {
  dialog.warning({
    title: '删除 Banner',
    content: `确定删除「${row.title || row.id}」吗？`,
    positiveText: '删除',
    negativeText: '取消',
    onPositiveClick: async () => {
      try {
        await deleteCmsBanner(row.id)
        message.success('已删除')
        await load()
      } catch (e) {
        message.error(e instanceof Error ? e.message : '删除失败')
      }
    },
  })
}

async function toggleStatus(row: CmsBanner) {
  try {
    if (row.status === 0) {
      await disableCmsBanner(row.id)
      message.success('已禁用')
    } else {
      await enableCmsBanner(row.id)
      message.success('已启用')
    }
    await load()
  } catch (e) {
    message.error(e instanceof Error ? e.message : '操作失败')
  }
}

const columns: DataTableColumns<CmsBanner> = [
  {
    title: '预览',
    key: 'imageUrl',
    width: 96,
    render: (row) =>
      h('img', {
        src: row.imageUrl,
        class: 'h-12 w-20 rounded border border-slate-200 object-cover bg-slate-50',
      }),
  },
  { title: '标题', key: 'title', render: (row) => row.title || '—' },
  {
    title: '位置',
    key: 'position',
    width: 90,
    render: (row) =>
      meta.value?.positions.find((p) => p.value === row.position)?.label || row.position,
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
    title: '操作',
    key: 'actions',
    width: 130,
    render: (row) =>
      h(NSpace, { size: 2 }, {
        default: () => [
          ...(app.canPerm('cms-banners', 'update')
            ? [tableActionIcon({
                title: '编辑',
                icon: CreateOutline,
                onClick: () => router.push({ name: 'cms-banners-edit', params: { id: row.id } }),
              })]
            : []),
          ...(app.canPerm('cms-banners', 'update')
            ? [tableActionIcon({
                title: row.status === 0 ? '禁用' : '启用',
                icon: PowerOutline,
                onClick: () => void toggleStatus(row),
              })]
            : []),
          ...(app.canPerm('cms-banners', 'delete')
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
</script>

<template>
  <div class="mx-auto w-full max-w-6xl space-y-5">
    <div class="flex flex-wrap items-end justify-between gap-3 rounded-xl bg-white p-5 ring-1 ring-slate-200/80">
      <div class="flex min-w-0 flex-1 flex-wrap items-end gap-3">
        <div class="min-w-40 flex-1">
          <div class="mb-1 text-xs text-slate-500">关键词</div>
          <NInput v-model:value="query.keyword" clearable placeholder="标题" @keyup.enter="onSearch" />
        </div>
        <div class="w-36">
          <div class="mb-1 text-xs text-slate-500">位置</div>
          <NSelect
            v-model:value="query.position"
            clearable
            placeholder="全部"
            :options="(meta?.positions || []).map((p) => ({ label: p.label, value: p.value }))"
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
        <NButton v-if="app.canPerm('cms-banners', 'create')" type="primary" secondary @click="router.push({ name: 'cms-banners-create' })">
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
