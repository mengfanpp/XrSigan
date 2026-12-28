<script setup lang="ts">
import { h, onMounted, ref, type VNode } from 'vue'
import { useRouter } from 'vue-router'
import {
  NButton,
  NCard,
  NDataTable,
  NIcon,
  NInput,
  NSpace,
  useDialog,
  useMessage,
  type DataTableColumns,
} from 'naive-ui'
import {
  AddOutline,
  CreateOutline,
  SearchOutline,
  TrashOutline,
} from '@vicons/ionicons5'
import {
  deleteOrganization,
  fetchOrganizations,
  type AdminOrganization,
} from '@/api/organizations'
import { useAppStore } from '@/stores/app'
import { tableActionIcon } from '@/utils/tableActionIcon'

const router = useRouter()
const app = useAppStore()
const message = useMessage()
const dialog = useDialog()
const loading = ref(false)
const keyword = ref('')
const rows = ref<AdminOrganization[]>([])

async function load() {
  loading.value = true
  try {
    rows.value = await fetchOrganizations(keyword.value || undefined)
  } catch (e) {
    message.error(e instanceof Error ? e.message : '加载失败')
  } finally {
    loading.value = false
  }
}

function confirmDelete(row: AdminOrganization) {
  dialog.warning({
    title: '删除组织',
    content: `确定删除「${row.name}」吗？`,
    positiveText: '删除',
    negativeText: '取消',
    onPositiveClick: async () => {
      try {
        await deleteOrganization(row.id)
        message.success('已删除')
        await load()
      } catch (e) {
        message.error(e instanceof Error ? e.message : '删除失败')
      }
    },
  })
}

const columns: DataTableColumns<AdminOrganization> = [
  { title: '名称', key: 'name', tree: true },
  { title: '编码', key: 'orgCode', render: (r) => r.orgCode || '—' },
  { title: '类型', key: 'orgTypeLabel', width: 100, render: (r) => r.orgTypeLabel || '—' },
  { title: '负责人', key: 'manager', render: (r) => r.manager || '—' },
  { title: '排序', key: 'sortOrder', width: 70 },
  {
    title: '操作',
    key: 'actions',
    width: 140,
    render: (row) => {
      const actions: VNode[] = []
      if (app.canPerm('organizations', 'create')) {
        actions.push(
          tableActionIcon({
            title: '添加下级',
            icon: AddOutline,
            onClick: () =>
              router.push({
                name: 'organizations-create',
                query: { parentId: row.id },
              }),
          }),
        )
      }
      if (app.canPerm('organizations', 'update')) {
        actions.push(
          tableActionIcon({
            title: '编辑',
            icon: CreateOutline,
            onClick: () => router.push({ name: 'organizations-edit', params: { id: row.id } }),
          }),
        )
      }
      if (app.canPerm('organizations', 'delete')) {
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

onMounted(() => void load())
</script>

<template>
  <div class="mx-auto w-full max-w-6xl space-y-5">
    <div class="flex flex-wrap items-end justify-between gap-3 rounded-xl bg-white p-5 ring-1 ring-slate-200/80">
      <div class="min-w-56 flex-1">
        <div class="mb-1 text-xs text-slate-500">关键词</div>
        <NInput
          v-model:value="keyword"
          clearable
          placeholder="名称 / 编码"
          @keyup.enter="load"
        />
      </div>
      <NSpace>
        <NButton type="primary" @click="load">
          <template #icon><NIcon><SearchOutline /></NIcon></template>
          搜索
        </NButton>
        <NButton
          v-if="app.canPerm('organizations', 'create')"
          type="primary"
          secondary
          @click="router.push({ name: 'organizations-create' })"
        >
          <template #icon><NIcon><AddOutline /></NIcon></template>
          新建
        </NButton>
      </NSpace>
    </div>

    <NCard size="small">
      <NDataTable
        :loading="loading"
        :columns="columns"
        :data="rows"
        :row-key="(row: AdminOrganization) => row.id"
        default-expand-all
        :bordered="false"
        size="small"
      />
    </NCard>
  </div>
</template>
