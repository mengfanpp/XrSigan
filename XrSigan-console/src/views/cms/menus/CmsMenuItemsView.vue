<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { NButton, NCard, NEmpty, NIcon, NSpin, useDialog, useMessage } from 'naive-ui'
import {
  AddOutline,
  ArrowBackOutline,
  SaveOutline,
} from '@vicons/ionicons5'
import Sortable from 'sortablejs'
import {
  deleteCmsMenuItem,
  fetchCmsMenuItems,
  reorderCmsMenuItems,
  type CmsMenu,
  type CmsMenuItemNode,
  type CmsMenuReorderEntry,
} from '@/api/cmsMenus'
import CmsMenuSortableNode from './CmsMenuSortableNode.vue'
import { useAppStore } from '@/stores/app'

const route = useRoute()
const router = useRouter()
const app = useAppStore()
const message = useMessage()
const dialog = useDialog()

const canCreate = computed(() => app.canPerm('cms-menus', 'create'))
const canUpdate = computed(() => app.canPerm('cms-menus', 'update'))
const canDelete = computed(() => app.canPerm('cms-menus', 'delete'))
const loading = ref(false)
const saving = ref(false)
const dirty = ref(false)
const menu = ref<CmsMenu | null>(null)
const tree = ref<CmsMenuItemNode[]>([])
const rootEl = ref<HTMLElement | null>(null)

const menuId = computed(() => (typeof route.params.menuId === 'string' ? route.params.menuId : ''))

const sortables: Sortable[] = []

function destroySortables() {
  while (sortables.length) {
    sortables.pop()?.destroy()
  }
}

function initSortables() {
  destroySortables()
  if (!rootEl.value || !canUpdate.value) return
  const lists = [
    rootEl.value,
    ...Array.from(rootEl.value.querySelectorAll<HTMLElement>('ul.menu-sortable')),
  ]
  lists.forEach((el) => {
    const instance = Sortable.create(el, {
      group: 'menu-nested',
      animation: 150,
      handle: '.drag-handle',
      fallbackOnBody: true,
      swapThreshold: 0.65,
      invertSwap: true,
      emptyInsertThreshold: 8,
      onEnd: () => {
        dirty.value = true
      },
    })
    sortables.push(instance)
  })
}

function serializeList(ul: HTMLElement, parentId: string | null): CmsMenuReorderEntry[] {
  const result: CmsMenuReorderEntry[] = []
  ul.querySelectorAll(':scope > li.menu-sortable-item').forEach((li, index) => {
    const id = li.getAttribute('data-id')
    if (!id) return
    result.push({ id, parentId, sortOrder: index })
    const nested = li.querySelector(':scope > ul.menu-sortable') as HTMLElement | null
    if (nested) {
      result.push(...serializeList(nested, id))
    }
  })
  return result
}

async function load() {
  if (!menuId.value) return
  loading.value = true
  dirty.value = false
  try {
    const data = await fetchCmsMenuItems(menuId.value)
    menu.value = data.menu
    tree.value = data.tree || []
    await nextTick()
    initSortables()
  } catch (e) {
    message.error(e instanceof Error ? e.message : '加载失败')
  } finally {
    loading.value = false
  }
}

async function saveOrder() {
  if (!menuId.value || !rootEl.value || !dirty.value) return
  saving.value = true
  try {
    const items = serializeList(rootEl.value, null)
    await reorderCmsMenuItems(menuId.value, items)
    message.success('排序已保存')
    dirty.value = false
    await load()
  } catch (e) {
    message.error(e instanceof Error ? e.message : '保存排序失败')
  } finally {
    saving.value = false
  }
}

function confirmDelete(row: CmsMenuItemNode) {
  dialog.warning({
    title: '删除菜单项',
    content: `确定删除「${row.title}」及其子项吗？`,
    positiveText: '删除',
    negativeText: '取消',
    onPositiveClick: async () => {
      try {
        await deleteCmsMenuItem(row.id)
        message.success('已删除')
        await load()
      } catch (e) {
        message.error(e instanceof Error ? e.message : '删除失败')
      }
    },
  })
}

function onEdit(id: string) {
  void router.push({
    name: 'cms-menus-item-edit',
    params: { menuId: menuId.value, itemId: id },
  })
}

function onAddChild(parentId: string) {
  void router.push({
    name: 'cms-menus-item-create',
    params: { menuId: menuId.value },
    query: { parentId },
  })
}

watch(menuId, () => void load(), { immediate: true })

onBeforeUnmount(() => destroySortables())
</script>

<template>
  <div class="mx-auto w-full max-w-6xl space-y-5">
    <div class="flex flex-wrap items-center justify-between gap-3">
      <div class="flex items-center gap-3">
        <NButton quaternary @click="router.push({ name: 'cms-menus' })">
          <template #icon><NIcon><ArrowBackOutline /></NIcon></template>
          返回菜单列表
        </NButton>
        <span v-if="menu" class="text-sm text-slate-500">{{ menu.name }}（{{ menu.code }}）</span>
      </div>
      <div class="flex flex-wrap items-center gap-2">
        <NButton v-if="canUpdate" type="primary" :disabled="!dirty" :loading="saving" @click="saveOrder">
          <template #icon><NIcon><SaveOutline /></NIcon></template>
          保存排序
        </NButton>
        <NButton
          v-if="canCreate"
          type="primary"
          secondary
          @click="router.push({ name: 'cms-menus-item-create', params: { menuId } })"
        >
          <template #icon><NIcon><AddOutline /></NIcon></template>
          新建顶级菜单项
        </NButton>
      </div>
    </div>
    <p class="text-sm text-slate-500">
      拖拽左侧把手调整顺序与层级（最多三级），完成后点击「保存排序」。编辑表单中仍可改排序数值。
    </p>

    <NCard size="small">
      <NSpin :show="loading">
        <NEmpty v-if="!loading && !tree.length" description="暂无菜单项" class="py-12" />
        <div v-else-if="tree.length" class="rounded-lg border border-slate-200 bg-slate-50 p-4">
          <ul ref="rootEl" class="menu-sortable space-y-2">
            <CmsMenuSortableNode
              v-for="item in tree"
              :key="item.id"
              :item="item"
              :depth="0"
              :can-update="canUpdate"
              :can-create="canCreate"
              :can-delete="canDelete"
              @edit="onEdit"
              @add-child="onAddChild"
              @remove="confirmDelete"
            />
          </ul>
        </div>
      </NSpin>
    </NCard>
  </div>
</template>
