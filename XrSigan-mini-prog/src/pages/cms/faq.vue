<template>
  <view class="page">
    <view v-if="loading && !items.length" class="card card-list"><xr-state type="loading" /></view>
    <xr-state v-else-if="error" type="error" title="加载失败" :desc="error" action="重新加载" @action="load" />
    <xr-state v-else-if="!items.length" icon="help" title="暂无常见问题" />
    <view v-else>
      <view v-for="item in items" :key="item.id" class="card faq" @click="toggle(item.id)">
        <view class="faq-head">
          <view class="faq-q">{{ item.question }}</view>
          <xr-icon :name="openId === item.id ? 'down' : 'right'" size="28" color="#94a3b8" stroke="2" />
        </view>
        <rich-text v-if="openId === item.id" class="faq-a" :nodes="answerOf(item)" />
      </view>
    </view>
  </view>
</template>

<script setup>
import { ref } from 'vue'
import { onLoad, onPullDownRefresh } from '@dcloudio/uni-app'
import { requireCms } from '@/composables/useCmsGuard'
import { fetchFaqs } from '@/api/cms'
import { API_BASE_URL } from '@/utils/config'
import { sanitizeHtml } from '@/utils/rich-text'

const items = ref([])
const loading = ref(true)
const error = ref('')
const openId = ref('')

function answerOf(item) {
  return sanitizeHtml(item.answer, API_BASE_URL)
}

function toggle(id) {
  openId.value = openId.value === id ? '' : id
}

async function load() {
  loading.value = true
  error.value = ''
  try {
    items.value = (await fetchFaqs()) || []
    if (items.value.length && !openId.value) openId.value = items.value[0].id
  } catch (e) {
    error.value = e.message
  } finally {
    loading.value = false
  }
}

let cmsReady = false

onLoad(async () => {
  cmsReady = await requireCms()
  if (cmsReady) load()
})
onPullDownRefresh(async () => {
  if (cmsReady) await load()
  uni.stopPullDownRefresh()
})
</script>

<style scoped>
.faq {
  padding: 28rpx 32rpx;
}
.faq + .faq {
  margin-top: 20rpx;
}
.faq-head {
  display: flex;
  align-items: flex-start;
}
.faq-q {
  flex: 1;
  min-width: 0;
  margin-right: 16rpx;
  font-size: 30rpx;
  font-weight: 600;
  line-height: 1.45;
}
.faq-a {
  display: block;
  margin-top: 18rpx;
  font-size: 28rpx;
  line-height: 1.7;
  color: #475569;
}
</style>
