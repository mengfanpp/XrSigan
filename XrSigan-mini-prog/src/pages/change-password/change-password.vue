<template>
  <view class="page">
    <view class="form-head">
      <view class="form-title">{{ expired ? '请更新密码' : '设置新密码' }}</view>
      <view class="form-desc">定期更换密码，让账号更安全</view>
    </view>

    <xr-notice v-if="expired" type="warn" text="你的密码已过期，修改后才能继续使用。" />

    <view v-if="loading" class="card card-list"><xr-state type="loading" /></view>
    <xr-state v-else-if="loadError" type="error" title="加载失败" :desc="loadError" action="重新加载" @action="load" />
    <xr-state v-else-if="!allowed" icon="lock" title="暂无修改密码的权限" desc="如需修改，请联系管理员" />
    <template v-else>
      <view class="card">
        <xr-notice type="error" :text="error" />
        <xr-field v-model="form.currentPassword" label="当前密码" icon="lock" placeholder="请输入当前密码" password />
        <xr-field v-model="form.newPassword" label="新密码" icon="key" placeholder="请输入新密码" password />
        <xr-password-checks :policy="policy" :password="form.newPassword" />
        <xr-field v-model="form.confirmPassword" label="确认新密码" icon="key" placeholder="请再次输入新密码" password @confirm="submit" />
      </view>
      <button class="btn btn-block" hover-class="btn-pressed" :loading="submitting" :disabled="submitting" @click="submit">
        确认修改
      </button>
    </template>

    <button v-if="expired" class="btn btn-ghost quit" hover-class="btn-pressed" @click="quit">退出登录</button>
  </view>
</template>

<script setup>
import { computed, reactive, ref } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { fetchBootstrap, changePassword } from '@/api/user'
import { requireLogin } from '@/composables/useAuthGuard'
import { usePasswordPolicy } from '@/composables/usePasswordPolicy'
import { PERMISSIONS, useUserStore } from '@/store/user'
import { toast } from '@/utils/feedback'
import { ROUTES, back, relaunchLogin } from '@/utils/nav'
import { validateNewPassword } from '@/utils/password'
import { isHandledError } from '@/utils/request'

const user = useUserStore()
const { policy, loadPolicy } = usePasswordPolicy()
const form = reactive({ currentPassword: '', newPassword: '', confirmPassword: '' })
const expired = ref(false)
const loading = ref(true)
const loadError = ref('')
const error = ref('')
const submitting = ref(false)
const granted = ref(null)
const allowed = computed(() => granted.value === true)

async function load() {
  loading.value = true
  loadError.value = ''
  try {
    // 密码过期时只有 bootstrap 可用，这里单独取权限
    const [boot] = await Promise.all([fetchBootstrap(), loadPolicy()])
    granted.value = (boot.permissions || []).includes(PERMISSIONS.profilePassword)
  } catch (e) {
    if (isHandledError(e)) return
    loadError.value = e.message
  }
  loading.value = false
}

async function submit() {
  if (submitting.value) return
  if (!form.currentPassword) error.value = '请输入当前密码'
  else {
    error.value = validateNewPassword(policy.value, form.newPassword, form.confirmPassword)
    if (!error.value && form.newPassword === form.currentPassword) error.value = '新密码不能与当前密码相同'
  }
  if (error.value) return

  submitting.value = true
  try {
    await changePassword(form)
    toast('密码已修改', 'success')
    setTimeout(() => (expired.value ? uni.reLaunch({ url: ROUTES.home }) : back()), 1000)
  } catch (e) {
    submitting.value = false
    if (!isHandledError(e)) error.value = e.message
  }
}

async function quit() {
  await user.logout()
  relaunchLogin(null)
}

onLoad((query) => {
  expired.value = !!query && query.expired === '1'
  if (requireLogin(ROUTES.changePassword)) load()
})
</script>

<style scoped>
.quit {
  margin-top: 24rpx;
}
</style>
