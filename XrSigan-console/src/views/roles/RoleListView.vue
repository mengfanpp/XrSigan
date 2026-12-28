<script setup lang="ts">
import { h, onMounted, reactive, ref, type VNode } from 'vue'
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
  RefreshOutline,
  SearchOutline,
  TrashOutline,
} from '@vicons/ionicons5'
import { deleteRole, fetchRoles, type AdminRole } from '@/api/roles'
import { useAppStore } from '@/stores/app'
import { tableActionIcon } from '@/utils/tableActionIcon'

const router = useRouter()
const app = useAppStore()
const message = useMessage()
const dialog = useDialog()
const loading = ref(false)
const rows = ref<AdminRole[]>([])
const total = ref(0)
const query = reactive({ page: 1, size: 10, keyword: '' })

async function load() {
  loading.value = true
  try {
    const page = await fetchRoles({
      page: query.page - 1,
      size: query.size,
      keyword: query.keyword || undefined,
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
  query.page = 1
  void load()
}

function confirmDelete(row: AdminRole) {
  dialog.warning({
    title: '删除角色',
    content: `确定删除角色「${row.name}」吗？`,
    positiveText: '删除',
    negativeText: '取消',
    onPositiveClick: async () => {
      try {
        await deleteRole(row.id)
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

const columns: DataTableColumns<AdminRole> = [
  {
    title: '角色信息',
    key: 'name',
    render: (row) =>
      h('div', { class: 'space-y-0.5' }, [
        h('div', { class: 'font-medium text-slate-800' }, row.name),
        h('div', { class: 'text-xs text-slate-400' }, row.code || row.id),
      ]),
  },
  {
    title: '描述',
    key: 'description',
    ellipsis: { tooltip: true },
    render: (row) => row.description || '—',
  },
  {
    title: '权限数',
    key: 'permissionCount',
    width: 90,
    render: (row) => row.permissionCount ?? 0,
  },
  {
    title: '类型',
    key: 'adminRole',
    width: 110,
    render: (row) =>
      h(
        NTag,
        { size: 'small', type: row.adminRole ? 'warning' : 'default', bordered: false },
        { default: () => (row.adminRole ? '系统角色' : '自定义') },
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
    width: 140,
    render: (row) =>
      h(NSpace, { size: 2 }, {
        default: () => {
          const actions: VNode[] = []
          if (app.canPerm('roles', 'read')) {
            actions.push(
              tableActionIcon({
                title: '查看',
                icon: EyeOutline,
                onClick: () => router.push({ name: 'roles-detail', params: { id: row.id } }),
              }),
            )
          }
          if (!row.adminRole && app.canPerm('roles', 'update')) {
            actions.push(
              tableActionIcon({
                title: '编辑',
                icon: CreateOutline,
                onClick: () => router.push({ name: 'roles-edit', params: { id: row.id } }),
              }),
            )
          }
          if (!row.adminRole && app.canPerm('roles', 'delete')) {
            actions.push(
              tableActionIcon({
                title: '删除',
                icon: TrashOutline,
                type: 'error',
                onClick: () => confirmDelete(row),
              }),
            )
          }
          if (!actions.length) {
            return [h('span', { class: 'text-xs text-slate-400' }, '—')]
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
      <div class="min-w-56 flex-1">
        <div class="mb-1 text-xs text-slate-500">关键词</div>
        <NInput
          v-model:value="query.keyword"
          clearable
          placeholder="请输入角色名称"
          @keyup.enter="onSearch"
        />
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
        <NButton
          v-if="app.canPerm('roles', 'create')"
          type="primary"
          secondary
          @click="router.push({ name: 'roles-create' })"
        >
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
