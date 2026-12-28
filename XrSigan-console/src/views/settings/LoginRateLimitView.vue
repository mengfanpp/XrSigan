<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import {
  NButton,
  NCard,
  NIcon,
  NInputNumber,
  NSpace,
  NSwitch,
  NTag,
  useMessage,
} from 'naive-ui'
import { CreateOutline, SaveOutline } from '@vicons/ionicons5'
import { fetchLoginRateLimit, saveLoginRateLimit, type LoginRateLimitForm } from '@/api/settings'

const message = useMessage()
const loading = ref(false)
const saving = ref(false)
const editing = ref(false)

const emptyForm = (): LoginRateLimitForm => ({
  enabled: true,
  failOpen: true,
  webEnabled: true,
  webBurstEnabled: true,
  webBurstLimit: 2,
  webBurstWindowSeconds: 2,
  webSustainedEnabled: true,
  webSustainedLimit: 10,
  webSustainedWindowSeconds: 60,
  webBlockSeconds: 300,
  webMaxFailedAttempts: 5,
  webLockDurationSeconds: 1800,
  apiEnabled: true,
  apiBurstEnabled: true,
  apiBurstLimit: 5,
  apiBurstWindowSeconds: 2,
  apiSustainedEnabled: true,
  apiSustainedLimit: 20,
  apiSustainedWindowSeconds: 60,
  apiBlockSeconds: 300,
  apiMaxFailedAttempts: 5,
  apiLockDurationSeconds: 1800,
})

const form = reactive<LoginRateLimitForm>(emptyForm())
const draft = reactive<LoginRateLimitForm>(emptyForm())

async function load() {
  loading.value = true
  try {
    Object.assign(form, await fetchLoginRateLimit())
  } catch (e) {
    message.error(e instanceof Error ? e.message : '加载失败')
  } finally {
    loading.value = false
  }
}

function startEdit() {
  Object.assign(draft, form)
  editing.value = true
}

function cancelEdit() {
  editing.value = false
}

async function onSave() {
  saving.value = true
  try {
    Object.assign(form, await saveLoginRateLimit({ ...draft }))
    editing.value = false
    message.success('已保存')
  } catch (e) {
    message.error(e instanceof Error ? e.message : '保存失败')
  } finally {
    saving.value = false
  }
}

function rateText(enabled: boolean, count: number, windowSec: number) {
  return enabled ? `${count} 次 / ${windowSec} 秒` : '已关闭'
}

onMounted(() => void load())
</script>

<template>
  <div class="mx-auto w-full max-w-6xl space-y-5" :class="{ 'opacity-60': loading }">
    <div class="flex flex-wrap items-start justify-between gap-3">
      <p class="text-sm text-slate-500">
        {{
          editing
            ? '修改 Web 管理端与 API 登录的限流策略'
            : 'Web 管理端与 API 登录的防连点、突发/持续限流与失败锁定'
        }}
      </p>
      <NSpace v-if="!editing">
        <NButton type="primary" @click="startEdit">
          <template #icon><NIcon><CreateOutline /></NIcon></template>
          编辑配置
        </NButton>
      </NSpace>
    </div>

    <!-- 展示模式 -->
    <template v-if="!editing">
      <div class="rounded-xl bg-white px-6 py-4 ring-1 ring-slate-200/80">
        <div class="flex flex-wrap items-center gap-x-10 gap-y-3 text-sm">
          <div class="flex items-center gap-3">
            <span class="text-slate-500">总开关</span>
            <NTag
              size="small"
              :type="form.enabled ? 'success' : 'default'"
              :bordered="false"
            >
              {{ form.enabled ? '已启用' : '已关闭' }}
            </NTag>
          </div>
          <div class="flex items-center gap-3">
            <span class="text-slate-500">Redis 异常时</span>
            <span class="font-medium text-slate-800">
              {{ form.failOpen ? '放行（failOpen）' : '拒绝（failClose）' }}
            </span>
          </div>
        </div>
      </div>

      <NCard size="small" content-style="padding: 0">
        <template #header>
          <div class="flex items-center gap-3">
            <span class="font-semibold">Web 管理端登录</span>
            <span :class="form.webEnabled ? 'text-xs text-emerald-600' : 'text-xs text-slate-400'">
              {{ form.webEnabled ? '渠道已开启' : '渠道已关闭' }}
            </span>
          </div>
        </template>
        <div class="space-y-6 px-5 py-5">
          <div>
            <h3 class="mb-1 text-sm font-medium text-slate-700">一、请求频率限流</h3>
            <p class="mb-3 text-xs text-slate-400">
              按 IP + 用户名统计登录请求次数；突发用于防连点，持续用于防高频刷接口。
            </p>
            <dl class="grid gap-4 rounded-lg bg-slate-50 p-4 text-sm ring-1 ring-slate-100 sm:grid-cols-3">
              <div>
                <dt class="mb-1 text-slate-500">突发限流</dt>
                <dd class="font-medium text-slate-800">
                  {{ rateText(form.webBurstEnabled, form.webBurstLimit, form.webBurstWindowSeconds) }}
                </dd>
                <dd v-if="form.webBurstEnabled" class="mt-1 text-xs text-slate-400">
                  超限时立即拒绝，不进入冷却
                </dd>
              </div>
              <div>
                <dt class="mb-1 text-slate-500">持续限流</dt>
                <dd class="font-medium text-slate-800">
                  {{
                    rateText(
                      form.webSustainedEnabled,
                      form.webSustainedLimit,
                      form.webSustainedWindowSeconds,
                    )
                  }}
                </dd>
                <dd v-if="form.webSustainedEnabled" class="mt-1 text-xs text-slate-400">
                  超限后进入下方冷却期
                </dd>
              </div>
              <div>
                <dt class="mb-1 text-slate-500">超限冷却</dt>
                <dd class="font-medium text-slate-800">{{ form.webBlockSeconds }} 秒</dd>
                <dd class="mt-1 text-xs text-slate-400">持续限流触发后，冷却期内禁止登录</dd>
              </div>
            </dl>
          </div>
          <div>
            <h3 class="mb-1 text-sm font-medium text-slate-700">二、密码错误锁定</h3>
            <p class="mb-3 text-xs text-slate-400">
              按用户名统计连续密码错误次数，与上方请求频率限流相互独立。
            </p>
            <dl class="grid gap-4 rounded-lg bg-slate-50 p-4 text-sm ring-1 ring-slate-100 sm:grid-cols-2">
              <div>
                <dt class="mb-1 text-slate-500">连续失败次数</dt>
                <dd class="font-medium text-slate-800">{{ form.webMaxFailedAttempts }} 次</dd>
              </div>
              <div>
                <dt class="mb-1 text-slate-500">锁定时长</dt>
                <dd class="font-medium text-slate-800">{{ form.webLockDurationSeconds }} 秒</dd>
                <dd class="mt-1 text-xs text-slate-400">达到失败次数后，账户锁定上述时长</dd>
              </div>
            </dl>
          </div>
        </div>
      </NCard>

      <NCard size="small" content-style="padding: 0">
        <template #header>
          <div class="flex items-center gap-3">
            <span class="font-semibold">API 登录</span>
            <span :class="form.apiEnabled ? 'text-xs text-emerald-600' : 'text-xs text-slate-400'">
              {{ form.apiEnabled ? '渠道已开启' : '渠道已关闭' }}
            </span>
          </div>
        </template>
        <div class="space-y-6 px-5 py-5">
          <div>
            <h3 class="mb-1 text-sm font-medium text-slate-700">一、请求频率限流</h3>
            <p class="mb-3 text-xs text-slate-400">
              按 IP + 用户名统计登录请求次数；突发用于防连点，持续用于防高频刷接口。
            </p>
            <dl class="grid gap-4 rounded-lg bg-slate-50 p-4 text-sm ring-1 ring-slate-100 sm:grid-cols-3">
              <div>
                <dt class="mb-1 text-slate-500">突发限流</dt>
                <dd class="font-medium text-slate-800">
                  {{ rateText(form.apiBurstEnabled, form.apiBurstLimit, form.apiBurstWindowSeconds) }}
                </dd>
                <dd v-if="form.apiBurstEnabled" class="mt-1 text-xs text-slate-400">
                  超限时立即拒绝，不进入冷却
                </dd>
              </div>
              <div>
                <dt class="mb-1 text-slate-500">持续限流</dt>
                <dd class="font-medium text-slate-800">
                  {{
                    rateText(
                      form.apiSustainedEnabled,
                      form.apiSustainedLimit,
                      form.apiSustainedWindowSeconds,
                    )
                  }}
                </dd>
                <dd v-if="form.apiSustainedEnabled" class="mt-1 text-xs text-slate-400">
                  超限后进入下方冷却期
                </dd>
              </div>
              <div>
                <dt class="mb-1 text-slate-500">超限冷却</dt>
                <dd class="font-medium text-slate-800">{{ form.apiBlockSeconds }} 秒</dd>
                <dd class="mt-1 text-xs text-slate-400">持续限流触发后，冷却期内禁止登录</dd>
              </div>
            </dl>
          </div>
          <div>
            <h3 class="mb-1 text-sm font-medium text-slate-700">二、密码错误锁定</h3>
            <p class="mb-3 text-xs text-slate-400">
              按用户名统计连续密码错误次数，与上方请求频率限流相互独立。
            </p>
            <dl class="grid gap-4 rounded-lg bg-slate-50 p-4 text-sm ring-1 ring-slate-100 sm:grid-cols-2">
              <div>
                <dt class="mb-1 text-slate-500">连续失败次数</dt>
                <dd class="font-medium text-slate-800">{{ form.apiMaxFailedAttempts }} 次</dd>
              </div>
              <div>
                <dt class="mb-1 text-slate-500">锁定时长</dt>
                <dd class="font-medium text-slate-800">{{ form.apiLockDurationSeconds }} 秒</dd>
                <dd class="mt-1 text-xs text-slate-400">达到失败次数后，账户锁定上述时长</dd>
              </div>
            </dl>
          </div>
        </div>
      </NCard>
    </template>

    <!-- 编辑模式 -->
    <template v-else>
      <NCard size="small" title="全局设置">
        <div class="grid max-w-3xl gap-4 sm:grid-cols-2">
          <div>
            <div class="mb-1 text-sm text-slate-600">启用限流</div>
            <NSwitch v-model:value="draft.enabled" />
            <p class="mt-1 text-xs text-slate-400">关闭后 Web / API 登录均不限流</p>
          </div>
          <div>
            <div class="mb-1 text-sm text-slate-600">Redis 异常时</div>
            <NSwitch v-model:value="draft.failOpen" />
            <p class="mt-1 text-xs text-slate-400">
              {{ draft.failOpen ? '放行（failOpen）' : '拒绝（failClose）' }}；运行时计数依赖 Redis，生产建议保持放行
            </p>
          </div>
        </div>
      </NCard>

      <NCard size="small">
        <template #header>
          <div class="flex flex-wrap items-center justify-between gap-3">
            <span class="font-semibold">Web 管理端登录</span>
            <div class="flex items-center gap-2 text-sm">
              <span class="text-slate-500">渠道开关</span>
              <NSwitch v-model:value="draft.webEnabled" size="small" />
            </div>
          </div>
        </template>

        <div class="space-y-5">
          <div class="space-y-4 rounded-xl border border-slate-200 p-5">
            <div>
              <h3 class="text-sm font-medium text-slate-800">一、请求频率限流</h3>
              <p class="mt-1 text-xs text-slate-400">
                按 IP + 用户名统计登录请求。突发防连点；持续防高频；冷却仅在持续限流触发后生效。
              </p>
            </div>
            <div class="grid gap-4 sm:grid-cols-2">
              <div class="space-y-3 rounded-lg bg-slate-50 p-4 ring-1 ring-slate-100">
                <div class="flex items-center justify-between">
                  <span class="text-sm font-medium text-slate-700">突发限流</span>
                  <NSwitch v-model:value="draft.webBurstEnabled" size="small" />
                </div>
                <div class="flex flex-wrap items-center gap-2 text-sm">
                  <NInputNumber v-model:value="draft.webBurstLimit" :min="1" class="w-28" />
                  <span class="text-slate-500">次 /</span>
                  <NInputNumber v-model:value="draft.webBurstWindowSeconds" :min="1" class="w-28" />
                  <span class="text-slate-500">秒</span>
                </div>
                <p class="text-xs text-slate-400">超限时立即拒绝，不进入冷却</p>
              </div>
              <div class="space-y-3 rounded-lg bg-slate-50 p-4 ring-1 ring-slate-100">
                <div class="flex items-center justify-between">
                  <span class="text-sm font-medium text-slate-700">持续限流</span>
                  <NSwitch v-model:value="draft.webSustainedEnabled" size="small" />
                </div>
                <div class="flex flex-wrap items-center gap-2 text-sm">
                  <NInputNumber v-model:value="draft.webSustainedLimit" :min="1" class="w-28" />
                  <span class="text-slate-500">次 /</span>
                  <NInputNumber v-model:value="draft.webSustainedWindowSeconds" :min="1" class="w-28" />
                  <span class="text-slate-500">秒</span>
                </div>
                <p class="text-xs text-slate-400">超限后进入下方冷却期</p>
              </div>
            </div>
            <div class="max-w-xs">
              <div class="mb-1 text-sm text-slate-600">超限冷却（秒）</div>
              <NInputNumber v-model:value="draft.webBlockSeconds" :min="1" class="w-full" />
              <p class="mt-1 text-xs text-slate-400">持续限流触发后，该 IP+用户名在冷却期内禁止登录</p>
            </div>
          </div>

          <div class="space-y-4 rounded-xl border border-slate-200 p-5">
            <div>
              <h3 class="text-sm font-medium text-slate-800">二、密码错误锁定</h3>
              <p class="mt-1 text-xs text-slate-400">
                按用户名统计连续密码错误，与请求频率限流无关。登录成功后失败计数清零。
              </p>
            </div>
            <div class="grid gap-4 sm:grid-cols-2">
              <div>
                <div class="mb-1 text-sm text-slate-600">连续失败次数</div>
                <NInputNumber v-model:value="draft.webMaxFailedAttempts" :min="1" class="w-full" />
                <p class="mt-1 text-xs text-slate-400">连续输错密码达到此次数后锁定账户</p>
              </div>
              <div>
                <div class="mb-1 text-sm text-slate-600">锁定时长（秒）</div>
                <NInputNumber v-model:value="draft.webLockDurationSeconds" :min="1" class="w-full" />
                <p class="mt-1 text-xs text-slate-400">锁定期间该用户名无法登录</p>
              </div>
            </div>
          </div>
        </div>
      </NCard>

      <NCard size="small">
        <template #header>
          <div class="flex flex-wrap items-center justify-between gap-3">
            <span class="font-semibold">API 登录</span>
            <div class="flex items-center gap-2 text-sm">
              <span class="text-slate-500">渠道开关</span>
              <NSwitch v-model:value="draft.apiEnabled" size="small" />
            </div>
          </div>
        </template>

        <div class="space-y-5">
          <div class="space-y-4 rounded-xl border border-slate-200 p-5">
            <div>
              <h3 class="text-sm font-medium text-slate-800">一、请求频率限流</h3>
              <p class="mt-1 text-xs text-slate-400">
                按 IP + 用户名统计登录请求。突发防连点；持续防高频；冷却仅在持续限流触发后生效。
              </p>
            </div>
            <div class="grid gap-4 sm:grid-cols-2">
              <div class="space-y-3 rounded-lg bg-slate-50 p-4 ring-1 ring-slate-100">
                <div class="flex items-center justify-between">
                  <span class="text-sm font-medium text-slate-700">突发限流</span>
                  <NSwitch v-model:value="draft.apiBurstEnabled" size="small" />
                </div>
                <div class="flex flex-wrap items-center gap-2 text-sm">
                  <NInputNumber v-model:value="draft.apiBurstLimit" :min="1" class="w-28" />
                  <span class="text-slate-500">次 /</span>
                  <NInputNumber v-model:value="draft.apiBurstWindowSeconds" :min="1" class="w-28" />
                  <span class="text-slate-500">秒</span>
                </div>
                <p class="text-xs text-slate-400">超限时立即拒绝，不进入冷却</p>
              </div>
              <div class="space-y-3 rounded-lg bg-slate-50 p-4 ring-1 ring-slate-100">
                <div class="flex items-center justify-between">
                  <span class="text-sm font-medium text-slate-700">持续限流</span>
                  <NSwitch v-model:value="draft.apiSustainedEnabled" size="small" />
                </div>
                <div class="flex flex-wrap items-center gap-2 text-sm">
                  <NInputNumber v-model:value="draft.apiSustainedLimit" :min="1" class="w-28" />
                  <span class="text-slate-500">次 /</span>
                  <NInputNumber v-model:value="draft.apiSustainedWindowSeconds" :min="1" class="w-28" />
                  <span class="text-slate-500">秒</span>
                </div>
                <p class="text-xs text-slate-400">超限后进入下方冷却期</p>
              </div>
            </div>
            <div class="max-w-xs">
              <div class="mb-1 text-sm text-slate-600">超限冷却（秒）</div>
              <NInputNumber v-model:value="draft.apiBlockSeconds" :min="1" class="w-full" />
              <p class="mt-1 text-xs text-slate-400">持续限流触发后，该 IP+用户名在冷却期内禁止登录</p>
            </div>
          </div>

          <div class="space-y-4 rounded-xl border border-slate-200 p-5">
            <div>
              <h3 class="text-sm font-medium text-slate-800">二、密码错误锁定</h3>
              <p class="mt-1 text-xs text-slate-400">
                按用户名统计连续密码错误，与请求频率限流无关。登录成功后失败计数清零。
              </p>
            </div>
            <div class="grid gap-4 sm:grid-cols-2">
              <div>
                <div class="mb-1 text-sm text-slate-600">连续失败次数</div>
                <NInputNumber v-model:value="draft.apiMaxFailedAttempts" :min="1" class="w-full" />
                <p class="mt-1 text-xs text-slate-400">连续输错密码达到此次数后锁定账户</p>
              </div>
              <div>
                <div class="mb-1 text-sm text-slate-600">锁定时长（秒）</div>
                <NInputNumber v-model:value="draft.apiLockDurationSeconds" :min="1" class="w-full" />
                <p class="mt-1 text-xs text-slate-400">锁定期间该用户名无法登录</p>
              </div>
            </div>
          </div>
        </div>
      </NCard>

      <div class="flex justify-end gap-3 rounded-xl bg-white px-5 py-4 ring-1 ring-slate-200/80">
        <NButton @click="cancelEdit">取消</NButton>
        <NButton type="primary" :loading="saving" @click="onSave">
          <template #icon><NIcon><SaveOutline /></NIcon></template>
          保存配置
        </NButton>
      </div>
    </template>
  </div>
</template>
