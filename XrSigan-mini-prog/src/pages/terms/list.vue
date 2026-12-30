<template>
  <view class="page">
    <view v-if="loading && !list.length" class="card card-list"><xr-state type="loading" /></view>
    <xr-state v-else-if="error" type="error" title="加载失败" :desc="error" action="重新加载" @action="load" />
    <xr-state v-else-if="!list.length" icon="file" title="暂无条款与规则" />
    <view v-else class="card card-list">
      <xr-cell
        v-for="(t, i) in list"
        :key="t.id"
        :icon="termsIcon(t, i).icon"
        :tone="termsIcon(t, i).tone"
        :title="t.title"
        :desc="t.updatedAt ? '更新于 ' + formatDate(t.updatedAt) : ''"
        arrow
        :last="i === list.length - 1"
        @click="openTerms(t)"
      />
    </view>
  </view>
</template>

<script setup>
import { ref } from 'vue'
import { onLoad, onPullDownRefresh } from '@dcloudio/uni-app'
import { fetchTermsList } from '@/api/terms'
import { formatDate } from '@/utils/format'
import { openTerms, termsIcon } from '@/utils/terms'

const list = ref([])
const loading = ref(true)
const error = ref('')

async function load() {
  loading.value = true
  error.value = ''
  try {
    list.value = (await fetchTermsList()) || []
  } catch (e) {
    error.value = e.message
  } finally {
    loading.value = false
  }
}

onLoad(load)
onPullDownRefresh(async () => {
  await load()
  uni.stopPullDownRefresh()
})
</script>
