<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import {
  NButton,
  NCard,
  NDataTable,
  NDescriptions,
  NDescriptionsItem,
  NIcon,
  NTag,
  useMessage,
  type DataTableColumns,
} from 'naive-ui'
import { ArrowBackOutline, CreateOutline } from '@vicons/ionicons5'
import { fetchProcess, fetchProcessMeta, type ApprovalNode, type ApprovalProcess, type ProcessMeta } from '@/api/processes'

const route = useRoute()
const router = useRouter()
const message = useMessage()
const id = computed(() => (typeof route.params.id === 'string' ? route.params.id : ''))
const loading = ref(false)
const process = ref<ApprovalProcess | null>(null)
const meta = ref<ProcessMeta | null>(null)

function formatDateTime(value?: string) {
  if (!value) return '—'
  return String(value).replace('T', ' ').slice(0, 16)
}

function approverLabel(node: ApprovalNode) {
  if (node.approverType === 'DEPARTMENT') return '部门'
  if (!node.approverId) return '—'
  if (node.approverType === 'ROLE') {
    return meta.value?.roles.find((r) => r.id === node.approverId)?.label || node.approverId
  }
  return meta.value?.users.find((u) => u.id === node.approverId)?.label || node.approverId
}

async function load() {
  if (!id.value) return
  loading.value = true
  try {
    meta.value = await fetchProcessMeta()
    process.value = await fetchProcess(id.value)
  } catch (e) {
    message.error(e instanceof Error ? e.message : '加载失败')
  } finally {
    loading.value = false
  }
}

const nodeColumns: DataTableColumns<ApprovalNode> = [
  { title: '顺序', key: 'nodeOrder', width: 70 },
  { title: '名称', key: 'nodeName', ellipsis: { tooltip: true } },
  {
    title: '类型',
    key: 'nodeType',
    width: 100,
    render: (row) => (row.nodeType === 'COMPLETION' ? '完成' : '审批'),
  },
  {
    title: '审批人类型',
    key: 'approverType',
    width: 100,
    render: (row) =>
      row.approverType === 'ROLE' ? '角色' : row.approverType === 'DEPARTMENT' ? '部门' : '用户',
  },
  {
    title: '审批人',
    key: 'approverId',
    ellipsis: { tooltip: true },
    render: (row) => approverLabel(row),
  },
  {
    title: '必须',
    key: 'isRequired',
    width: 70,
    render: (row) => (row.isRequired === false ? '否' : '是'),
  },
]

onMounted(() => void load())
</script>

<template>
  <div class="mx-auto w-full max-w-6xl space-y-5">
    <div class="flex flex-wrap items-center justify-between gap-3">
      <NButton quaternary @click="router.push({ name: 'processes' })">
        <template #icon><NIcon><ArrowBackOutline /></NIcon></template>
        返回列表
      </NButton>
      <NButton
        v-if="process"
        type="primary"
        secondary
        @click="router.push({ name: 'processes-edit', params: { id } })"
      >
        <template #icon><NIcon><CreateOutline /></NIcon></template>
        编辑
      </NButton>
    </div>

    <NCard size="small" :loading="loading">
      <template v-if="process">
        <NDescriptions label-placement="left" :column="2" bordered size="small">
          <NDescriptionsItem label="名称">{{ process.name }}</NDescriptionsItem>
          <NDescriptionsItem label="标识">{{ process.processKey }}</NDescriptionsItem>
          <NDescriptionsItem label="状态">
            <NTag
              size="small"
              :type="process.isActive ? 'success' : 'warning'"
              :bordered="false"
            >
              {{ process.isActive ? '启用' : '停用' }}
            </NTag>
          </NDescriptionsItem>
          <NDescriptionsItem label="创建时间">{{ formatDateTime(process.createdAt) }}</NDescriptionsItem>
          <NDescriptionsItem label="更新时间">{{ formatDateTime(process.updatedAt) }}</NDescriptionsItem>
          <NDescriptionsItem label="描述" :span="2">{{ process.description || '—' }}</NDescriptionsItem>
        </NDescriptions>

        <div class="mb-2 mt-6 text-sm font-medium text-slate-700">节点</div>
        <NDataTable
          :columns="nodeColumns"
          :data="process.nodes || []"
          :bordered="false"
          size="small"
        />
      </template>
    </NCard>
  </div>
</template>
