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
            v-else-if="userError && !user.ready"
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
import { fetchTermsList } from '@/api/terms'
import { useAppStore } from '@/store/app'
import { PERMISSIONS, useUserStore } from '@/store/user'
import { formatDate, greeting, todayText } from '@/utils/format'
import { ROUTES, go, goLogin } from '@/utils/nav'
import { isHandledError } from '@/utils/request'
import { openTerms, termsIcon } from '@/utils/terms'

const app = useAppStore()
const user = useUserStore()

const hello = ref(greeting())
const today = ref(todayText())
const userError = ref('')
const terms = ref([])
const termsLoading = ref(true)
const termsError = ref('')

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
  list.push({ title: '条款规则', icon: 'file', tone: 'green', url: ROUTES.terms })
  list.push({ title: '关于', icon: 'info', tone: 'purple', url: ROUTES.about })
  return list
})

function open(item) {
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

onShow(() => {
  hello.value = greeting()
  today.value = todayText()
  loadUser()
  loadTerms()
})

onPullDownRefresh(async () => {
  await Promise.all([loadUser(), loadTerms(), app.loadBranding().catch(() => {})])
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
.terms-card {
  padding-top: 32rpx;
}
.terms-head {
  margin-bottom: 8rpx;
}
</style>
