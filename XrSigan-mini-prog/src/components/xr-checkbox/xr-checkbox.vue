<template>
  <view class="cb" :class="{ 'cb-on': checked, 'cb-round': round }">
    <xr-icon v-if="checked" name="check" size="24" color="#ffffff" stroke="3" />
  </view>
</template>

<script>
export default { options: { virtualHost: true } }
</script>

<script setup>
defineProps({ checked: Boolean, round: Boolean })
</script>

<style scoped>
.cb {
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  width: 34rpx;
  height: 34rpx;
  border: 3rpx solid #c3cbd8;
  border-radius: 10rpx;
  background: #ffffff;
}
.cb-round {
  border-radius: 50%;
}
.cb-on {
  border-color: #2563eb;
  background: #2563eb;
}
</style>
