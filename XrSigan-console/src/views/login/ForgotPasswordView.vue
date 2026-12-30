<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { NAlert, NButton, NForm, NFormItem, NIcon, NInput, useMessage } from 'naive-ui'
import { ArrowBackOutline, KeyOutline, MailOutline } from '@vicons/ionicons5'
import { sendForgotPasswordCodeApi } from '@/api/auth'
import { useAppStore } from '@/stores/app'

const app = useAppStore()
const router = useRouter()
const message = useMessage()
const loading = ref(false)
const form = reactive({ email: '' })
const error = ref('')

const year = computed(() => new Date().getFullYear())
const versionLabel = computed(() => app.branding.systemVersion ? `v${app.branding.systemVersion}` : '')

onMounted(() => {
  if (!app.branding.systemName) {
    void app.loadBranding()
  }
})

async function onSubmit() {
  error.value = ''
  if (!form.email.trim()) {
    message.warning('请输入邮箱')
    return
  }
  loading.value = true
  try {
    await sendForgotPasswordCodeApi(form.email.trim())
    message.success('验证码已发送，请查收邮件')
    await router.push({
      name: 'reset-password',
      query: { email: form.email.trim() },
    })
  } catch (e) {
    error.value = e instanceof Error ? e.message : '发送失败'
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
          <NIcon :size="28" class="text-blue-600"><KeyOutline /></NIcon>
        </div>
        <h1 class="mt-5 text-3xl font-extrabold tracking-tight text-slate-800">忘记密码</h1>
        <p class="mt-2 text-sm text-slate-500">请输入注册邮箱，我们将发送验证码</p>
      </div>

      <div class="rounded-2xl bg-white/85 p-6 shadow-xl ring-1 ring-black/5 backdrop-blur">
        <NAlert v-if="error" type="error" class="mb-4" :title="error" />
        <NForm @submit.prevent="onSubmit">
          <NFormItem :show-label="false" :show-feedback="false" class="mb-5">
            <NInput
              v-model:value="form.email"
              size="large"
              type="text"
              placeholder="邮箱地址"
              autocomplete="email"
              @keyup.enter="onSubmit"
            >
              <template #prefix>
                <NIcon class="text-slate-400"><MailOutline /></NIcon>
              </template>
            </NInput>
          </NFormItem>
          <NButton type="primary" block size="large" attr-type="submit" :loading="loading">
            发送验证码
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
