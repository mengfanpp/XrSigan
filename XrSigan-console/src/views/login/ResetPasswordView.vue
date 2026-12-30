<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { NAlert, NButton, NForm, NFormItem, NIcon, NInput, useMessage } from 'naive-ui'
import { ArrowBackOutline, KeyOutline, LockClosedOutline, MailOutline } from '@vicons/ionicons5'
import { fetchPasswordPolicyApi, resetForgotPasswordApi, type PasswordPolicy } from '@/api/auth'
import { useAppStore } from '@/stores/app'

const app = useAppStore()
const router = useRouter()
const route = useRoute()
const message = useMessage()
const loading = ref(false)
const policy = ref<PasswordPolicy | null>(null)
const error = ref('')

const form = reactive({
  email: typeof route.query.email === 'string' ? route.query.email : '',
  verificationCode: '',
  newPassword: '',
  confirmPassword: '',
})

const year = computed(() => new Date().getFullYear())
const versionLabel = computed(() => app.branding.systemVersion ? `v${app.branding.systemVersion}` : '')
const hint = computed(
  () => policy.value?.passwordHint || `密码长度至少 ${policy.value?.passwordMinLength || 6} 位`,
)

onMounted(async () => {
  if (!app.branding.systemName) {
    void app.loadBranding()
  }
  try {
    policy.value = await fetchPasswordPolicyApi()
  } catch {
    policy.value = { passwordHint: '请按系统密码策略设置密码', passwordMinLength: 6 }
  }
})

async function onSubmit() {
  error.value = ''
  if (!form.email.trim() || !form.verificationCode.trim() || !form.newPassword || !form.confirmPassword) {
    message.warning('请填写完整信息')
    return
  }
  if (form.newPassword !== form.confirmPassword) {
    message.warning('两次输入的密码不一致')
    return
  }
  const minLen = policy.value?.passwordMinLength || 6
  if (form.newPassword.length < minLen) {
    message.warning(hint.value)
    return
  }
  loading.value = true
  try {
    await resetForgotPasswordApi({
      email: form.email.trim(),
      verificationCode: form.verificationCode.trim(),
      newPassword: form.newPassword,
      confirmPassword: form.confirmPassword,
    })
    message.success('密码重置成功')
    await router.replace({ name: 'login', query: { resetSuccess: 'true' } })
  } catch (e) {
    error.value = e instanceof Error ? e.message : '重置失败'
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="relative flex min-h-dvh items-center justify-center overflow-hidden px-4 py-10">
    <div class="pointer-events-none absolute inset-0 -z-10 bg-gradient-to-br from-slate-50 via-sky-50 to-blue-100" />
    <div class="pointer-events-none absolute -left-24 -top-24 -z-10 h-80 w-80 rounded-full bg-sky-200/50 blur-3xl" />
    <div class="pointer-events-none absolute -bottom-28 -right-20 -z-10 h-80 w-80 rounded-full bg-blue-200/40 blur-3xl" />

    <div class="w-full max-w-md space-y-8">
      <div class="text-center">
        <div class="mx-auto flex h-14 w-14 items-center justify-center rounded-2xl bg-white/80 shadow-sm ring-1 ring-slate-200/70 backdrop-blur">
          <NIcon :size="28" class="text-blue-600"><LockClosedOutline /></NIcon>
        </div>
        <h1 class="mt-5 text-3xl font-extrabold tracking-tight text-slate-800">重置密码</h1>
        <p class="mt-2 text-sm text-slate-500">请输入邮件验证码与新密码</p>
      </div>

      <div class="rounded-2xl bg-white/85 p-6 shadow-xl ring-1 ring-black/5 backdrop-blur">
        <NAlert v-if="error" type="error" class="mb-4" :title="error" />
        <NForm @submit.prevent="onSubmit">
          <NFormItem :show-label="false" :show-feedback="false" class="mb-4">
            <NInput
              v-model:value="form.email"
              size="large"
              placeholder="邮箱地址"
              autocomplete="email"
            >
              <template #prefix>
                <NIcon class="text-slate-400"><MailOutline /></NIcon>
              </template>
            </NInput>
          </NFormItem>
          <NFormItem :show-label="false" :show-feedback="false" class="mb-4">
            <NInput
              v-model:value="form.verificationCode"
              size="large"
              placeholder="邮件验证码"
              maxlength="6"
            >
              <template #prefix>
                <NIcon class="text-slate-400"><KeyOutline /></NIcon>
              </template>
            </NInput>
          </NFormItem>
          <NFormItem :show-label="false" :show-feedback="false" class="mb-1">
            <NInput
              v-model:value="form.newPassword"
              size="large"
              type="password"
              show-password-on="click"
              placeholder="新密码"
              autocomplete="new-password"
            >
              <template #prefix>
                <NIcon class="text-slate-400"><LockClosedOutline /></NIcon>
              </template>
            </NInput>
          </NFormItem>
          <p class="mb-4 text-xs text-slate-400">{{ hint }}</p>
          <NFormItem :show-label="false" :show-feedback="false" class="mb-5">
            <NInput
              v-model:value="form.confirmPassword"
              size="large"
              type="password"
              show-password-on="click"
              placeholder="确认新密码"
              autocomplete="new-password"
              @keyup.enter="onSubmit"
            >
              <template #prefix>
                <NIcon class="text-slate-400"><LockClosedOutline /></NIcon>
              </template>
            </NInput>
          </NFormItem>
          <NButton type="primary" block size="large" attr-type="submit" :loading="loading">
            重置密码
          </NButton>
        </NForm>
        <div class="mt-5 text-center">
          <RouterLink class="inline-flex items-center gap-1 text-sm text-blue-600 hover:text-blue-700" :to="{ name: 'login' }">
            <NIcon :size="16"><ArrowBackOutline /></NIcon>
            返回登录
          </RouterLink>
        </div>
      </div>

      <p class="text-center text-xs text-slate-400">
        © {{ year }} {{ app.branding.systemName || 'XrSigan' }} {{ versionLabel }}
      </p>
    </div>
  </div>
</template>
