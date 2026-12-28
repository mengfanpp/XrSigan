<script setup lang="ts">
import { h, onMounted, reactive, ref, type VNode } from 'vue'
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
import { deleteUser, fetchUsers, updateUserStatus } from '@/api/users'
import type { AdminUser } from '@/types/admin'
import { useAppStore } from '@/stores/app'
import { tableActionIcon } from '@/utils/tableActionIcon'

const router = useRouter()
const app = useAppStore()
const message = useMessage()
const dialog = useDialog()

const loading = ref(false)
const rows = ref<AdminUser[]>([])
const total = ref(0)
const query = reactive({
  page: 1,
  size: 10,
  keyword: '',
  department: '',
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
    const page = await fetchUsers({
      page: query.page - 1,
      size: query.size,
      keyword: query.keyword || undefined,
      department: query.department || undefined,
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
  query.department = ''
  statusFilter.value = 'all'
  query.page = 1
  void load()
}

function confirmDelete(row: AdminUser) {
  dialog.warning({
    title: '删除用户',
    content: `确定删除用户「${row.username}」吗？`,
    positiveText: '删除',
    negativeText: '取消',
    onPositiveClick: async () => {
      try {
        await deleteUser(row.id)
        message.success('删除成功')
        await load()
      } catch (e) {
        message.error(e instanceof Error ? e.message : '删除失败')
      }
    },
  })
}

async function toggleStatus(row: AdminUser) {
  const next = row.status === 0 ? -10 : 0
  try {
    await updateUserStatus(row.id, next)
    message.success('状态已更新')
    await load()
  } catch (e) {
    message.error(e instanceof Error ? e.message : '更新失败')
  }
}

function when(value?: string | null) {
  if (!value) return '—'
  return String(value).replace('T', ' ').slice(0, 16)
}

const columns: DataTableColumns<AdminUser> = [
  {
    title: '用户',
    key: 'username',
    render(row) {
      return h('div', { class: 'space-y-1' }, [
        h('div', { class: 'font-medium text-slate-800' }, row.realName || row.username),
        h('div', { class: 'text-xs text-slate-500' }, row.username),
      ])
    },
  },
  {
    title: '联系方式',
    key: 'email',
    render(row) {
      return h('div', { class: 'space-y-1 text-sm' }, [
        h('div', row.email || '—'),
        h('div', { class: 'text-slate-500' }, row.phone || '—'),
      ])
    },
  },
  {
    title: '部门 / 职位',
    key: 'org',
    render(row) {
      return h('div', { class: 'space-y-1 text-sm' }, [
        h('div', row.organizationDisplayName || '—'),
        h('div', { class: 'text-slate-500' }, row.position || '—'),
      ])
    },
  },
  {
    title: '角色',
    key: 'roles',
    render(row) {
      if (!row.roleNames?.length) return '—'
      return h(
        NSpace,
        { size: 4 },
        {
          default: () =>
            row.roleNames!.map((name) => h(NTag, { size: 'small', bordered: false }, { default: () => name })),
        },
      )
    },
  },
  {
    title: '状态',
    key: 'status',
    width: 90,
    render(row) {
      const enabled = row.status === 0
      return h(
        NTag,
        { type: enabled ? 'success' : 'warning', size: 'small' },
        { default: () => (enabled ? '启用' : '禁用') },
      )
    },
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
    render(row) {
      const actions: VNode[] = []
      if (app.canPerm('users', 'read')) {
        actions.push(
          tableActionIcon({
            title: '查看',
            icon: EyeOutline,
            onClick: () => router.push({ name: 'users-detail', params: { id: row.id } }),
          }),
        )
      }
      if (row.superAdmin) {
        if (!actions.length) {
          return h('span', { class: 'text-xs text-slate-400' }, '超级管理员')
        }
        return h(NSpace, { size: 2 }, {
          default: () => [
            ...actions,
            h('span', { class: 'text-xs text-slate-400' }, '超级管理员'),
          ],
        })
      }
      if (app.canPerm('users', 'update')) {
        actions.push(
          tableActionIcon({
            title: '编辑',
            icon: CreateOutline,
            onClick: () => router.push({ name: 'users-edit', params: { id: row.id } }),
          }),
        )
      }
      if (app.canPerm('users', 'status')) {
        actions.push(
          tableActionIcon({
            title: row.status === 0 ? '禁用' : '启用',
            icon: row.status === 0 ? BanOutline : CheckmarkCircleOutline,
            type: row.status === 0 ? 'warning' : 'success',
            onClick: () => void toggleStatus(row),
          }),
        )
      }
      if (app.canPerm('users', 'delete')) {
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
        return h('span', { class: 'text-xs text-slate-400' }, '—')
      }
      return h(NSpace, { size: 2 }, { default: () => actions })
    },
  },
]

onMounted(() => {
  void load()
})
</script>

<template>
  <div class="mx-auto w-full max-w-6xl space-y-5">
    <div class="flex flex-wrap items-end justify-between gap-3 rounded-xl bg-white p-5 ring-1 ring-slate-200/80">
      <div class="flex min-w-0 flex-1 flex-wrap items-end gap-3">
        <div class="min-w-56 flex-1">
          <div class="mb-1 text-xs text-slate-500">关键词</div>
          <NInput v-model:value="query.keyword" placeholder="用户名 / 姓名 / 邮箱" clearable @keyup.enter="onSearch" />
        </div>
        <div class="min-w-44">
          <div class="mb-1 text-xs text-slate-500">组织名称</div>
          <NInput v-model:value="query.department" placeholder="部门名称" clearable @keyup.enter="onSearch" />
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
        <NButton
          v-if="app.canPerm('users', 'create')"
          type="primary"
          secondary
          @click="router.push({ name: 'users-create' })"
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
        :single-line="false"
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
