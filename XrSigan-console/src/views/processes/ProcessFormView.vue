<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import {
  NButton,
  NCard,
  NForm,
  NFormItem,
  NIcon,
  NInput,
  NSelect,
  NSwitch,
  useMessage,
} from 'naive-ui'
import { AddOutline, SaveOutline, TrashOutline } from '@vicons/ionicons5'
import {
  createProcess,
  fetchProcess,
  fetchProcessMeta,
  updateProcess,
  type ApprovalNode,
  type ProcessMeta,
} from '@/api/processes'

const route = useRoute()
const router = useRouter()
const message = useMessage()
const editingId = computed(() => (typeof route.params.id === 'string' ? route.params.id : ''))
const isEdit = computed(() => Boolean(editingId.value))
const loading = ref(false)
const saving = ref(false)
const meta = ref<ProcessMeta | null>(null)

const form = reactive({
  name: '',
  processKey: '',
  description: '',
  nodes: [] as ApprovalNode[],
})

function blankNode(): ApprovalNode {
  return {
    nodeName: '',
    nodeType: 'APPROVAL',
    approverType: 'USER',
    approverId: null,
    isRequired: true,
  }
}

async function load() {
  loading.value = true
  try {
    meta.value = await fetchProcessMeta()
    if (isEdit.value) {
      const row = await fetchProcess(editingId.value)
      form.name = row.name
      form.processKey = row.processKey
      form.description = row.description || ''
      form.nodes = (row.nodes || []).map((n) => ({
        id: n.id,
        nodeName: n.nodeName,
        nodeOrder: n.nodeOrder,
        nodeType: n.nodeType || 'APPROVAL',
        approverType: n.approverType || 'USER',
        approverId: n.approverId || null,
        isRequired: n.isRequired !== false,
      }))
    } else if (!form.nodes.length) {
      form.nodes.push(blankNode())
    }
  } catch (e) {
    message.error(e instanceof Error ? e.message : '加载失败')
  } finally {
    loading.value = false
  }
}

function addNode() {
  form.nodes.push(blankNode())
}

function removeNode(index: number) {
  form.nodes.splice(index, 1)
}

function approverOptions(type: string) {
  if (type === 'ROLE') {
    return (meta.value?.roles || []).map((r) => ({ label: r.label, value: r.id }))
  }
  if (type === 'USER') {
    return (meta.value?.users || []).map((u) => ({ label: u.label, value: u.id }))
  }
  return []
}

async function onSubmit() {
  if (!form.name.trim() || !form.processKey.trim()) {
    message.warning('请填写流程名称与标识')
    return
  }
  if (!form.nodes.length) {
    message.warning('请至少添加一个节点')
    return
  }
  for (const [i, n] of form.nodes.entries()) {
    if (!n.nodeName.trim()) {
      message.warning(`请填写第 ${i + 1} 个节点名称`)
      return
    }
  }
  saving.value = true
  try {
    const payload = {
      name: form.name.trim(),
      processKey: form.processKey.trim(),
      description: form.description.trim() || undefined,
      nodes: form.nodes.map((n, idx) => ({
        id: n.id,
        nodeName: n.nodeName.trim(),
        nodeOrder: idx + 1,
        nodeType: n.nodeType,
        approverType: n.approverType,
        approverId: n.approverType === 'DEPARTMENT' ? undefined : n.approverId || undefined,
        isRequired: n.isRequired !== false,
      })),
    }
    if (isEdit.value) {
      await updateProcess(editingId.value, payload)
      message.success('已更新')
    } else {
      await createProcess(payload)
      message.success('已创建')
    }
    await router.push({ name: 'processes' })
  } catch (e) {
    message.error(e instanceof Error ? e.message : '保存失败')
  } finally {
    saving.value = false
  }
}

onMounted(() => void load())
</script>

<template>
  <div class="mx-auto w-full max-w-6xl">
    <NCard size="small" :loading="loading">
      <NForm label-placement="top" class="max-w-3xl">
        <NFormItem label="流程名称" required>
          <NInput v-model:value="form.name" maxlength="100" />
        </NFormItem>
        <NFormItem label="流程标识" required>
          <NInput
            v-model:value="form.processKey"
            maxlength="100"
            placeholder="业务类型 key，如 order / expense"
          />
          <template #feedback>
            <span class="text-slate-400">用于业务侧 startProcess 关联；建议小写字母与连字符</span>
          </template>
        </NFormItem>
        <NFormItem label="描述">
          <NInput v-model:value="form.description" type="textarea" :rows="2" maxlength="500" />
        </NFormItem>
      </NForm>

      <div class="mb-3 mt-6 flex items-center justify-between">
        <div class="text-sm font-medium text-slate-700">审批节点</div>
        <NButton size="small" @click="addNode">
          <template #icon><NIcon><AddOutline /></NIcon></template>
          添加节点
        </NButton>
      </div>

      <div class="space-y-3">
        <div
          v-for="(node, index) in form.nodes"
          :key="index"
          class="rounded-lg border border-slate-200 bg-slate-50/60 p-4"
        >
          <div class="mb-3 flex items-center justify-between">
            <div class="text-sm font-medium text-slate-600">节点 {{ index + 1 }}</div>
            <NButton
              size="tiny"
              quaternary
              type="error"
              :disabled="form.nodes.length <= 1"
              @click="removeNode(index)"
            >
              <template #icon><NIcon><TrashOutline /></NIcon></template>
              删除
            </NButton>
          </div>
          <div class="grid grid-cols-1 gap-3 md:grid-cols-2">
            <NFormItem label="节点名称" required :show-feedback="false">
              <NInput v-model:value="node.nodeName" maxlength="100" />
            </NFormItem>
            <NFormItem label="节点类型" :show-feedback="false">
              <NSelect
                v-model:value="node.nodeType"
                :options="(meta?.nodeTypes || []).map((t) => ({ label: t.label, value: t.value }))"
              />
            </NFormItem>
            <NFormItem label="审批人类型" :show-feedback="false">
              <NSelect
                v-model:value="node.approverType"
                :options="(meta?.approverTypes || []).map((t) => ({ label: t.label, value: t.value }))"
                @update:value="node.approverId = null"
              />
            </NFormItem>
            <NFormItem
              v-if="node.approverType !== 'DEPARTMENT'"
              label="审批人"
              :show-feedback="false"
            >
              <NSelect
                v-model:value="node.approverId"
                clearable
                filterable
                :options="approverOptions(node.approverType)"
              />
            </NFormItem>
            <NFormItem label="必须审批" :show-feedback="false">
              <NSwitch v-model:value="node.isRequired" />
            </NFormItem>
          </div>
        </div>
      </div>

      <div class="mt-6 flex justify-end gap-2">
        <NButton @click="router.push({ name: 'processes' })">取消</NButton>
        <NButton type="primary" :loading="saving" @click="onSubmit">
          <template #icon><NIcon><SaveOutline /></NIcon></template>
          保存
        </NButton>
      </div>
    </NCard>
  </div>
</template>
