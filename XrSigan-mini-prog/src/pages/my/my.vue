<template>
  <view class="page-flush">
    <view class="hero my-hero">
      <view class="hero-orb hero-orb-a" />
      <view class="hero-orb hero-orb-b" />
      <view class="hero-inner">
        <xr-nav><text class="nav-title">我的</text></xr-nav>
        <view v-if="user.isLoggedIn" class="profile" hover-class="pressed" @click="go(ROUTES.profile)">
          <view class="avatar">{{ user.initialChar }}</view>
          <view class="profile-body">
            <view class="profile-name ellipsis">{{ user.displayName }}</view>
            <view class="profile-sub ellipsis">@{{ (user.user && user.user.username) || '' }}</view>
            <view v-if="user.roles.length" class="profile-tags">
              <text v-for="r in user.roles.slice(0, 2)" :key="r" class="tag tag-light profile-tag">{{ r }}</text>
            </view>
          </view>
          <xr-icon name="right" size="36" color="#ffffff" stroke="2" />
        </view>
        <view v-else class="profile" hover-class="pressed" @click="goLogin()">
          <view class="avatar"><xr-icon name="user" size="60" color="#2563eb" /></view>
          <view class="profile-body">
            <view class="profile-name">点击登录</view>
            <view class="profile-sub">登录后管理你的账号</view>
          </view>
          <xr-icon name="right" size="36" color="#ffffff" stroke="2" />
        </view>
      </view>
    </view>

    <view class="hero-overlap">
      <view v-if="error" class="section">
        <view class="card"><xr-state type="error" compact :title="error" action="重新加载" @action="load" /></view>
      </view>

      <view v-if="user.isLoggedIn" class="section">
        <view class="card card-list">
          <xr-cell icon="id" title="个人信息" arrow :last="!canChangePassword" @click="go(ROUTES.profile)" />
          <xr-cell
            v-if="canChangePassword"
            icon="key"
            tone="orange"
            title="修改密码"
            arrow
            last
            @click="go(ROUTES.changePassword)"
          />
        </view>
      </view>

      <view class="section">
        <view class="card card-list">
          <xr-cell icon="file" tone="green" title="条款与规则" arrow @click="go(ROUTES.terms)" />
          <xr-cell icon="trash" tone="cyan" title="清除缓存" arrow @click="onClearCache" />
          <xr-cell icon="info" tone="purple" title="关于" :value="app.version" arrow last @click="go(ROUTES.about)" />
        </view>
      </view>

      <view class="section action">
        <button v-if="user.isLoggedIn" class="btn btn-danger" hover-class="btn-pressed" :disabled="leaving" @click="onLogout">
          退出登录
        </button>
        <button v-else class="btn" hover-class="btn-pressed" @click="goLogin()">立即登录</button>
      </view>
    </view>
  </view>
</template>

<script setup>
import { computed, ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { useAppStore } from '@/store/app'
import { PERMISSIONS, useUserStore } from '@/store/user'
import { confirm, toast } from '@/utils/feedback'
import { ROUTES, go, goLogin } from '@/utils/nav'
import { isHandledError } from '@/utils/request'

const app = useAppStore()
const user = useUserStore()
const error = ref('')
const leaving = ref(false)

const canChangePassword = computed(() => user.can(PERMISSIONS.profilePassword))

async function load() {
  error.value = ''
  try {
    await user.load()
  } catch (e) {
    if (!isHandledError(e)) error.value = e.message
  }
}

async function onClearCache() {
  if (!(await confirm({ title: '清除缓存', content: '将清除本地缓存并重新获取数据，不会退出登录。' }))) return
  app.clearCache()
  await Promise.all([app.loadBranding().catch(() => {}), load()])
  if (!error.value) toast('缓存已清除', 'success')
}

async function onLogout() {
  if (!(await confirm({ title: '退出登录', content: '确定要退出当前账号吗？', confirmText: '退出', danger: true }))) return
  leaving.value = true
  await user.logout()
  leaving.value = false
  error.value = ''
  toast('已退出登录')
}

onShow(load)
</script>

<style scoped>
.my-hero {
  padding-bottom: 140rpx;
  border-radius: 0 0 48rpx 48rpx;
}
.nav-title {
  font-size: 34rpx;
  font-weight: 600;
}
.profile {
  display: flex;
  align-items: center;
  padding: 40rpx 40rpx 0;
}
.profile-body {
  flex: 1;
  min-width: 0;
  margin: 0 32rpx;
}
.profile-name {
  font-size: 42rpx;
  font-weight: 600;
}
.profile-sub {
  margin-top: 6rpx;
  font-size: 26rpx;
  opacity: 0.8;
}
.profile-tags {
  display: flex;
  flex-wrap: wrap;
  margin-top: 14rpx;
}
.profile-tag {
  margin-right: 12rpx;
}
.action {
  margin-top: 48rpx;
}
</style>
