<template>
  <view class="field">
    <view v-if="label" class="field-label">
      {{ label }}<text v-if="required" class="field-required">*</text>
    </view>
    <view class="field-row">
      <view class="field-box" :class="{ 'field-focus': focused }">
        <view v-if="icon" class="field-icon">
          <xr-icon :name="icon" size="38" :color="focused ? '#2563eb' : '#94a3b8'" />
        </view>
        <input
          class="field-input"
          :value="modelValue"
          :type="type"
          :password="password && !visible"
          :placeholder="placeholder"
          placeholder-style="color:#a3adbf"
          :maxlength="maxlength"
          :confirm-type="confirmType"
          @input="$emit('update:modelValue', $event.detail.value)"
          @focus="focused = true"
          @blur="focused = false"
          @confirm="$emit('confirm')"
        />
        <view v-if="password" class="field-eye" @click="visible = !visible">
          <xr-icon :name="visible ? 'eye' : 'eye-off'" size="38" color="#94a3b8" />
        </view>
        <slot name="suffix" />
      </view>
      <slot name="extra" />
    </view>
  </view>
</template>

<script>
export default { options: { virtualHost: true } }
</script>

<script setup>
import { ref } from 'vue'

defineProps({
  modelValue: { type: String, default: '' },
  label: String,
  icon: String,
  placeholder: String,
  type: { type: String, default: 'text' },
  password: Boolean,
  required: Boolean,
  maxlength: { type: Number, default: 100 },
  confirmType: { type: String, default: 'done' },
})
defineEmits(['update:modelValue', 'confirm'])
const focused = ref(false)
const visible = ref(false)
</script>

<style scoped>
.field {
  margin-bottom: 28rpx;
}
.field-label {
  margin-bottom: 14rpx;
  font-size: 26rpx;
  font-weight: 500;
  color: #334155;
}
.field-required {
  margin-left: 6rpx;
  color: #e5484d;
}
.field-row {
  display: flex;
  align-items: center;
}
.field-box {
  flex: 1;
  min-width: 0;
  display: flex;
  align-items: center;
  height: 96rpx;
  padding: 0 24rpx;
  border: 2rpx solid #f3f6fb;
  border-radius: 20rpx;
  background: #f3f6fb;
  transition: border-color 0.15s, background-color 0.15s;
}
.field-focus {
  border-color: #3b82f6;
  background: #ffffff;
}
.field-icon {
  margin-right: 18rpx;
}
.field-input {
  flex: 1;
  min-width: 0;
  height: 90rpx;
  font-size: 30rpx;
  color: #0f172a;
  background: transparent;
}
/* #ifdef H5 */
.field-input :deep(input:-webkit-autofill) {
  -webkit-box-shadow: 0 0 0 100px #f3f6fb inset;
  -webkit-text-fill-color: #0f172a;
}
/* #endif */
.field-eye {
  display: flex;
  align-items: center;
  height: 90rpx;
  padding-left: 20rpx;
}
</style>
