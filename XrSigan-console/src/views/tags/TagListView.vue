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
  useDialog,
  useMessage,
  type DataTableColumns,
} from 'naive-ui'
import {
  AddOutline,
  CreateOutline,
  EyeOutline,
  RefreshOutline,
  SearchOutline,
  TrashOutline,
} from '@vicons/ionicons5'
import { deleteTag, fetchTagMeta, fetchTags, type AdminTag } from '@/api/tags'
import { tableActionIcon } from '@/utils/tableActionIcon'
import { useAppStore } from '@/stores/app'

const router = useRouter()
const app = useAppStore()
const message = useMessage()
const dialog = useDialog()
const loading = ref(false)
const rows = ref<AdminTag[]>([])
const total = ref(0)
const tagTypes = ref<string[]>([])
const query = reactive({ page: 1, size: 10, keyword: '', tagType: null as string | null })

async function loadMeta() {
  const meta = await fetchTagMeta()
  tagTypes.value = meta.tagTypes || []
}

async function load() {
  loading.value = true
  try {
    const page = await fetchTags({
      page: query.page - 1,
      size: query.size,
      keyword: query.keyword || undefined,
      tagType: query.tagType || undefined,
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
  query.tagType = null
  query.page = 1
  void load()
}

function confirmDelete(row: AdminTag) {
  dialog.warning({
    title: '删除标签',
    content: `确定删除标签「${row.name}」吗？`,
    positiveText: '删除',
    negativeText: '取消',
    onPositiveClick: async () => {
      try {
        await deleteTag(row.id)
        message.success('已删除')
        await load()
        await loadMeta()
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

const columns: DataTableColumns<AdminTag> = [
  { title: '名称', key: 'name' },
  { title: '类型', key: 'tagType', width: 120 },
  {
    title: '上级',
    key: 'parentName',
    width: 140,
    render: (row) => row.parentName || '—',
  },
  {
    title: '描述',
    key: 'description',
    ellipsis: { tooltip: true },
    render: (row) => row.description || '—',
  },
  { title: '排序', key: 'idx', width: 70, render: (row) => row.idx ?? 0 },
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
    width: 130,
    render: (row) =>
      h(NSpace, { size: 2 }, {
        default: () => [
          ...(app.canPerm('tags', 'read')
            ? [tableActionIcon({
                title: '查看',
                icon: EyeOutline,
                onClick: () => router.push({ name: 'tags-detail', params: { id: row.id } }),
              })]
            : []),
          ...(app.canPerm('tags', 'update')
            ? [tableActionIcon({
                title: '编辑',
                icon: CreateOutline,
                onClick: () => router.push({ name: 'tags-edit', params: { id: row.id } }),
              })]
            : []),
          ...(app.canPerm('tags', 'delete')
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
        <div class="min-w-56 flex-1">
          <div class="mb-1 text-xs text-slate-500">关键词</div>
          <NInput
            v-model:value="query.keyword"
            clearable
            placeholder="名称 / 描述"
            @keyup.enter="onSearch"
          />
        </div>
        <div class="w-44">
          <div class="mb-1 text-xs text-slate-500">类型</div>
          <NSelect
            v-model:value="query.tagType"
            clearable
            placeholder="全部类型"
            :options="tagTypes.map((t) => ({ label: t, value: t }))"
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
        <NButton v-if="app.canPerm('tags', 'create')" type="primary" secondary @click="router.push({ name: 'tags-create' })">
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
