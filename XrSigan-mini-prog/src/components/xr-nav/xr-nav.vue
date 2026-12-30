<template>
  <view class="nav" :style="{ paddingTop: m.statusBar + 'px' }">
    <view class="nav-bar" :style="{ height: m.barHeight + 'px', paddingRight: (m.capsule || 16) + 'px' }">
      <view v-if="showBack" class="nav-back" hover-class="nav-hover" @click="back">
        <xr-icon name="left" size="44" color="#ffffff" stroke="2.2" />
      </view>
      <slot />
    </view>
  </view>
</template>

<script>
export default { options: { virtualHost: true } }
</script>

<script setup>
import { navMetrics } from '@/utils/layout'
import { back } from '@/utils/nav'

defineProps({ showBack: Boolean })
const m = navMetrics()
</script>

<style scoped>
.nav-bar {
  display: flex;
  align-items: center;
  padding-left: 32rpx;
}
.nav-back {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 64rpx;
  height: 64rpx;
  margin-left: -12rpx;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.16);
}
.nav-hover {
  opacity: 0.6;
}
</style>
