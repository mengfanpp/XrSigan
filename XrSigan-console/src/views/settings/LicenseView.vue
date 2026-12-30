<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { NAlert, NButton, NCard, NIcon, NInput, NTag, useMessage } from 'naive-ui'
import { CopyOutline, RefreshOutline } from '@vicons/ionicons5'
import { useLicenseStore } from '@/stores/license'
import { formatLicenseDate, licenseExpiryMessage } from '@/utils/license'

const message = useMessage()
const license = useLicenseStore()
const loading = ref(false)
const saving = ref(false)
const content = ref('')
const renewError = ref('')

const info = computed(() => license.info)

const status = computed<{ label: string; type: 'success' | 'warning' | 'error' }>(() => {
  if (!info.value?.valid) return { label: '无效', type: 'error' }
  if (info.value.critical) return { label: '即将到期', type: 'error' }
  if (info.value.expiringSoon) return { label: '即将到期', type: 'warning' }
  return { label: '有效', type: 'success' }
})

const fields = computed(() => {
  const v = info.value
  if (!v) return []
  return [
    { label: '客户名称', value: v.customerName || '—' },
    { label: '授权编号', value: v.licenseId || '—' },
    ...(v.appName ? [{ label: '授权产品', value: v.appName }] : []),
    { label: '签发时间', value: formatLicenseDate(v.issuedAt, true) },
    { label: '到期时间', value: v.perpetual ? '永久有效' : formatLicenseDate(v.expiresAt, true) },
    { label: '剩余天数', value: v.perpetual ? '不限' : `${v.remainingDays ?? 0} 天` },
  ]
})

async function load() {
  loading.value = true
  try {
    await license.refresh()
  } catch (e) {
    message.error(e instanceof Error ? e.message : '加载失败')
  } finally {
    loading.value = false
  }
}

async function copyFingerprint() {
  const text = info.value?.fingerprint
  if (!text) return
  try {
    if (navigator.clipboard && window.isSecureContext) {
      await navigator.clipboard.writeText(text)
    } else {
      // 内网 HTTP 部署下没有 Clipboard API
      const area = document.createElement('textarea')
      area.value = text
      area.style.position = 'fixed'
      area.style.opacity = '0'
      document.body.appendChild(area)
      area.select()
      const copied = document.execCommand('copy')
      area.remove()
      if (!copied) throw new Error('copy failed')
    }
    message.success('已复制本机指纹')
  } catch {
    message.warning('复制失败，请手动选中复制')
  }
}

async function onRenew() {
  const value = content.value.trim()
  if (!value) {
    renewError.value = '请粘贴授权内容'
    return
  }
  saving.value = true
  renewError.value = ''
  try {
    await license.renew(value)
    content.value = ''
    message.success('授权已更新')
  } catch (e) {
    renewError.value = e instanceof Error ? e.message : '授权更新失败'
  } finally {
    saving.value = false
  }
}

onMounted(() => void load())
</script>

<template>
  <div v-if="info" class="mx-auto w-full max-w-6xl space-y-5">
    <NAlert v-if="info.expiringSoon" :type="info.critical ? 'error' : 'warning'">
      {{ licenseExpiryMessage(info.expiresAt, info.remainingDays) }}。到期后系统将暂停使用。
    </NAlert>

    <NCard size="small" title="当前授权">
      <template #header-extra>
        <NButton size="small" quaternary :loading="loading" @click="load">
          <template #icon><NIcon><RefreshOutline /></NIcon></template>
          刷新
        </NButton>
      </template>
      <dl class="grid grid-cols-1 gap-x-8 gap-y-4 px-2 py-2 text-sm sm:grid-cols-2">
        <div class="flex items-center gap-4">
          <dt class="w-20 shrink-0 text-slate-500">授权状态</dt>
          <dd><NTag size="small" :type="status.type" :bordered="false">{{ status.label }}</NTag></dd>
        </div>
        <div v-for="f in fields" :key="f.label" class="flex items-center gap-4">
          <dt class="w-20 shrink-0 text-slate-500">{{ f.label }}</dt>
          <dd class="min-w-0 break-all text-slate-800">{{ f.value }}</dd>
        </div>
      </dl>
    </NCard>

    <NCard size="small" title="更新授权">
      <div class="space-y-4 px-2 py-2 text-sm">
        <div class="space-y-2">
          <p class="text-slate-500">续期时请把本机指纹发给授权提供方，获取新的授权文件。</p>
          <div class="flex items-start gap-3 rounded-md bg-slate-50 px-3 py-2 ring-1 ring-slate-200">
            <span class="shrink-0 text-slate-500">本机指纹</span>
            <code class="min-w-0 flex-1 break-all text-slate-700 select-all">{{ info.fingerprint || '—' }}</code>
            <NButton size="tiny" :disabled="!info.fingerprint" @click="copyFingerprint">
              <template #icon><NIcon><CopyOutline /></NIcon></template>
              复制
            </NButton>
          </div>
        </div>

        <template v-if="info.canRenew">
          <NInput
            v-model:value="content"
            type="textarea"
            :rows="6"
            placeholder="在此粘贴新的授权内容（JSON）"
            :status="renewError ? 'error' : undefined"
            @update:value="renewError = ''"
          />
          <NAlert v-if="renewError" type="error">{{ renewError }}</NAlert>
          <div class="flex items-center justify-between gap-3">
            <span class="text-xs text-slate-400">更新成功后立即生效，无需重启服务；校验失败时继续使用当前授权。</span>
            <NButton type="primary" :loading="saving" @click="onRenew">更新授权</NButton>
          </div>
        </template>
        <p v-else class="text-slate-400">更新授权需要“更新系统配置”权限。</p>
      </div>
    </NCard>
  </div>
</template>
