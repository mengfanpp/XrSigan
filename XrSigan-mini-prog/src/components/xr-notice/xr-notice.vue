<template>
  <view v-if="text" class="nt" :style="{ color: conf.color, background: conf.bg }">
    <view class="nt-icon"><xr-icon :name="conf.icon" size="34" :color="conf.color" /></view>
    <view class="nt-text">{{ text }}</view>
  </view>
</template>

<script>
export default { options: { virtualHost: true } }
</script>

<script setup>
import { computed } from 'vue'

const CONF = {
  info: { icon: 'info', color: '#1e40af', bg: '#eaf1ff' },
  error: { icon: 'alert', color: '#c53030', bg: '#fdeeee' },
  warn: { icon: 'alert', color: '#a15c07', bg: '#fff4e0' },
  success: { icon: 'check-circle', color: '#15803d', bg: '#e8f7ee' },
}
const props = defineProps({ type: { type: String, default: 'info' }, text: String })
const conf = computed(() => CONF[props.type] || CONF.info)
</script>

<style scoped>
.nt {
  display: flex;
  align-items: flex-start;
  padding: 20rpx 24rpx;
  margin-bottom: 28rpx;
  border-radius: 20rpx;
  font-size: 26rpx;
  line-height: 40rpx;
}
.nt-icon {
  margin: 3rpx 14rpx 0 0;
}
.nt-text {
  flex: 1;
  min-width: 0;
  word-break: break-all;
}
</style>
