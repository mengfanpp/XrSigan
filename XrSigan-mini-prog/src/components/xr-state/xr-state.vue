<template>
  <view v-if="type === 'loading'" class="state-loading">
    <view v-for="i in rows" :key="i" class="sk-row">
      <view class="sk sk-icon" />
      <view class="sk-lines">
        <view class="sk sk-line" />
        <view class="sk sk-line sk-short" />
      </view>
    </view>
  </view>
  <view v-else class="state" :class="{ 'state-compact': compact }">
    <view class="state-icon">
      <xr-icon :name="icon || (type === 'error' ? 'wifi-off' : 'inbox')" :size="compact ? 48 : 64" color="#7c9ce0" stroke="1.5" />
    </view>
    <view class="state-title">{{ title }}</view>
    <view v-if="desc" class="state-desc">{{ desc }}</view>
    <view v-if="action" class="state-action" hover-class="state-hover" @click="$emit('action')">{{ action }}</view>
  </view>
</template>

<script>
export default { options: { virtualHost: true } }
</script>

<script setup>
defineProps({
  type: { type: String, default: 'empty' },
  icon: String,
  title: { type: String, default: '暂无内容' },
  desc: String,
  action: String,
  rows: { type: Number, default: 3 },
  compact: Boolean,
})
defineEmits(['action'])
</script>

<style scoped>
.state {
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 140rpx 48rpx;
  text-align: center;
}
.state-compact {
  padding: 40rpx 16rpx;
}
.state-icon {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 144rpx;
  height: 144rpx;
  margin-bottom: 32rpx;
  border-radius: 50%;
  background: #e6eefc;
}
.state-compact .state-icon {
  width: 104rpx;
  height: 104rpx;
  margin-bottom: 20rpx;
}
.state-title {
  font-size: 30rpx;
  font-weight: 500;
  color: #334155;
}
.state-compact .state-title {
  font-size: 26rpx;
  font-weight: 400;
  color: #64748b;
}
.state-desc {
  margin-top: 12rpx;
  font-size: 26rpx;
  color: #8a94a6;
}
.state-action {
  margin-top: 36rpx;
  padding: 14rpx 44rpx;
  border-radius: 40rpx;
  font-size: 28rpx;
  color: #2563eb;
  background: #eaf1ff;
}
.state-compact .state-action {
  margin-top: 20rpx;
  padding: 10rpx 36rpx;
  font-size: 26rpx;
}
.state-hover {
  opacity: 0.65;
}
.sk-row {
  display: flex;
  align-items: center;
  padding: 26rpx 0;
}
.sk {
  border-radius: 12rpx;
  background: #edf1f7;
  animation: sk-pulse 1.4s ease-in-out infinite;
}
.sk-icon {
  width: 64rpx;
  height: 64rpx;
  margin-right: 24rpx;
  border-radius: 18rpx;
}
.sk-lines {
  flex: 1;
}
.sk-line {
  width: 70%;
  height: 24rpx;
}
.sk-short {
  width: 40%;
  margin-top: 14rpx;
}
@keyframes sk-pulse {
  50% {
    opacity: 0.45;
  }
}
</style>
