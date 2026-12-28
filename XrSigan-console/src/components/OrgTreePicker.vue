<script setup lang="ts">
import { computed, h, ref, watch } from 'vue'
import {
  NButton,
  NIcon,
  NInput,
  NInputGroup,
  NModal,
  NSpace,
  NTree,
  type TreeOption,
} from 'naive-ui'
import { BusinessOutline, PeopleOutline } from '@vicons/ionicons5'
import type { AdminOrganization } from '@/api/organizations'

const props = defineProps<{
  modelValue: string | null
  displayName?: string | null
  tree: AdminOrganization[]
  excludeIds?: string[]
  placeholder?: string
}>()

const emit = defineEmits<{
  'update:modelValue': [value: string | null]
  'update:displayName': [value: string | null]
}>()

const show = ref(false)
const keyword = ref('')
const pendingKey = ref<string | null>(null)

function toOptions(nodes: AdminOrganization[], exclude: Set<string>): TreeOption[] {
  const result: TreeOption[] = []
  for (const node of nodes) {
    if (exclude.has(node.id)) continue
    const children = node.children?.length
      ? toOptions(node.children, exclude)
      : undefined
    const isOrgUnit =
      node.orgType === 'HEADQUARTERS' ||
      node.orgType === 'BRANCH' ||
      node.orgType === 'COMPANY'
    result.push({
      key: node.id,
      label: node.name,
      children: children?.length ? children : undefined,
      prefix: () =>
        h(NIcon, { size: 16, class: 'text-slate-500' }, {
          default: () => h(isOrgUnit ? BusinessOutline : PeopleOutline),
        }),
    })
  }
  return result
}

const excludeSet = computed(() => new Set(props.excludeIds || []))
const treeOptions = computed(() => toOptions(props.tree || [], excludeSet.value))

function filterTree(options: TreeOption[], kw: string): TreeOption[] {
  if (!kw) return options
  const lower = kw.toLowerCase()
  const walk = (nodes: TreeOption[]): TreeOption[] => {
    const out: TreeOption[] = []
    for (const n of nodes) {
      const kids = n.children ? walk(n.children as TreeOption[]) : []
      const selfMatch = String(n.label || '').toLowerCase().includes(lower)
      if (selfMatch || kids.length) {
        out.push({
          ...n,
          children: kids.length ? kids : selfMatch ? n.children : undefined,
        })
      }
    }
    return out
  }
  return walk(options)
}

const filteredOptions = computed(() => filterTree(treeOptions.value, keyword.value.trim()))
const selectedKeys = computed(() => (pendingKey.value ? [pendingKey.value] : []))

function findName(nodes: AdminOrganization[], id: string): string | null {
  for (const n of nodes) {
    if (n.id === id) return n.name
    if (n.children?.length) {
      const found = findName(n.children, id)
      if (found) return found
    }
  }
  return null
}

function open() {
  pendingKey.value = props.modelValue
  keyword.value = ''
  show.value = true
}

function confirm() {
  if (!pendingKey.value) {
    emit('update:modelValue', null)
    emit('update:displayName', null)
  } else {
    emit('update:modelValue', pendingKey.value)
    emit('update:displayName', findName(props.tree, pendingKey.value))
  }
  show.value = false
}

function clear() {
  pendingKey.value = null
  emit('update:modelValue', null)
  emit('update:displayName', null)
  show.value = false
}

watch(
  [() => props.modelValue, () => props.tree],
  ([id]) => {
    if (id && !props.displayName) {
      const name = findName(props.tree, id)
      if (name) emit('update:displayName', name)
    }
  },
  { immediate: true },
)
</script>

<template>
  <NInputGroup class="w-full">
    <NInput
      :value="displayName || ''"
      readonly
      :placeholder="placeholder || '请选择组织机构'"
      @click="open"
    />
    <NButton @click="open">
      <template #icon>
        <NIcon><BusinessOutline /></NIcon>
      </template>
    </NButton>
  </NInputGroup>

  <NModal
    v-model:show="show"
    preset="card"
    title="选择部门"
    :style="{ width: '520px' }"
    :mask-closable="false"
  >
    <NInput
      v-model:value="keyword"
      clearable
      placeholder="搜索部门..."
      class="mb-3"
    />
    <div class="max-h-80 min-h-48 overflow-auto rounded-lg border border-slate-200 p-2">
      <NTree
        block-line
        expand-on-click
        selectable
        default-expand-all
        :selected-keys="selectedKeys"
        :data="filteredOptions"
        @update:selected-keys="
          (keys) => {
            pendingKey = keys[0] != null ? String(keys[0]) : null
          }
        "
      />
      <div v-if="!filteredOptions.length" class="py-8 text-center text-sm text-slate-400">
        暂无组织机构
      </div>
    </div>
    <template #footer>
      <NSpace justify="end">
        <NButton @click="clear">清除</NButton>
        <NButton type="primary" @click="confirm">确定</NButton>
      </NSpace>
    </template>
  </NModal>
</template>
