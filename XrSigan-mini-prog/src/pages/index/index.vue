<template>
  <view class="page-flush">
    <view class="hero home-hero">
      <view class="hero-orb hero-orb-a" />
      <view class="hero-orb hero-orb-b" />
      <view class="hero-inner">
        <xr-nav>
          <view class="brand">
            <xr-icon name="cube" size="40" color="#ffffff" />
            <text class="brand-name ellipsis">{{ app.appName }}</text>
          </view>
        </xr-nav>
        <view class="welcome">
          <view class="welcome-title ellipsis">
            {{ hello }}{{ user.isLoggedIn && user.displayName ? '，' + user.displayName : '' }}
          </view>
          <view class="welcome-date">{{ today }}</view>
        </view>
      </view>
    </view>

    <view class="hero-overlap">
      <view v-if="bootError" class="section">
        <view class="card">
          <xr-state type="error" compact :title="bootError" action="重新加载" @action="reloadHome" />
        </view>
      </view>

      <view class="section">
        <view class="card">
          <view v-if="!user.isLoggedIn" class="account">
            <xr-icon-tile name="user" :size="88" />
            <view class="account-body">
              <view class="account-name">欢迎使用</view>
              <view class="account-sub">登录后查看个人资料和更多功能</view>
            </view>
            <view class="btn-small" hover-class="pressed" @click="goLogin()">登录</view>
          </view>
          <xr-state
            v-else-if="userError && !user.ready && userError !== bootError"
            type="error"
            compact
            :title="userError"
            action="重新加载"
            @action="loadUser"
          />
          <view v-else class="account" hover-class="pressed" @click="go(ROUTES.profile)">
            <view class="account-avatar">{{ user.initialChar }}</view>
            <view class="account-body">
              <view class="account-row">
                <text class="account-name ellipsis">{{ user.displayName }}</text>
                <text v-if="user.roles.length" class="tag account-tag">{{ user.roles[0] }}</text>
              </view>
              <view class="account-sub ellipsis">{{ accountSub }}</view>
            </view>
            <xr-icon name="right" size="32" color="#b6bfcd" stroke="2" />
          </view>
        </view>
      </view>

      <view v-if="app.cmsEnabled" class="section">
        <swiper v-if="banners.length" class="banner" circular autoplay indicator-dots indicator-color="rgba(255,255,255,.45)" indicator-active-color="#ffffff">
          <swiper-item v-for="b in banners" :key="b.id" @click="openCmsLink(b.linkUrl)">
            <image class="banner-img" :src="mediaUrl(b.imageUrl)" mode="aspectFill" />
            <view v-if="b.title" class="banner-title ellipsis">{{ b.title }}</view>
          </swiper-item>
        </swiper>
        <view v-if="site && site.slogan" class="card slogan">
          <view class="slogan-name">{{ site.siteName }}</view>
          <view class="slogan-text">{{ site.slogan }}</view>
        </view>
      </view>

      <view class="section">
        <view class="card">
          <view class="card-head"><text class="card-title">常用功能</text></view>
          <view class="grid">
            <view v-for="item in shortcuts" :key="item.title" class="grid-item" hover-class="pressed" @click="open(item)">
              <xr-icon-tile :name="item.icon" :tone="item.tone" :size="92" />
              <text class="grid-text">{{ item.title }}</text>
            </view>
          </view>
        </view>
      </view>

      <view v-if="app.cmsEnabled" class="section">
        <view class="card card-list terms-card">
          <view class="card-head terms-head">
            <text class="card-title">最新资讯</text>
            <view class="card-more" hover-class="pressed" @click="go(ROUTES.articles)">
              <text>全部</text>
              <xr-icon name="right" size="26" color="#8a94a6" stroke="2" />
            </view>
          </view>
          <xr-state v-if="cmsLoading && !articles.length" type="loading" :rows="2" />
          <xr-state v-else-if="cmsError" type="error" compact :title="cmsError" action="重试" @action="loadCms" />
          <xr-state v-else-if="!articles.length" compact icon="news" title="暂无资讯" />
          <template v-else>
            <view
              v-for="(a, i) in articles"
              :key="a.id"
              class="news"
              :class="{ 'news-last': i === articles.length - 1 }"
              hover-class="pressed"
              @click="openArticle(a)"
            >
              <view class="news-body">
                <view class="news-title">{{ a.title }}</view>
                <view class="news-meta">{{ a.categoryLabel }} · {{ formatDate(a.publishedAt) }}</view>
              </view>
              <xr-icon name="right" size="28" color="#b6bfcd" stroke="2" />
            </view>
          </template>
        </view>
      </view>

      <view class="section">
        <view class="card card-list terms-card">
          <view class="card-head terms-head">
            <text class="card-title">条款与规则</text>
            <view v-if="terms.length" class="card-more" hover-class="pressed" @click="go(ROUTES.terms)">
              <text>全部</text>
              <xr-icon name="right" size="26" color="#8a94a6" stroke="2" />
            </view>
          </view>
          <xr-state v-if="termsLoading && !terms.length" type="loading" :rows="2" />
          <xr-state v-else-if="termsError" type="error" compact :title="termsError" action="重试" @action="loadTerms" />
          <xr-state v-else-if="!terms.length" compact title="暂无条款与规则" />
          <template v-else>
            <xr-cell
              v-for="(t, i) in topTerms"
              :key="t.id"
              :icon="termsIcon(t, i).icon"
              :tone="termsIcon(t, i).tone"
              :title="t.title"
              :desc="t.updatedAt ? '更新于 ' + formatDate(t.updatedAt) : ''"
              arrow
              :last="i === topTerms.length - 1"
              @click="openTerms(t)"
            />
          </template>
        </view>
      </view>
    </view>
  </view>
</template>

<script setup>
import { computed, ref } from 'vue'
import { onPullDownRefresh, onShow } from '@dcloudio/uni-app'
import { fetchCmsBanners, fetchCmsSite, fetchLatestArticles } from '@/api/cms'
import { fetchTermsList } from '@/api/terms'
import { useAppStore } from '@/store/app'
import { PERMISSIONS, useUserStore } from '@/store/user'
import { openArticle, openCmsLink, openCmsPage } from '@/utils/cms'
import { formatDate, greeting, todayText } from '@/utils/format'
import { mediaUrl } from '@/utils/media'
import { ROUTES, go, goLogin } from '@/utils/nav'
import { isHandledError } from '@/utils/request'
import { openTerms, termsIcon } from '@/utils/terms'

const app = useAppStore()
const user = useUserStore()

const hello = ref(greeting())
const today = ref(todayText())
const bootError = ref('')
const userError = ref('')
const terms = ref([])
const termsLoading = ref(true)
const termsError = ref('')
const site = ref(null)
const banners = ref([])
const articles = ref([])
const cmsLoading = ref(false)
const cmsError = ref('')

const topTerms = computed(() => terms.value.slice(0, 3))
const accountSub = computed(() => {
  const u = user.user || {}
  return [user.organization, u.position].filter(Boolean).join(' · ') || u.email || u.username || ''
})

const shortcuts = computed(() => {
  const list = [{ title: '个人信息', icon: 'id', tone: 'blue', url: ROUTES.profile, auth: true }]
  // 未登录时也展示入口，点击后先登录
  if (!user.ready || user.can(PERMISSIONS.profilePassword)) {
    list.push({ title: '修改密码', icon: 'key', tone: 'orange', url: ROUTES.changePassword, auth: true })
  }
  if (app.cmsEnabled) {
    list.push({ title: '资讯', icon: 'news', tone: 'cyan', url: ROUTES.articles })
    list.push({ title: '常见问题', icon: 'help', tone: 'orange', action: () => go(ROUTES.faq) })
    list.push({ title: '关于我们', icon: 'building', tone: 'blue', action: () => openCmsPage('about') })
    list.push({ title: '联系我们', icon: 'info', tone: 'green', action: () => openCmsPage('contact') })
  }
  list.push({ title: '条款规则', icon: 'file', tone: 'green', url: ROUTES.terms })
  list.push({ title: '关于', icon: 'info', tone: 'purple', url: ROUTES.about })
  return list
})

function open(item) {
  if (item.action) {
    item.action()
    return
  }
  if (item.auth && !user.isLoggedIn) goLogin(item.url)
  else go(item.url)
}

async function loadUser() {
  userError.value = ''
  try {
    await user.load()
  } catch (e) {
    if (!isHandledError(e)) userError.value = e.message
  }
}

async function loadCms() {
  if (!app.cmsEnabled) {
    site.value = null
    banners.value = []
    articles.value = []
    cmsError.value = ''
    return
  }
  cmsLoading.value = true
  cmsError.value = ''
  const [siteResult, bannerResult, articleResult] = await Promise.allSettled([
    fetchCmsSite(),
    fetchCmsBanners(),
    fetchLatestArticles(5),
  ])
  site.value = siteResult.status === 'fulfilled' ? siteResult.value : null
  banners.value = bannerResult.status === 'fulfilled' ? bannerResult.value || [] : []
  if (articleResult.status === 'fulfilled') {
    articles.value = articleResult.value || []
  } else {
    cmsError.value = articleResult.reason && articleResult.reason.message
      ? articleResult.reason.message
      : '加载失败'
  }
  cmsLoading.value = false
}

async function loadTerms() {
  termsLoading.value = true
  termsError.value = ''
  try {
    terms.value = (await fetchTermsList()) || []
  } catch (e) {
    termsError.value = e.message
  } finally {
    termsLoading.value = false
  }
}

async function loadHome() {
  hello.value = greeting()
  today.value = todayText()
  const branding = app.loadBranding().then(
    () => {
      bootError.value = ''
    },
    (e) => {
      if (!isHandledError(e)) bootError.value = e.message
    },
  )
  await Promise.all([loadUser(), loadTerms(), branding])
  await loadCms()
}

async function reloadHome() {
  await loadHome()
}

onShow(() => {
  loadHome()
})

onPullDownRefresh(async () => {
  await loadHome()
  uni.stopPullDownRefresh()
})
</script>

<style scoped>
.home-hero {
  padding-bottom: 136rpx;
  border-radius: 0 0 48rpx 48rpx;
}
.brand {
  display: flex;
  align-items: center;
  min-width: 0;
}
.brand-name {
  margin-left: 14rpx;
  font-size: 32rpx;
  font-weight: 600;
  letter-spacing: 1rpx;
}
.welcome {
  padding: 40rpx 40rpx 0;
}
.welcome-title {
  font-size: 48rpx;
  font-weight: 600;
}
.welcome-date {
  margin-top: 10rpx;
  font-size: 26rpx;
  opacity: 0.8;
}
.account {
  display: flex;
  align-items: center;
}
.account-avatar {
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  width: 88rpx;
  height: 88rpx;
  border-radius: 50%;
  font-size: 38rpx;
  font-weight: 600;
  color: #ffffff;
  background: linear-gradient(135deg, #2563eb, #60a5fa);
}
.account-body {
  flex: 1;
  min-width: 0;
  margin: 0 24rpx;
}
.account-row {
  display: flex;
  align-items: center;
}
.account-name {
  font-size: 32rpx;
  font-weight: 600;
}
.account-tag {
  flex-shrink: 0;
  margin-left: 14rpx;
}
.account-sub {
  margin-top: 6rpx;
  font-size: 25rpx;
  color: #8a94a6;
}
.grid {
  display: flex;
  flex-wrap: wrap;
}
.grid-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  width: 25%;
  padding: 8rpx 0;
}
.grid-text {
  margin-top: 16rpx;
  font-size: 25rpx;
  color: #334155;
}
.banner {
  height: 280rpx;
  margin-bottom: 24rpx;
  overflow: hidden;
  border-radius: 28rpx;
}
.banner swiper-item {
  position: relative;
}
.banner-img {
  width: 100%;
  height: 280rpx;
}
.banner-title {
  position: absolute;
  right: 0;
  bottom: 0;
  left: 0;
  padding: 36rpx 28rpx 20rpx;
  font-size: 28rpx;
  color: #ffffff;
  background: linear-gradient(transparent, rgba(15, 23, 42, 0.55));
}
.slogan-name {
  font-size: 30rpx;
  font-weight: 600;
}
.slogan-text {
  margin-top: 8rpx;
  font-size: 26rpx;
  color: #64748b;
}
.news {
  display: flex;
  align-items: center;
  padding: 22rpx 0;
  border-bottom: 1px solid #f0f2f6;
}
.news-last {
  border-bottom: none;
}
.news-body {
  flex: 1;
  min-width: 0;
  margin-right: 12rpx;
}
.news-title {
  font-size: 30rpx;
  color: #1e293b;
}
.news-meta {
  margin-top: 6rpx;
  font-size: 24rpx;
  color: #8a94a6;
}
.terms-card {
  padding-top: 32rpx;
}
.terms-head {
  margin-bottom: 8rpx;
}
</style>
