<script setup lang="ts">
import { onMounted, reactive, ref, watch } from 'vue'
import {
  NButton,
  NCard,
  NDataTable,
  NIcon,
  NInput,
  NSelect,
  NSpace,
  useMessage,
  type DataTableColumns,
} from 'naive-ui'
import { RefreshOutline, SearchOutline } from '@vicons/ionicons5'
import {
  fetchCities,
  fetchDistricts,
  fetchProvinces,
  type AdminRegion,
} from '@/api/regions'

const message = useMessage()
const loading = ref(false)
const provinces = ref<AdminRegion[]>([])
const cities = ref<AdminRegion[]>([])
const rows = ref<AdminRegion[]>([])
const total = ref(0)

const query = reactive({
  provinceCode: null as string | null,
  cityCode: null as string | null,
  keyword: '',
  page: 1,
  size: 10,
})

const columns: DataTableColumns<AdminRegion> = [
  { title: '区划代码', key: 'code', width: 140 },
  { title: '名称', key: 'name' },
]

async function loadProvinces() {
  provinces.value = await fetchProvinces()
}

async function loadCities() {
  cities.value = []
  query.cityCode = null
  rows.value = []
  total.value = 0
  if (!query.provinceCode) return
  cities.value = await fetchCities(query.provinceCode)
}

async function loadDistricts() {
  if (!query.cityCode) {
    rows.value = []
    total.value = 0
    return
  }
  loading.value = true
  try {
    const page = await fetchDistricts({
      cityCode: query.cityCode,
      keyword: query.keyword || undefined,
      page: query.page - 1,
      size: query.size,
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
  void loadDistricts()
}

function onReset() {
  query.provinceCode = null
  query.cityCode = null
  query.keyword = ''
  query.page = 1
  cities.value = []
  rows.value = []
  total.value = 0
}

watch(
  () => query.provinceCode,
  () => {
    void loadCities().catch((e) =>
      message.error(e instanceof Error ? e.message : '加载城市失败'),
    )
  },
)

watch(
  () => query.cityCode,
  () => {
    query.page = 1
    void loadDistricts()
  },
)

onMounted(async () => {
  try {
    await loadProvinces()
  } catch (e) {
    message.error(e instanceof Error ? e.message : '加载省份失败')
  }
})
</script>

<template>
  <div class="mx-auto w-full max-w-6xl space-y-5">
    <div class="flex flex-wrap items-end justify-between gap-3 rounded-xl bg-white p-5 ring-1 ring-slate-200/80">
      <div class="flex min-w-0 flex-1 flex-wrap items-end gap-3">
        <div class="w-44">
          <div class="mb-1 text-xs text-slate-500">省份</div>
          <NSelect
            v-model:value="query.provinceCode"
            clearable
            filterable
            placeholder="选择省份"
            :options="provinces.map((p) => ({ label: p.name, value: p.code }))"
          />
        </div>
        <div class="w-44">
          <div class="mb-1 text-xs text-slate-500">城市</div>
          <NSelect
            v-model:value="query.cityCode"
            clearable
            filterable
            placeholder="选择城市"
            :disabled="!query.provinceCode"
            :options="cities.map((c) => ({ label: c.name, value: c.code }))"
          />
        </div>
        <div class="min-w-48 flex-1">
          <div class="mb-1 text-xs text-slate-500">区县名称</div>
          <NInput
            v-model:value="query.keyword"
            clearable
            placeholder="关键词"
            :disabled="!query.cityCode"
            @keyup.enter="onSearch"
          />
        </div>
      </div>
      <NSpace>
        <NButton type="primary" :disabled="!query.cityCode" @click="onSearch">
          <template #icon><NIcon><SearchOutline /></NIcon></template>
          搜索
        </NButton>
        <NButton @click="onReset">
          <template #icon><NIcon><RefreshOutline /></NIcon></template>
          重置
        </NButton>
      </NSpace>
    </div>

    <NCard size="small">
      <div v-if="!query.cityCode" class="py-10 text-center text-sm text-slate-400">
        请先选择省份和城市
      </div>
      <NDataTable
        v-else
        remote
        :loading="loading"
        :columns="columns"
        :data="rows"
        :bordered="false"
        size="small"
        :pagination="{
          page: query.page,
          pageSize: query.size,
          itemCount: total,
          showSizePicker: true,
          pageSizes: [10, 20, 50, 100],
          prefix: ({ itemCount }) => `共 ${itemCount} 条`,
          onUpdatePage: (p: number) => {
            query.page = p
            loadDistricts()
          },
          onUpdatePageSize: (s: number) => {
            query.size = s
            query.page = 1
            loadDistricts()
          },
        }"
      />
    </NCard>
  </div>
</template>
