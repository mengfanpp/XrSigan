<template>
  <view class="tile" :style="tileStyle">
    <xr-icon :name="name" :size="Math.round(size * 0.52)" :color="palette.color" />
  </view>
</template>

<script>
export default { options: { virtualHost: true } }
</script>

<script setup>
import { computed } from 'vue'
import { TONES } from '@/utils/icons'

const props = defineProps({
  name: { type: String, required: true },
  tone: { type: String, default: 'blue' },
  size: { type: Number, default: 64 },
})
const palette = computed(() => TONES[props.tone] || TONES.blue)
const tileStyle = computed(() => ({
  width: props.size + 'rpx',
  height: props.size + 'rpx',
  borderRadius: Math.round(props.size * 0.3) + 'rpx',
  background: palette.value.bg,
}))
</script>

<style scoped>
.tile {
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}
</style>
