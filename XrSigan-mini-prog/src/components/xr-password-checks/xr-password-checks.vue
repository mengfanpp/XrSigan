<template>
  <view class="checks">
    <view class="checks-grid">
      <view v-for="c in checks" :key="c.key" class="check" :class="{ 'check-ok': c.ok }">
        <xr-icon :name="c.ok ? 'check-circle' : 'circle'" size="28" :color="c.ok ? '#16a34a' : '#b6bfcd'" stroke="2" />
        <text class="check-label">{{ c.label }}</text>
      </view>
    </view>
    <view v-if="hint" class="checks-hint">{{ hint }}</view>
  </view>
</template>

<script>
export default { options: { virtualHost: true } }
</script>

<script setup>
import { computed } from 'vue'
import { passwordChecks } from '@/utils/password'

const props = defineProps({ policy: Object, password: String })
const checks = computed(() => passwordChecks(props.policy, props.password))
// 没有结构化规则时，把后端给的提示原文展示出来
const hint = computed(() => (props.policy && !props.policy.rule ? props.policy.passwordHint : ''))
</script>

<style scoped>
.checks {
  margin: -8rpx 0 28rpx;
}
.checks-grid {
  display: flex;
  flex-wrap: wrap;
}
.check {
  display: flex;
  align-items: center;
  width: 50%;
  padding: 6rpx 0;
  font-size: 24rpx;
  color: #8a94a6;
}
.check-ok {
  color: #16a34a;
}
.check-label {
  margin-left: 10rpx;
}
.checks-hint {
  margin-top: 6rpx;
  font-size: 24rpx;
  color: #8a94a6;
}
</style>
