<script setup lang="ts">
import { NButton, NIcon, NSpace, NTag, NTooltip } from 'naive-ui'
import {
  AddOutline,
  CreateOutline,
  LinkOutline,
  ReorderTwoOutline,
  TrashOutline,
} from '@vicons/ionicons5'
import type { CmsMenuItemNode } from '@/api/cmsMenus'

defineOptions({ name: 'CmsMenuSortableNode' })

defineProps<{
  item: CmsMenuItemNode
  depth: number
  canUpdate?: boolean
  canCreate?: boolean
  canDelete?: boolean
}>()

const emit = defineEmits<{
  edit: [id: string]
  addChild: [parentId: string]
  remove: [item: CmsMenuItemNode]
}>()
</script>

<template>
  <li class="menu-sortable-item" :data-id="item.id">
    <div
      class="flex items-center gap-2 rounded-lg border border-slate-200 bg-white px-3 py-2.5 shadow-sm transition hover:border-blue-300"
    >
      <span
        class="drag-handle shrink-0 cursor-grab px-1 text-slate-400 hover:text-slate-600 active:cursor-grabbing"
        title="拖拽排序"
      >
        <NIcon :size="18"><ReorderTwoOutline /></NIcon>
      </span>
      <div class="min-w-0 flex-1">
        <div class="flex flex-wrap items-center gap-2">
          <NIcon
            :size="14"
            :class="item.children?.length ? 'text-amber-500' : 'text-slate-400'"
          >
            <LinkOutline />
          </NIcon>
          <span class="font-medium text-slate-800">{{ item.title }}</span>
          <span v-if="depth > 0" class="text-xs text-slate-400">L{{ depth + 1 }}</span>
          <NTag
            v-if="item.visible === false"
            size="tiny"
            type="warning"
            :bordered="false"
          >
            隐藏
          </NTag>
        </div>
        <div class="mt-0.5 truncate text-xs text-slate-500">
          {{ item.url }}
          <span class="text-slate-400">
            · {{ item.urlType === 'external' ? '外链' : '内链' }}
          </span>
        </div>
      </div>
      <div class="flex shrink-0 items-center gap-1">
        <span class="mr-1 hidden text-xs text-slate-400 sm:inline">#{{ item.sortOrder ?? 0 }}</span>
        <NSpace :size="2">
          <NTooltip v-if="canUpdate">
            <template #trigger>
              <NButton size="tiny" quaternary @click="emit('edit', item.id)">
                <template #icon><NIcon><CreateOutline /></NIcon></template>
              </NButton>
            </template>
            编辑
          </NTooltip>
          <NTooltip v-if="canCreate && depth < 2">
            <template #trigger>
              <NButton size="tiny" quaternary @click="emit('addChild', item.id)">
                <template #icon><NIcon><AddOutline /></NIcon></template>
              </NButton>
            </template>
            添加子项
          </NTooltip>
          <NTooltip v-if="canDelete">
            <template #trigger>
              <NButton size="tiny" quaternary type="error" @click="emit('remove', item)">
                <template #icon><NIcon><TrashOutline /></NIcon></template>
              </NButton>
            </template>
            删除
          </NTooltip>
        </NSpace>
      </div>
    </div>
    <ul
      class="menu-sortable mt-2 ml-5 min-h-1 space-y-2 border-l-2 border-dashed border-slate-200 pl-3"
    >
      <CmsMenuSortableNode
        v-for="child in item.children || []"
        :key="child.id"
        :item="child"
        :depth="depth + 1"
        :can-update="canUpdate"
        :can-create="canCreate"
        :can-delete="canDelete"
        @edit="emit('edit', $event)"
        @add-child="emit('addChild', $event)"
        @remove="emit('remove', $event)"
      />
    </ul>
  </li>
</template>
