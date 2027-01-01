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
      <view v-if="slug === 'contact' && site" class="card card-list contact">
        <xr-cell v-if="site.contactPhone" title="电话" :value="site.contactPhone" strong />
        <xr-cell v-if="site.contactEmail" title="邮箱" :value="site.contactEmail" strong />
        <xr-cell v-if="site.contactAddress" title="地址" :value="site.contactAddress" strong />
        <xr-cell v-if="site.contactWechat" title="微信" :value="site.contactWechat" strong last />
      </view>
    </template>
  </view>
</template>

<script setup>
import { computed, ref } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { fetchCmsPage, fetchCmsSite } from '@/api/cms'
import { API_BASE_URL } from '@/utils/config'
import { formatDate } from '@/utils/format'
import { decodeParam } from '@/utils/nav'
import { sanitizeHtml, stripLeadingTitle } from '@/utils/rich-text'

const item = ref(null)
const site = ref(null)
const loading = ref(true)
const error = ref('')
let slug = ''

const content = computed(() =>
  item.value ? sanitizeHtml(stripLeadingTitle(item.value.content, item.value.title), API_BASE_URL).trim() : '',
)

async function load() {
  loading.value = true
  error.value = ''
  try {
    if (!slug) throw new Error('缺少页面参数')
    item.value = await fetchCmsPage(slug)
    if (item.value && item.value.title) uni.setNavigationBarTitle({ title: item.value.title })
    if (slug === 'contact') site.value = await fetchCmsSite()
  } catch (e) {
    error.value = e.message
  } finally {
    loading.value = false
  }
}

onLoad((query = {}) => {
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
