<script setup lang="ts">
import { onMounted, ref } from 'vue'
import {
  NButton,
  NCard,
  NForm,
  NFormItem,
  NIcon,
  NSpace,
  NSwitch,
  NTag,
  useMessage,
} from 'naive-ui'
import { CreateOutline, SaveOutline } from '@vicons/ionicons5'
import { fetchSingleSession, saveSingleSession } from '@/api/settings'

const message = useMessage()
const loading = ref(false)
const saving = ref(false)
const editing = ref(false)
const enabled = ref(false)
const draftEnabled = ref(false)

async function load() {
  loading.value = true
  try {
    const data = await fetchSingleSession()
    enabled.value = data.enabled
  } catch (e) {
    message.error(e instanceof Error ? e.message : '加载失败')
  } finally {
    loading.value = false
  }
}

function startEdit() {
  draftEnabled.value = enabled.value
  editing.value = true
}

function cancelEdit() {
  editing.value = false
}

async function onSave() {
  saving.value = true
  try {
    const data = await saveSingleSession({ enabled: draftEnabled.value })
    enabled.value = data.enabled
    editing.value = false
    message.success('已保存')
  } catch (e) {
    message.error(e instanceof Error ? e.message : '保存失败')
  } finally {
    saving.value = false
  }
}

onMounted(() => void load())
</script>

<template>
  <div class="mx-auto w-full max-w-6xl space-y-5">
    <div class="flex flex-wrap items-start justify-between gap-3">
      <p class="text-sm text-slate-500">
        {{
          editing
            ? '修改后对新登录立即生效；已在线设备在下次请求时校验'
            : '开启后，Web 管理端与移动端各自仅允许一台设备保持登录，互不影响'
        }}
      </p>
      <NSpace v-if="!editing">
        <NButton type="primary" @click="startEdit">
          <template #icon><NIcon><CreateOutline /></NIcon></template>
          编辑配置
        </NButton>
      </NSpace>
    </div>

    <NCard size="small" :loading="loading" content-style="padding: 0">
      <!-- 展示 -->
      <div v-if="!editing" class="px-6 py-5">
        <div class="mb-4 flex items-center gap-3 text-sm">
          <span class="text-slate-500">功能开关</span>
          <NTag size="small" :type="enabled ? 'success' : 'default'" :bordered="false">
            {{ enabled ? '已启用' : '已关闭' }}
          </NTag>
        </div>
        <div class="space-y-2 text-sm text-slate-600">
          <p>启用后，同一渠道内当账号在 B 设备登录时，A 设备上的会话将立即失效：</p>
          <ul class="ml-1 list-inside list-disc space-y-1 text-slate-500">
            <li>Web 管理端：同一账号仅一台浏览器/设备可保持登录</li>
            <li>移动端：同一账号仅一台移动设备可保持登录</li>
            <li>Web 与移动端互不影响，可同时各保持一台设备在线</li>
          </ul>
        </div>
      </div>

      <!-- 编辑 -->
      <div v-else>
        <NForm label-placement="left" label-width="160" class="px-6 py-5">
          <NFormItem label="启用单设备登录限制">
            <NSwitch v-model:value="draftEnabled" />
            <template #feedback>
              <span class="text-slate-400">关闭时不限制并发登录；开启后 Web 与移动端各有一个独立槽位</span>
            </template>
          </NFormItem>
        </NForm>
        <div class="flex justify-end gap-3 border-t border-slate-100 bg-slate-50/80 px-6 py-4">
          <NButton @click="cancelEdit">取消</NButton>
          <NButton type="primary" :loading="saving" @click="onSave">
            <template #icon><NIcon><SaveOutline /></NIcon></template>
            保存配置
          </NButton>
        </div>
      </div>
    </NCard>
  </div>
</template>
