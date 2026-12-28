<script setup lang="ts">
import { h, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import {
  NCard,
  NDataTable,
  NSpace,
  useMessage,
  type DataTableColumns,
} from 'naive-ui'
import { ListOutline } from '@vicons/ionicons5'
import { fetchCmsMenus, type CmsMenu } from '@/api/cmsMenus'
import { tableActionIcon } from '@/utils/tableActionIcon'

const router = useRouter()
const message = useMessage()
const loading = ref(false)
const rows = ref<CmsMenu[]>([])

async function load() {
  loading.value = true
  try {
    rows.value = (await fetchCmsMenus()) || []
  } catch (e) {
    message.error(e instanceof Error ? e.message : '加载失败')
  } finally {
    loading.value = false
  }
}

const columns: DataTableColumns<CmsMenu> = [
  { title: '名称', key: 'name', ellipsis: { tooltip: true } },
  { title: '编码', key: 'code', width: 120 },
  {
    title: '说明',
    key: 'description',
    ellipsis: { tooltip: true },
    render: (row) => row.description || '—',
  },
  {
    title: '操作',
    key: 'actions',
    width: 100,
    render: (row) =>
      h(NSpace, { size: 2 }, {
        default: () => [
          tableActionIcon({
            title: '管理菜单项',
            icon: ListOutline,
            onClick: () => router.push({ name: 'cms-menus-items', params: { menuId: row.id } }),
          }),
        ],
      }),
  },
]

onMounted(() => void load())
</script>

<template>
  <div class="mx-auto w-full max-w-6xl space-y-5">
    <p class="text-sm text-slate-500">管理官网顶部与页脚导航（菜单本身由系统预置，请维护其中的菜单项）。</p>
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
</template>
