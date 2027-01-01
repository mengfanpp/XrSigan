<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import {
  NAlert,
  NButton,
  NCheckbox,
  NForm,
  NFormItem,
  NIcon,
  NInput,
  useMessage,
} from 'naive-ui'
import {
  CubeOutline,
  KeyOutline,
  LockClosedOutline,
  PersonOutline,
  ShieldCheckmarkOutline,
} from '@vicons/ionicons5'
import { fetchCaptchaApi } from '@/api/auth'
import { useAuthStore } from '@/stores/auth'
import { useAppStore } from '@/stores/app'
import { loadRememberedCredentials, saveRememberedCredentials } from '@/utils/remember'
import { safeInternalPath } from '@/utils/redirect'

const isDev = import.meta.env.DEV
const auth = useAuthStore()
const app = useAppStore()
const router = useRouter()
const route = useRoute()
const message = useMessage()
const loading = ref(false)
const brandingReady = ref(false)
const captchaLoading = ref(false)
const captchaId = ref('')
const captchaImage = ref('')

const remembered = loadRememberedCredentials()
const form = reactive({
  username: remembered.username || 'admin',
  password: '',
  captcha: '',
  remember: remembered.remember,
})

const year = computed(() => new Date().getFullYear())
const versionLabel = computed(() => app.branding.systemVersion ? `v${app.branding.systemVersion}` : '')
const captchaEnabled = computed(() => Boolean(app.branding.captchaEnabled))
const resetSuccess = computed(() => route.query.resetSuccess === 'true')

async function refreshCaptcha() {
  if (!captchaEnabled.value) return
  captchaLoading.value = true
  try {
    const data = await fetchCaptchaApi()
    captchaId.value = data.captchaId
    captchaImage.value = data.imageBase64
    form.captcha = ''
  } catch (e) {
    message.error(e instanceof Error ? e.message : '获取验证码失败')
  } finally {
    captchaLoading.value = false
  }
}

onMounted(async () => {
  await app.loadBranding()
  brandingReady.value = true
  if (captchaEnabled.value) {
    await refreshCaptcha()
  }
})

async function onSubmit() {
  if (loading.value || !brandingReady.value) return
  if (!form.username.trim() || !form.password) {
    message.warning('请输入用户名和密码')
    return
  }
  if (captchaEnabled.value && !form.captcha.trim()) {
    message.warning('请输入验证码')
    return
  }
  loading.value = true
  try {
    await auth.login(
      form.username,
      form.password,
      captchaEnabled.value
        ? { captcha: form.captcha.trim(), captchaId: captchaId.value }
        : undefined,
    )
    saveRememberedCredentials(form.username.trim(), form.remember)

    if (!app.hasAnyMenuAccess) {
      message.warning('登录成功，但当前角色没有任何管理端菜单权限，请联系管理员分配后再试')
      await router.replace({ name: 'no-access' })
      return
    }

    message.success('登录成功')
    if (app.passwordExpired) {
      await router.replace({ name: 'profile', query: { expired: 'true' } })
      return
    }
    const requested =
      typeof route.query.redirect === 'string' ? route.query.redirect : ''
    const home = app.homePath()
    const target = safeInternalPath(requested, home)
    await router.replace(target || home)
  } catch (e) {
    const text = e instanceof Error ? e.message : '登录失败'
    if (text.includes('验证码') && !captchaEnabled.value) {
      await app.loadBranding()
    }
    message.error(text)
    if (captchaEnabled.value) {
      await refreshCaptcha()
    }
  } finally {
    loading.value = false
  }
}

function fillTestAccount() {
  form.username = 'admin'
  form.password = 'aaaaaa'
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
          <NIcon :size="28" class="text-blue-600">
            <CubeOutline />
          </NIcon>
        </div>
        <h1 class="mt-5 text-3xl font-extrabold tracking-tight text-slate-800">
          {{ app.branding.systemName || 'XrSigan' }}
        </h1>
        <p class="mt-2 text-sm text-slate-500">
          请登录您的账户<template v-if="versionLabel"> · {{ versionLabel }}</template>
        </p>
      </div>

      <div class="rounded-2xl bg-white/85 p-6 shadow-xl ring-1 ring-black/5 backdrop-blur">
        <NAlert
          v-if="resetSuccess"
          type="success"
          class="mb-4"
          title="密码重置成功，请使用新密码登录"
        />
        <NAlert
          v-if="route.query.reason"
          type="warning"
          class="mb-4"
          :title="String(route.query.reason)"
        />

        <NForm @submit.prevent="onSubmit">
          <NFormItem :show-label="false" :show-feedback="false" class="mb-4">
            <NInput
              v-model:value="form.username"
              size="large"
              placeholder="用户名"
              autocomplete="username"
            >
              <template #prefix>
                <NIcon class="text-slate-400"><PersonOutline /></NIcon>
              </template>
            </NInput>
          </NFormItem>
          <NFormItem :show-label="false" :show-feedback="false" class="mb-4">
            <NInput
              v-model:value="form.password"
              size="large"
              type="password"
              show-password-on="click"
              placeholder="密码"
              autocomplete="current-password"
            >
              <template #prefix>
                <NIcon class="text-slate-400"><KeyOutline /></NIcon>
              </template>
            </NInput>
          </NFormItem>

          <NFormItem
            v-if="captchaEnabled"
            :show-label="false"
            :show-feedback="false"
            class="mb-4"
          >
            <div class="flex w-full gap-3">
              <NInput
                v-model:value="form.captcha"
                size="large"
                placeholder="验证码"
                maxlength="8"
                class="min-w-0 flex-1"
                autocomplete="off"
              >
                <template #prefix>
                  <NIcon class="text-slate-400"><ShieldCheckmarkOutline /></NIcon>
                </template>
              </NInput>
              <button
                type="button"
                class="group relative h-10 w-[118px] shrink-0 overflow-hidden rounded-lg border border-slate-200 bg-white transition hover:border-blue-400 focus:outline-none focus-visible:ring-2 focus-visible:ring-blue-500/40 disabled:opacity-60"
                :disabled="captchaLoading"
                title="点击刷新验证码"
                @click="refreshCaptcha"
              >
                <img
                  v-if="captchaImage"
                  :src="captchaImage"
                  alt="验证码"
                  class="h-full w-full object-cover"
                >
                <span
                  v-else
                  class="flex h-full items-center justify-center text-xs text-slate-400"
                >加载中</span>
                <span
                  class="pointer-events-none absolute inset-x-0 bottom-0 bg-slate-900/55 py-0.5 text-center text-[10px] leading-none text-white opacity-0 transition group-hover:opacity-100"
                >点击刷新</span>
              </button>
            </div>
          </NFormItem>

          <div class="mb-5 flex items-center justify-between text-sm">
            <NCheckbox v-model:checked="form.remember">记住我</NCheckbox>
            <RouterLink class="text-blue-600 hover:text-blue-700" :to="{ name: 'forgot-password' }">
              忘记密码?
            </RouterLink>
          </div>

          <NButton
            type="primary"
            block
            size="large"
            attr-type="submit"
            :loading="loading"
            :disabled="!brandingReady"
          >
            <template #icon>
              <NIcon><LockClosedOutline /></NIcon>
            </template>
            登录
          </NButton>
        </NForm>

        <div
          v-if="isDev"
          class="mt-5 rounded-xl bg-slate-50 px-4 py-3 text-sm text-slate-600 ring-1 ring-slate-200/80"
        >
          <div class="mb-1 font-medium text-slate-700">本地演示账户</div>
          <div class="flex flex-wrap items-center justify-between gap-2">
            <span>用户名: admin　密码: aaaaaa</span>
            <NButton size="tiny" quaternary type="primary" @click="fillTestAccount">填入</NButton>
          </div>
        </div>
      </div>

      <p class="text-center text-xs text-slate-400">
        © {{ year }} {{ app.branding.systemName || 'XrSigan' }} {{ versionLabel }}
      </p>
    </div>
  </div>
</template>
