<template>
  <view class="login">
    <view class="hero login-hero">
      <view class="hero-orb hero-orb-a" />
      <view class="hero-orb hero-orb-b" />
      <view class="hero-inner">
        <xr-nav show-back />
        <view class="intro">
          <view class="logo"><xr-icon name="cube" size="60" color="#ffffff" /></view>
          <view class="intro-title">欢迎登录</view>
          <view class="intro-sub">{{ app.appName }}</view>
        </view>
      </view>
    </view>

    <view class="panel">
      <xr-notice :type="notice.type" :text="notice.text" />

      <xr-field v-model="form.username" icon="user" placeholder="请输入用户名" confirm-type="next" />
      <xr-field v-model="form.password" icon="lock" placeholder="请输入密码" password confirm-type="go" @confirm="submit" />
      <xr-field
        v-if="app.captchaEnabled"
        v-model="form.captcha"
        icon="shield"
        placeholder="请输入验证码"
        :maxlength="8"
        confirm-type="go"
        @confirm="submit"
      >
        <template #extra>
          <view class="captcha" @click="loadCaptcha">
            <image v-if="captcha.image" class="captcha-img" :src="captcha.image" mode="aspectFit" />
            <text v-else class="captcha-text">{{ captcha.loading ? '加载中' : '点击刷新' }}</text>
          </view>
        </template>
      </xr-field>

      <view class="options">
        <view class="remember" @click="remember = !remember">
          <xr-checkbox :checked="remember" />
          <text class="remember-text">记住用户名</text>
        </view>
        <text class="link" @click="go(ROUTES.forgotPassword)">忘记密码？</text>
      </view>

      <button class="btn" hover-class="btn-pressed" :loading="submitting" :disabled="submitting" @click="submit">
        {{ submitting ? '登录中' : '登录' }}
      </button>

      <view v-if="agreements.length" class="agree" @click="agreed = !agreed">
        <view class="agree-box"><xr-checkbox :checked="agreed" round /></view>
        <view class="agree-text">
          <text>我已阅读并同意</text>
          <template v-for="(t, i) in agreements" :key="t.id">
            <text v-if="i > 0">和</text>
            <text class="link" @click.stop="openTerms(t)">《{{ t.title }}》</text>
          </template>
        </view>
      </view>

      <view v-if="IS_DEV" class="demo" hover-class="pressed" @click="fillDemo">
        <text>本地演示账号 admin / aaaaaa</text>
        <text class="link">填入</text>
      </view>

      <view class="spacer" />
      <view class="footer-text">{{ app.appName }} {{ app.version }}</view>
    </view>
  </view>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { onLoad, onUnload } from '@dcloudio/uni-app'
import { fetchCaptcha } from '@/api/auth'
import { fetchTermsList } from '@/api/terms'
import { useAppStore } from '@/store/app'
import { useUserStore } from '@/store/user'
import { IS_DEV } from '@/utils/config'
import { confirm, toast } from '@/utils/feedback'
import { ROUTES, decodeParam, go, leaveLogin, takeEndReason } from '@/utils/nav'
import { ErrorCode, isHandledError } from '@/utils/request'
import { loginAgreements, openTerms } from '@/utils/terms'

const REMEMBER_KEY = 'xrsigan:username'
const app = useAppStore()
const user = useUserStore()

const savedName = uni.getStorageSync(REMEMBER_KEY) || ''
const form = reactive({ username: savedName, password: '', captcha: '' })
const remember = ref(!!savedName)
const captcha = reactive({ id: '', image: '', loading: false })
const agreements = ref([])
const agreed = ref(false)
const submitting = ref(false)
const notice = reactive({ type: 'error', text: '' })
let redirect = ''
let captchaTimer = null

function showError(text, type = 'error') {
  notice.type = type
  notice.text = text
}

function fillDemo() {
  form.username = 'admin'
  form.password = 'aaaaaa'
}

async function loadCaptcha() {
  if (captcha.loading) return
  clearTimeout(captchaTimer)
  captcha.loading = true
  captcha.id = ''
  captcha.image = ''
  form.captcha = ''
  try {
    const data = await fetchCaptcha()
    captcha.id = data.captchaId
    captcha.image = data.imageBase64
    if (data.expiresIn > 0) captchaTimer = setTimeout(loadCaptcha, data.expiresIn * 1000)
  } catch (e) {
    showError(e.message)
  } finally {
    captcha.loading = false
  }
}

async function init() {
  fetchTermsList()
    .then((list) => {
      agreements.value = loginAgreements(list)
    })
    .catch(() => {})
  try {
    await app.loadBranding()
  } catch (e) {
    showError(e.message)
    return false
  }
  if (app.captchaEnabled) await loadCaptcha()
  return true
}

async function ensureAgreed() {
  if (!agreements.value.length || agreed.value) return true
  const names = agreements.value.map((t) => `《${t.title}》`).join('和')
  agreed.value = await confirm({ title: '服务条款', content: `请阅读并同意${names}`, confirmText: '同意' })
  return agreed.value
}

async function submit() {
  if (submitting.value) return
  const username = form.username.trim()
  if (!username) return showError('请输入用户名')
  if (!form.password) return showError('请输入密码')

  if (!app.loaded) {
    showError('')
    if (!(await init())) return
    if (app.captchaEnabled) return
  }
  if (app.captchaEnabled) {
    if (!captcha.id) {
      await loadCaptcha()
      return
    }
    if (!form.captcha.trim()) return showError('请输入验证码')
  }
  showError('')
  if (!(await ensureAgreed())) return

  submitting.value = true
  try {
    await user.login({
      username,
      password: form.password,
      captcha: app.captchaEnabled ? form.captcha.trim() : undefined,
      captchaId: app.captchaEnabled ? captcha.id : undefined,
    })
  } catch (e) {
    submitting.value = false
    showError(e.message)
    // 验证码只能用一次；后台刚开启验证码时也在这里补上
    if (/验证码/.test(e.message) && !app.captchaEnabled) await app.loadBranding().catch(() => {})
    if (app.captchaEnabled) loadCaptcha()
    return
  }

  if (remember.value) uni.setStorageSync(REMEMBER_KEY, username)
  else uni.removeStorageSync(REMEMBER_KEY)

  try {
    await user.load()
  } catch (e) {
    // 密码过期等情况已由全局跳转处理
    if (isHandledError(e)) return
  }
  toast('登录成功', 'success')
  leaveLogin(redirect)
}

onLoad((query) => {
  redirect = decodeParam(query && query.redirect)
  if (user.isLoggedIn) {
    leaveLogin(redirect)
    return
  }
  const reason = takeEndReason()
  if (reason) showError(reason.message, reason.code === ErrorCode.DISABLED ? 'error' : 'warn')
  init()
})

onUnload(() => clearTimeout(captchaTimer))
</script>

<style scoped>
.login {
  display: flex;
  flex-direction: column;
  min-height: 100vh;
  background: #ffffff;
}
.login-hero {
  padding-bottom: 104rpx;
}
.intro {
  padding: 32rpx 56rpx 0;
}
.logo {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 108rpx;
  height: 108rpx;
  border-radius: 30rpx;
  border: 2rpx solid rgba(255, 255, 255, 0.3);
  background: rgba(255, 255, 255, 0.16);
}
.intro-title {
  margin-top: 32rpx;
  font-size: 52rpx;
  font-weight: 600;
}
.intro-sub {
  margin-top: 8rpx;
  font-size: 28rpx;
  opacity: 0.82;
}
.panel {
  position: relative;
  z-index: 2;
  flex: 1;
  display: flex;
  flex-direction: column;
  margin-top: -48rpx;
  padding: 56rpx 48rpx calc(24rpx + env(safe-area-inset-bottom));
  border-radius: 48rpx 48rpx 0 0;
  background: #ffffff;
}
.panel .btn {
  width: 100%;
  flex-shrink: 0;
}
.captcha {
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  width: 260rpx;
  height: 96rpx;
  margin-left: 20rpx;
  overflow: hidden;
  border: 2rpx solid #e5e9f0;
  border-radius: 20rpx;
  background: #ffffff;
}
.captcha-img {
  width: 100%;
  height: 100%;
}
.captcha-text {
  font-size: 24rpx;
  color: #8a94a6;
}
.options {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin: 4rpx 0 44rpx;
  font-size: 26rpx;
}
.remember {
  display: flex;
  align-items: center;
  color: #64748b;
}
.remember-text {
  margin-left: 14rpx;
}
.agree {
  display: flex;
  align-items: flex-start;
  margin-top: 36rpx;
}
.agree-box {
  margin: 3rpx 14rpx 0 0;
}
.agree-text {
  flex: 1;
  font-size: 25rpx;
  line-height: 40rpx;
  color: #64748b;
}
.demo {
  display: flex;
  justify-content: space-between;
  margin-top: 40rpx;
  padding: 20rpx 24rpx;
  border: 2rpx dashed #cbd5e1;
  border-radius: 20rpx;
  font-size: 24rpx;
  color: #64748b;
}
.spacer {
  flex: 1;
}
</style>
