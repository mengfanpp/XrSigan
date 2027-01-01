<template>
  <view class="page">
    <view v-if="loading" class="card card-list"><xr-state type="loading" :rows="4" /></view>
    <xr-state v-else-if="error" type="error" title="无法打开资讯" :desc="error" action="重新加载" @action="load" />
    <view v-else-if="item" class="card article">
      <view class="article-title">{{ item.title }}</view>
      <view class="article-meta">
        <text class="tag">{{ item.categoryLabel }}</text>
        <text v-if="item.author" class="meta-text">{{ item.author }}</text>
        <text v-if="item.publishedAt" class="meta-text">{{ formatDate(item.publishedAt) }}</text>
      </view>
      <image v-if="item.coverImageUrl" class="cover" :src="mediaUrl(item.coverImageUrl)" mode="widthFix" />
      <view class="article-divider" />
      <rich-text v-if="content" class="article-body" :nodes="content" user-select />
      <xr-state v-else compact title="暂无内容" />
    </view>
  </view>
</template>

<script setup>
import { computed, ref } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { requireCms } from '@/composables/useCmsGuard'
import { fetchArticle } from '@/api/cms'
import { API_BASE_URL } from '@/utils/config'
import { formatDate } from '@/utils/format'
import { mediaUrl } from '@/utils/media'
import { decodeParam } from '@/utils/nav'
import { sanitizeHtml } from '@/utils/rich-text'

const item = ref(null)
const loading = ref(true)
const error = ref('')
let slug = ''

const content = computed(() => (item.value ? sanitizeHtml(item.value.content, API_BASE_URL).trim() : ''))

async function load() {
  loading.value = true
  error.value = ''
  try {
    if (!slug) throw new Error('缺少文章参数')
    item.value = await fetchArticle(slug)
    if (item.value && item.value.title) uni.setNavigationBarTitle({ title: item.value.title })
  } catch (e) {
    error.value = e.message
  } finally {
    loading.value = false
  }
}

onLoad(async (query = {}) => {
  if (!(await requireCms())) return
  slug = decodeParam(query.slug)
  load()
})
</script>

<style scoped>
.article {
  padding: 44rpx 36rpx;
}
.article-title {
  font-size: 42rpx;
  font-weight: 600;
  line-height: 1.4;
}
.article-meta {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  margin-top: 18rpx;
}
.meta-text {
  margin-left: 16rpx;
  font-size: 24rpx;
  color: #8a94a6;
}
.cover {
  width: 100%;
  margin-top: 28rpx;
  border-radius: 16rpx;
}
.article-divider {
  height: 1px;
  margin: 32rpx 0;
  background: #eef1f5;
}
.article-body {
  display: block;
  font-size: 30rpx;
  line-height: 1.8;
  color: #475569;
  word-break: break-word;
}
</style>
