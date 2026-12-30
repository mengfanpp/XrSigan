<template>
  <view class="cell" :class="{ 'cell-last': last }" :hover-class="arrow ? 'cell-hover' : 'none'" @click="$emit('click')">
    <view v-if="icon" class="cell-icon">
      <xr-icon-tile :name="icon" :tone="tone" />
    </view>
    <view class="cell-body" :class="{ 'cell-body-fixed': !!value && !desc }">
      <view class="cell-title">{{ title }}</view>
      <view v-if="desc" class="cell-desc">{{ desc }}</view>
    </view>
    <view v-if="value" class="cell-value" :class="{ 'cell-value-strong': strong }">{{ value }}</view>
    <slot />
    <view v-if="arrow" class="cell-arrow">
      <xr-icon name="right" size="32" color="#b6bfcd" stroke="2" />
    </view>
  </view>
</template>

<script>
export default { options: { virtualHost: true } }
</script>

<script setup>
defineProps({
  icon: String,
  tone: { type: String, default: 'blue' },
  title: String,
  desc: String,
  value: String,
  strong: Boolean,
  arrow: Boolean,
  last: Boolean,
})
defineEmits(['click'])
</script>

<style scoped>
.cell {
  display: flex;
  align-items: center;
  min-height: 108rpx;
  padding: 22rpx 0;
  border-bottom: 1px solid #f0f2f6;
}
.cell-last {
  border-bottom: none;
}
.cell-hover {
  opacity: 0.6;
}
.cell-icon {
  margin-right: 24rpx;
}
.cell-body {
  flex: 1;
  min-width: 0;
}
.cell-body-fixed {
  flex: 0 0 auto;
  max-width: 60%;
}
.cell-title {
  font-size: 30rpx;
  color: #1e293b;
}
.cell-desc {
  margin-top: 6rpx;
  font-size: 24rpx;
  color: #8a94a6;
}
.cell-value {
  flex: 1;
  min-width: 0;
  margin-left: 32rpx;
  text-align: right;
  font-size: 28rpx;
  color: #8a94a6;
  word-break: break-all;
}
.cell-value-strong {
  color: #334155;
}
.cell-arrow {
  margin-left: 8rpx;
  margin-right: -8rpx;
}
</style>
