<script setup lang="ts">
import { computed, h, onMounted, reactive, ref } from 'vue'
import {
  NButton,
  NCard,
  NDataTable,
  NForm,
  NFormItem,
  NIcon,
  NInput,
  NModal,
  NSelect,
  NSpace,
  NSwitch,
  NTag,
  useDialog,
  useMessage,
  type DataTableColumns,
} from 'naive-ui'
import { AddOutline, CreateOutline, TrashOutline } from '@vicons/ionicons5'
import {
  createSetting,
  deleteSetting,
  fetchSettings,
  updateSetting,
  type SystemConfigItem,
} from '@/api/settings'
import { tableActionIcon } from '@/utils/tableActionIcon'

const message = useMessage()
const dialog = useDialog()
const loading = ref(false)
const rows = ref<SystemConfigItem[]>([])
const showModal = ref(false)
const saving = ref(false)
const editing = ref<SystemConfigItem | null>(null)

const form = reactive({
  configKey: '',
  valueType: 'TEXT',
  configValue: '',
  description: '',
})

const typeOptions = [
  { label: 'TEXT', value: 'TEXT' },
  { label: 'NUMBER', value: 'NUMBER' },
  { label: 'BOOLEAN', value: 'BOOLEAN' },
  { label: 'JSON', value: 'JSON' },
]

const boolValue = computed({
  get: () => form.configValue === 'true' || form.configValue === '1',
  set: (v: boolean) => {
    form.configValue = v ? 'true' : 'false'
  },
})

async function load() {
  loading.value = true
  try {
    rows.value = await fetchSettings()
  } catch (e) {
    message.error(e instanceof Error ? e.message : '加载失败')
  } finally {
    loading.value = false
  }
}

function openCreate() {
  editing.value = null
  form.configKey = ''
  form.valueType = 'TEXT'
  form.configValue = ''
  form.description = ''
  showModal.value = true
}

function openEdit(row: SystemConfigItem) {
  editing.value = row
  form.configKey = row.configKey
  form.valueType = row.valueType
  form.configValue = row.configValue || ''
  form.description = row.description || ''
  showModal.value = true
}

async function onSave() {
  if (!form.configKey.trim()) {
    message.warning('请填写配置键')
    return
  }
  saving.value = true
  try {
    const payload = {
      configKey: form.configKey.trim(),
      valueType: form.valueType,
      configValue: form.configValue,
      description: form.description,
    }
    if (editing.value) {
      await updateSetting(editing.value.id, payload)
      message.success('已更新')
    } else {
      await createSetting(payload)
      message.success('已创建')
    }
    showModal.value = false
    await load()
  } catch (e) {
    message.error(e instanceof Error ? e.message : '保存失败')
  } finally {
    saving.value = false
  }
}

const longTextEllipsis = {
  tooltip: {
    placement: 'top' as const,
    zIndex: 5000,
    contentStyle: {
      maxWidth: 'min(520px, calc(100vw - 260px))',
      maxHeight: '280px',
      overflow: 'auto',
      whiteSpace: 'pre-wrap',
      wordBreak: 'break-word' as const,
    },
  },
}

const columns: DataTableColumns<SystemConfigItem> = [
  { title: '配置键', key: 'configKey', ellipsis: longTextEllipsis },
  {
    title: '类型',
    key: 'valueType',
    width: 96,
    render: (row) => h(NTag, { size: 'small' }, { default: () => row.valueType }),
  },
  {
    title: '值',
    key: 'configValue',
    ellipsis: longTextEllipsis,
    width: 200,
    render: (row) => row.configValue || '—',
  },
  {
    title: '说明',
    key: 'description',
    ellipsis: longTextEllipsis,
    render: (row) => row.description || '—',
  },
  {
    title: '操作',
    key: 'actions',
    width: 110,
    render: (row) =>
      h(NSpace, { size: 2 }, {
        default: () => [
          tableActionIcon({
            title: '编辑',
            icon: CreateOutline,
            onClick: () => openEdit(row),
          }),
          row.protectedKey
            ? h('span', { class: 'px-1 text-xs text-slate-400' }, '受保护')
            : tableActionIcon({
                title: '删除',
                icon: TrashOutline,
                type: 'error',
                onClick: () => {
                  dialog.warning({
                    title: '删除配置',
                    content: `确定删除「${row.configKey}」吗？`,
                    positiveText: '删除',
                    negativeText: '取消',
                    onPositiveClick: async () => {
                      try {
                        await deleteSetting(row.id)
                        message.success('已删除')
                        await load()
                      } catch (e) {
                        message.error(e instanceof Error ? e.message : '删除失败')
                      }
                    },
                  })
                },
              }),
        ],
      }),
  },
]

onMounted(() => void load())
</script>

<template>
  <div class="mx-auto w-full max-w-6xl space-y-5">
    <div class="flex flex-wrap items-start justify-between gap-3 rounded-xl bg-white p-5 ring-1 ring-slate-200/80">
      <p class="text-sm text-slate-500">
        登录限流、单设备登录请使用左侧对应菜单；此处管理其余系统参数。
      </p>
      <NButton type="primary" @click="openCreate">
        <template #icon><NIcon><AddOutline /></NIcon></template>
        新建配置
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
  </div>

  <NModal
    v-model:show="showModal"
    preset="card"
    :title="editing ? '编辑配置' : '新建配置'"
    :style="{ width: '605px' }"
    :mask-closable="false"
  >
    <NForm label-placement="left" label-width="72" size="small" @submit.prevent="onSave">
      <NFormItem label="配置键" required>
        <NInput v-model:value="form.configKey" :disabled="Boolean(editing?.protectedKey)" />
      </NFormItem>
      <NFormItem label="类型" required>
        <NSelect v-model:value="form.valueType" :options="typeOptions" />
      </NFormItem>
      <NFormItem label="值">
        <NSwitch v-if="form.valueType === 'BOOLEAN'" v-model:value="boolValue" />
        <NInput
          v-else-if="form.valueType === 'JSON'"
          v-model:value="form.configValue"
          type="textarea"
          :rows="8"
          placeholder='例如 {"a":1}'
        />
        <NInput
          v-else
          v-model:value="form.configValue"
          :placeholder="form.valueType === 'NUMBER' ? '数字' : '文本值'"
        />
      </NFormItem>
      <NFormItem label="说明">
        <NInput v-model:value="form.description" />
      </NFormItem>
      <NSpace justify="end">
        <NButton @click="showModal = false">取消</NButton>
        <NButton type="primary" :loading="saving" @click="onSave">保存</NButton>
      </NSpace>
    </NForm>
  </NModal>
</template>
