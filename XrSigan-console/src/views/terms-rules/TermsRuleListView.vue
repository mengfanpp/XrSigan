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
  BanOutline,
  CheckmarkCircleOutline,
  CreateOutline,
  EyeOutline,
  RefreshOutline,
  SearchOutline,
  TrashOutline,
} from '@vicons/ionicons5'
import {
  deleteTermsRule,
  disableTermsRule,
  enableTermsRule,
  fetchTermsRules,
  type AdminTermsRule,
} from '@/api/termsRules'
import { tableActionIcon } from '@/utils/tableActionIcon'
import { useAppStore } from '@/stores/app'

const router = useRouter()
const app = useAppStore()
const message = useMessage()
const dialog = useDialog()
const loading = ref(false)
const rows = ref<AdminTermsRule[]>([])
const total = ref(0)
const query = reactive({
  page: 1,
  size: 10,
  keyword: '',
  status: null as number | null,
})

const statusOptions = [
  { label: '全部状态', value: 'all' },
  { label: '启用', value: '0' },
  { label: '禁用', value: '-10' },
]
const statusFilter = ref('all')

async function load() {
  loading.value = true
  try {
    const status =
      statusFilter.value === 'all' ? null : Number(statusFilter.value)
    const page = await fetchTermsRules({
      page: query.page - 1,
      size: query.size,
      keyword: query.keyword || undefined,
      status,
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
  statusFilter.value = 'all'
  query.page = 1
  void load()
}

async function toggleStatus(row: AdminTermsRule) {
  try {
    if (row.status === 0) {
      await disableTermsRule(row.id)
      message.success('已禁用')
    } else {
      await enableTermsRule(row.id)
      message.success('已启用')
    }
    await load()
  } catch (e) {
    message.error(e instanceof Error ? e.message : '操作失败')
  }
}

function confirmDelete(row: AdminTermsRule) {
  dialog.warning({
    title: '删除条款',
    content: `确定删除「${row.title}」吗？`,
    positiveText: '删除',
    negativeText: '取消',
    onPositiveClick: async () => {
      try {
        await deleteTermsRule(row.id)
        message.success('已删除')
        await load()
      } catch (e) {
        message.error(e instanceof Error ? e.message : '删除失败')
      }
    },
  })
}

function when(value?: string | null) {
  if (!value) return '—'
  return String(value).replace('T', ' ').slice(0, 16)
}

const columns: DataTableColumns<AdminTermsRule> = [
  { title: '标题', key: 'title' },
  {
    title: '访问标识',
    key: 'slug',
    width: 180,
    render: (row) => h('code', { class: 'text-xs text-slate-600' }, row.slug),
  },
  {
    title: '排序',
    key: 'sortOrder',
    width: 70,
    render: (row) => row.sortOrder ?? 0,
  },
  {
    title: '状态',
    key: 'status',
    width: 90,
    render: (row) =>
      h(
        NTag,
        { size: 'small', type: row.status === 0 ? 'success' : 'warning', bordered: false },
        { default: () => (row.status === 0 ? '启用' : '禁用') },
      ),
  },
  {
    title: '创建/更新时间',
    key: 'createdAt',
    width: 168,
    render: (row) =>
      h('div', { class: 'leading-5 text-xs text-slate-600' }, [
        h('div', { class: 'whitespace-nowrap' }, when(row.createdAt)),
        h('div', { class: 'whitespace-nowrap' }, when(row.updatedAt)),
      ]),
  },
  {
    title: '操作',
    key: 'actions',
    width: 160,
    render: (row) =>
      h(NSpace, { size: 2 }, {
        default: () => [
          ...(app.canPerm('terms-rules', 'read')
            ? [tableActionIcon({
                title: '查看',
                icon: EyeOutline,
                onClick: () => router.push({ name: 'terms-rules-detail', params: { id: row.id } }),
              })]
            : []),
          ...(app.canPerm('terms-rules', 'update')
            ? [tableActionIcon({
                title: '编辑',
                icon: CreateOutline,
                onClick: () => router.push({ name: 'terms-rules-edit', params: { id: row.id } }),
              })]
            : []),
          ...(app.canPerm('terms-rules', 'status')
            ? [tableActionIcon({
                title: row.status === 0 ? '禁用' : '启用',
                icon: row.status === 0 ? BanOutline : CheckmarkCircleOutline,
                type: row.status === 0 ? 'warning' : 'success',
                onClick: () => void toggleStatus(row),
              })]
            : []),
          ...(app.canPerm('terms-rules', 'delete')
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
        <div class="min-w-56 flex-1">
          <div class="mb-1 text-xs text-slate-500">关键词</div>
          <NInput
            v-model:value="query.keyword"
            clearable
            placeholder="按标题搜索"
            @keyup.enter="onSearch"
          />
        </div>
        <div class="w-36">
          <div class="mb-1 text-xs text-slate-500">状态</div>
          <NSelect v-model:value="statusFilter" :options="statusOptions" />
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
        <NButton v-if="app.canPerm('terms-rules', 'create')" type="primary" secondary @click="router.push({ name: 'terms-rules-create' })">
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
