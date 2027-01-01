<script setup lang="ts">
import { h, onMounted, ref } from 'vue'
import {
  NButton,
  NCard,
  NDataTable,
  NInput,
  NModal,
  NRadioButton,
  NRadioGroup,
  NSpace,
  useMessage,
  type DataTableColumns,
} from 'naive-ui'
import { CheckmarkOutline, CloseOutline, RefreshOutline } from '@vicons/ionicons5'
import { NIcon } from 'naive-ui'
import { approveTask, fetchTasks, rejectTask, type WorkflowTask } from '@/api/tasks'
import { tableActionIcon } from '@/utils/tableActionIcon'
import { useAppStore } from '@/stores/app'

const app = useAppStore()
const message = useMessage()
const loading = ref(false)
const rows = ref<WorkflowTask[]>([])
const mine = ref(true)
const isAdmin = ref(false)
const actionTask = ref<WorkflowTask | null>(null)
const actionMode = ref<'approve' | 'reject'>('approve')
const comment = ref('')
const submitting = ref(false)
const showModal = ref(false)

function formatDateTime(value?: string) {
  if (!value) return '—'
  return String(value).replace('T', ' ').slice(0, 16)
}

async function load() {
  loading.value = true
  try {
    const data = await fetchTasks({ mine: mine.value })
    rows.value = data.content || []
    isAdmin.value = Boolean(data.isAdmin)
    mine.value = data.mine
  } catch (e) {
    message.error(e instanceof Error ? e.message : '加载失败')
  } finally {
    loading.value = false
  }
}

function openAction(row: WorkflowTask, mode: 'approve' | 'reject') {
  actionTask.value = row
  actionMode.value = mode
  comment.value = ''
  showModal.value = true
}

async function submitAction() {
  if (!actionTask.value) return
  if (actionMode.value === 'reject' && !comment.value.trim()) {
    message.warning('拒绝时请填写意见')
    return
  }
  submitting.value = true
  try {
    if (actionMode.value === 'approve') {
      await approveTask(actionTask.value.id, comment.value.trim() || undefined)
      message.success('审批成功')
    } else {
      await rejectTask(actionTask.value.id, comment.value.trim())
      message.success('已拒绝')
    }
    showModal.value = false
    await load()
  } catch (e) {
    message.error(e instanceof Error ? e.message : '操作失败')
  } finally {
    submitting.value = false
  }
}

const columns: DataTableColumns<WorkflowTask> = [
  {
    title: '任务',
    key: 'name',
    ellipsis: { tooltip: true },
    render: (row) =>
      h('div', { class: 'min-w-0' }, [
        h('div', { class: 'truncate font-medium text-slate-800' }, row.name || '—'),
        h('div', { class: 'truncate text-xs text-slate-400' }, row.id),
      ]),
  },
  {
    title: '流程实例',
    key: 'processInstanceId',
    ellipsis: { tooltip: true },
    render: (row) =>
      h('div', { class: 'min-w-0' }, [
        h('div', { class: 'truncate' }, row.processInstanceId || '—'),
        h('div', { class: 'truncate text-xs text-slate-400' }, row.processDefinitionId || ''),
      ]),
  },
  {
    title: '业务',
    key: 'businessType',
    width: 140,
    ellipsis: { tooltip: true },
    render: (row) =>
      row.businessType
        ? `${row.businessType}${row.businessId ? ' / ' + row.businessId.slice(0, 8) : ''}`
        : '—',
  },
  {
    title: '创建时间',
    key: 'createTime',
    width: 150,
    render: (row) => formatDateTime(row.createTime),
  },
  {
    title: '操作',
    key: 'actions',
    width: 110,
    render: (row) =>
      h(NSpace, { size: 2 }, {
        default: () => [
          ...(app.canPerm('tasks', 'approve')
            ? [tableActionIcon({
                title: '同意',
                icon: CheckmarkOutline,
                type: 'success',
                onClick: () => openAction(row, 'approve'),
              })]
            : []),
          ...(app.canPerm('tasks', 'reject')
            ? [tableActionIcon({
                title: '拒绝',
                icon: CloseOutline,
                type: 'error',
                onClick: () => openAction(row, 'reject'),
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
      <div>
        <div class="mb-1 text-xs text-slate-500">范围</div>
        <NRadioGroup v-model:value="mine" name="mine" @update:value="load">
          <NRadioButton :value="true">我的待办</NRadioButton>
          <NRadioButton v-if="isAdmin" :value="false">全部活动任务</NRadioButton>
        </NRadioGroup>
      </div>
      <NButton @click="load">
        <template #icon><NIcon><RefreshOutline /></NIcon></template>
        刷新
      </NButton>
    </div>

    <NCard size="small">
      <NDataTable
        :loading="loading"
        :columns="columns"
        :data="rows"
        :bordered="false"
        size="small"
      />
    </NCard>

    <NModal
      v-model:show="showModal"
      preset="card"
      :title="actionMode === 'approve' ? '同意任务' : '拒绝任务'"
      :style="{ width: '480px' }"
      :mask-closable="false"
    >
      <p class="mb-3 text-sm text-slate-600">
        {{ actionTask?.name || actionTask?.id }}
      </p>
      <div class="mb-1 text-xs text-slate-500">
        审批意见{{ actionMode === 'reject' ? '（必填）' : '（可选）' }}
      </div>
      <NInput v-model:value="comment" type="textarea" :rows="3" placeholder="填写意见" />
      <div class="mt-4 flex justify-end gap-2">
        <NButton @click="showModal = false">取消</NButton>
        <NButton
          :type="actionMode === 'approve' ? 'primary' : 'error'"
          :loading="submitting"
          @click="submitAction"
        >
          {{ actionMode === 'approve' ? '同意' : '拒绝' }}
        </NButton>
      </div>
    </NModal>
  </div>
</template>
