<template>
  <view class="page">
    <view class="form-head">
      <view class="form-title">找回密码</view>
      <view class="form-desc">通过账号绑定的邮箱接收验证码，然后设置新密码</view>
    </view>

    <view class="card">
      <xr-notice type="error" :text="error" />
      <xr-notice type="success" :text="sent" />
      <xr-field v-model="form.email" label="邮箱" icon="mail" placeholder="请输入邮箱" />
      <xr-field v-model="form.code" label="邮箱验证码" icon="shield" placeholder="请输入验证码" :maxlength="6">
        <template #suffix>
          <view class="send" :class="{ 'send-off': cooldown > 0 || sending }" @click="sendCode">
            {{ cooldown > 0 ? cooldown + 's 后重发' : sending ? '发送中' : '获取验证码' }}
          </view>
        </template>
      </xr-field>
      <xr-field v-model="form.newPassword" label="新密码" icon="lock" placeholder="请输入新密码" password />
      <xr-password-checks :policy="policy" :password="form.newPassword" />
      <xr-field v-model="form.confirmPassword" label="确认新密码" icon="lock" placeholder="请再次输入新密码" password @confirm="submit" />
    </view>

    <button class="btn btn-block" hover-class="btn-pressed" :loading="submitting" :disabled="submitting" @click="submit">
      重置密码
    </button>
  </view>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { onLoad, onUnload } from '@dcloudio/uni-app'
import { resetPassword, sendResetCode } from '@/api/auth'
import { usePasswordPolicy } from '@/composables/usePasswordPolicy'
import { toast } from '@/utils/feedback'
import { isEmail } from '@/utils/format'
import { back } from '@/utils/nav'
import { validateNewPassword } from '@/utils/password'

const { policy, loadPolicy } = usePasswordPolicy()
const form = reactive({ email: '', code: '', newPassword: '', confirmPassword: '' })
const error = ref('')
const sent = ref('')
const sending = ref(false)
const submitting = ref(false)
const cooldown = ref(0)
let timer = null

function startCooldown() {
  cooldown.value = 60
  clearInterval(timer)
  timer = setInterval(() => {
    cooldown.value -= 1
    if (cooldown.value <= 0) clearInterval(timer)
  }, 1000)
}

async function sendCode() {
  if (cooldown.value > 0 || sending.value) return
  const email = form.email.trim()
  if (!isEmail(email)) {
    error.value = '请输入正确的邮箱'
    return
  }
  error.value = ''
  sending.value = true
  try {
    await sendResetCode(email)
    sent.value = `验证码已发送至 ${email}`
    startCooldown()
  } catch (e) {
    error.value = e.message
  } finally {
    sending.value = false
  }
}

async function submit() {
  if (submitting.value) return
  const email = form.email.trim()
  const code = form.code.trim()
  error.value = !isEmail(email)
    ? '请输入正确的邮箱'
    : code.length < 4
      ? '请输入邮箱验证码'
      : validateNewPassword(policy.value, form.newPassword, form.confirmPassword)
  if (error.value) {
    sent.value = ''
    return
  }
  submitting.value = true
  try {
    await resetPassword({
      email,
      verificationCode: code,
      newPassword: form.newPassword,
      confirmPassword: form.confirmPassword,
    })
    toast('密码已重置', 'success')
    setTimeout(back, 1200)
  } catch (e) {
    sent.value = ''
    error.value = e.message
    submitting.value = false
  }
}

onLoad(loadPolicy)
onUnload(() => clearInterval(timer))
</script>

<style scoped>
.send {
  flex-shrink: 0;
  margin-left: 16rpx;
  padding-left: 20rpx;
  border-left: 1px solid #dbe1ea;
  font-size: 26rpx;
  color: #2563eb;
}
.send-off {
  color: #a3adbf;
}
</style>
