<template>
  <view class="page about">
    <view class="about-head">
      <image class="about-logo" src="/static/logo.png" />
      <view class="about-name">{{ app.appName }}</view>
      <view v-if="app.version" class="about-version">版本 {{ app.version }}</view>
    </view>

    <view class="card card-list">
      <xr-cell icon="file" tone="green" title="条款与规则" arrow last @click="go(ROUTES.terms)" />
    </view>

    <view class="spacer" />
    <view class="footer-text">© {{ year }} {{ app.appName }}</view>
  </view>
</template>

<script setup>
import { onLoad } from '@dcloudio/uni-app'
import { useAppStore } from '@/store/app'
import { ROUTES, go } from '@/utils/nav'

const app = useAppStore()
const year = new Date().getFullYear()

onLoad(() => {
  app.loadBranding().catch(() => {})
})
</script>

<style scoped>
.about {
  display: flex;
  flex-direction: column;
}
.about-head {
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 72rpx 0 64rpx;
}
.about-logo {
  width: 160rpx;
  height: 160rpx;
  border-radius: 40rpx;
  box-shadow: 0 20rpx 44rpx rgba(37, 99, 235, 0.28);
}
.about-name {
  margin-top: 36rpx;
  font-size: 40rpx;
  font-weight: 600;
}
.about-version {
  margin-top: 10rpx;
  font-size: 26rpx;
  color: #8a94a6;
}
.spacer {
  flex: 1;
}
</style>
