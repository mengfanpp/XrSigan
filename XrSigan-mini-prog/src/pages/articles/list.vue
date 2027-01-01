<template>
  <view class="page">
    <view class="tabs">
      <view
        v-for="c in ARTICLE_CATEGORIES"
        :key="c.value"
        class="tab"
        :class="{ 'tab-on': category === c.value }"
        @click="switchCategory(c.value)"
      >
        {{ c.label }}
      </view>
    </view>

    <view v-if="loading && !items.length" class="card card-list"><xr-state type="loading" /></view>
    <xr-state v-else-if="error && !items.length" type="error" title="加载失败" :desc="error" action="重新加载" @action="reload" />
    <xr-state v-else-if="!items.length" icon="news" title="暂无资讯" />
    <view v-else>
      <view v-for="item in items" :key="item.id" class="card article" hover-class="pressed" @click="openArticle(item)">
        <image v-if="item.coverImageUrl" class="cover" :src="mediaUrl(item.coverImageUrl)" mode="aspectFill" />
        <view class="body">
          <view class="meta">
            <text class="tag">{{ item.categoryLabel }}</text>
            <text class="date">{{ formatDate(item.publishedAt) }}</text>
          </view>
          <view class="title">{{ item.title }}</view>
          <view v-if="item.summary" class="summary">{{ item.summary }}</view>
        </view>
      </view>
      <view class="more" hover-class="pressed" @click="retryMore">
        {{ moreText }}
      </view>
    </view>
  </view>
</template>

<script setup>
import { computed, ref } from 'vue'
import { onLoad, onPullDownRefresh, onReachBottom } from '@dcloudio/uni-app'
import { requireCms } from '@/composables/useCmsGuard'
import { fetchArticles } from '@/api/cms'
import { ARTICLE_CATEGORIES, openArticle } from '@/utils/cms'
import { formatDate } from '@/utils/format'
import { mediaUrl } from '@/utils/media'

const category = ref('')
const items = ref([])
const page = ref(0)
const hasMore = ref(false)
const loading = ref(false)
const error = ref('')
let loadSeq = 0
let cmsReady = false

const moreText = computed(() => {
  if (error.value && items.value.length) return error.value + '，点击重试'
  if (hasMore.value) return loading.value ? '加载中…' : '上拉加载更多'
  return '没有更多了'
})

async function load(reset) {
  if (loading.value && !reset) return
  const seq = ++loadSeq
  loading.value = true
  error.value = ''
  const next = reset ? 0 : page.value
  try {
    const data = await fetchArticles({ category: category.value, page: next, size: 10 })
    if (seq !== loadSeq) return
    const list = (data && data.items) || []
    items.value = reset ? list : items.value.concat(list)
    page.value = next + 1
    hasMore.value = !!(data && data.hasMore)
  } catch (e) {
    if (seq !== loadSeq) return
    error.value = e.message
  } finally {
    if (seq === loadSeq) loading.value = false
  }
}

function reload() {
  return load(true)
}

function retryMore() {
  if (error.value && items.value.length) load(false)
}

function switchCategory(value) {
  if (category.value === value) return
  category.value = value
  items.value = []
  load(true)
}

onLoad(async () => {
  cmsReady = await requireCms()
  if (cmsReady) load(true)
})
onPullDownRefresh(async () => {
  if (cmsReady) await load(true)
  uni.stopPullDownRefresh()
})
onReachBottom(() => {
  if (cmsReady && hasMore.value && !error.value) load(false)
})
</script>

<style scoped>
.tabs {
  display: flex;
  margin-bottom: 24rpx;
  padding: 8rpx;
  border-radius: 20rpx;
  background: #ffffff;
}
.tab {
  flex: 1;
  height: 64rpx;
  border-radius: 16rpx;
  line-height: 64rpx;
  text-align: center;
  font-size: 26rpx;
  color: #64748b;
}
.tab-on {
  color: #2563eb;
  font-weight: 600;
  background: #eaf1ff;
}
.article {
  display: flex;
  padding: 24rpx;
}
.article + .article {
  margin-top: 20rpx;
}
.cover {
  flex-shrink: 0;
  width: 168rpx;
  height: 126rpx;
  margin-right: 20rpx;
  border-radius: 16rpx;
  background: #eaf1ff;
}
.body {
  flex: 1;
  min-width: 0;
}
.meta {
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.date {
  font-size: 22rpx;
  color: #8a94a6;
}
.title {
  margin-top: 10rpx;
  font-size: 30rpx;
  font-weight: 600;
  line-height: 1.4;
}
.summary {
  margin-top: 8rpx;
  overflow: hidden;
  font-size: 24rpx;
  color: #64748b;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
}
.more {
  padding: 28rpx 0 8rpx;
  text-align: center;
  font-size: 24rpx;
  color: #8a94a6;
}
</style>
