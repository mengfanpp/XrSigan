<template>
  <view class="page">
    <view v-if="loading" class="card card-list"><xr-state type="loading" :rows="4" /></view>
    <xr-state v-else-if="error" type="error" title="无法打开条款" :desc="error" action="重新加载" @action="load" />
    <view v-else-if="item" class="card article">
      <view class="article-title">{{ item.title }}</view>
      <view v-if="item.updatedAt" class="article-meta">
        <xr-icon name="calendar" size="26" color="#8a94a6" />
        <text class="article-date">更新于 {{ formatDate(item.updatedAt) }}</text>
      </view>
      <view class="article-divider" />
      <rich-text v-if="content" class="article-body" :nodes="content" user-select />
      <xr-state v-else compact title="暂无内容" />
    </view>
  </view>
</template>

<script setup>
import { computed, ref } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { fetchTerms, fetchTermsBySlug } from '@/api/terms'
import { API_BASE_URL } from '@/utils/config'
import { formatDate } from '@/utils/format'
import { decodeParam } from '@/utils/nav'
import { sanitizeHtml, stripLeadingTitle } from '@/utils/rich-text'

const item = ref(null)
const loading = ref(true)
const error = ref('')
let id = ''
let slug = ''

const content = computed(() =>
  item.value ? sanitizeHtml(stripLeadingTitle(item.value.content, item.value.title), API_BASE_URL).trim() : '',
)

async function load() {
  loading.value = true
  error.value = ''
  try {
    if (!id && !slug) throw new Error('缺少条款参数')
    item.value = id ? await fetchTerms(id) : await fetchTermsBySlug(slug)
  } catch (e) {
    error.value = e.message
  } finally {
    loading.value = false
  }
}

onLoad((query = {}) => {
  id = decodeParam(query.id)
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
  margin-top: 16rpx;
  font-size: 24rpx;
  color: #8a94a6;
}
.article-date {
  margin-left: 10rpx;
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
