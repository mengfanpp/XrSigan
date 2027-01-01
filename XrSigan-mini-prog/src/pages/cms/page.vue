<template>
  <view class="page">
    <view v-if="loading" class="card card-list"><xr-state type="loading" :rows="4" /></view>
    <xr-state v-else-if="error" type="error" title="无法打开页面" :desc="error" action="重新加载" @action="load" />
    <template v-else-if="item">
      <view class="card article">
        <view class="article-title">{{ item.title }}</view>
        <view v-if="item.updatedAt" class="article-meta">更新于 {{ formatDate(item.updatedAt) }}</view>
        <view class="article-divider" />
        <rich-text v-if="content" class="article-body" :nodes="content" user-select />
        <xr-state v-else compact title="暂无内容" />
      </view>
      <xr-state
        v-if="slug === 'contact' && siteError"
        class="contact"
        type="error"
        compact
        :title="siteError"
        action="重试"
        @action="loadSite"
      />
      <view v-else-if="slug === 'contact' && contactRows.length" class="card card-list contact">
        <xr-cell
          v-for="(row, i) in contactRows"
          :key="row.title"
          :title="row.title"
          :value="row.value"
          strong
          :last="i === contactRows.length - 1"
        />
      </view>
    </template>
  </view>
</template>

<script setup>
import { computed, ref } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { requireCms } from '@/composables/useCmsGuard'
import { fetchCmsPage, fetchCmsSite } from '@/api/cms'
import { API_BASE_URL } from '@/utils/config'
import { formatDate } from '@/utils/format'
import { decodeParam } from '@/utils/nav'
import { sanitizeHtml, stripLeadingTitle } from '@/utils/rich-text'

const item = ref(null)
const site = ref(null)
const loading = ref(true)
const error = ref('')
const siteError = ref('')
let slug = ''

const content = computed(() =>
  item.value ? sanitizeHtml(stripLeadingTitle(item.value.content, item.value.title), API_BASE_URL).trim() : '',
)
const contactRows = computed(() => {
  const data = site.value || {}
  return [
    { title: '电话', value: data.contactPhone },
    { title: '邮箱', value: data.contactEmail },
    { title: '地址', value: data.contactAddress },
    { title: '微信', value: data.contactWechat },
  ].filter((row) => row.value)
})

async function loadSite() {
  siteError.value = ''
  try {
    site.value = await fetchCmsSite()
  } catch (e) {
    site.value = null
    siteError.value = e.message
  }
}

async function load() {
  loading.value = true
  error.value = ''
  siteError.value = ''
  try {
    if (!slug) throw new Error('缺少页面参数')
    item.value = await fetchCmsPage(slug)
    if (item.value && item.value.title) uni.setNavigationBarTitle({ title: item.value.title })
    if (slug === 'contact') await loadSite()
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
  margin-top: 16rpx;
  font-size: 24rpx;
  color: #8a94a6;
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
.contact {
  margin-top: 24rpx;
}
</style>
