<template>
  <image class="xr-icon" :src="src" :style="{ width: size + 'rpx', height: size + 'rpx' }" mode="aspectFit" />
</template>

<script>
export default { options: { virtualHost: true } }
</script>

<script setup>
import { computed } from 'vue'
import { iconSrc } from '@/utils/icons'

const props = defineProps({
  name: { type: String, required: true },
  size: { type: [Number, String], default: 40 },
  color: { type: String, default: '#64748b' },
  stroke: { type: [Number, String], default: 1.8 },
})
const src = computed(() => iconSrc(props.name, props.color, props.stroke))
</script>

<style scoped>
.xr-icon {
  display: block;
  flex-shrink: 0;
}
</style>
