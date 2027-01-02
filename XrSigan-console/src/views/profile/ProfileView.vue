<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute } from 'vue-router'
import {
  NButton,
  NCard,
  NDescriptions,
  NDescriptionsItem,
  NForm,
  NFormItem,
  NIcon,
  NInput,
  NSpace,
  NAlert,
  NTag,
  useMessage,
} from 'naive-ui'
import { KeyOutline, CreateOutline, SaveOutline } from '@vicons/ionicons5'
import {
  changePassword,
  fetchProfile,
  fetchProfileMeta,
  updateProfile,
  type AdminProfile,
  type ProfileMeta,
} from '@/api/profile'
import { useAppStore } from '@/stores/app'
import { useAuthStore } from '@/stores/auth'

const message = useMessage()
const auth = useAuthStore()
const app = useAppStore()
const route = useRoute()
const passwordExpired = computed(() => app.passwordExpired || route.query.expired === 'true')

const loading = ref(false)
const saving = ref(false)
const changingPassword = ref(false)
const editing = ref(false)
const showPasswordForm = ref(false)
const profile = ref<AdminProfile | null>(null)
const meta = ref<ProfileMeta | null>(null)

const editForm = reactive({
  realName: '',
  email: '',
  phone: '',
  position: '',
})

const passwordForm = reactive({
  currentPassword: '',
  newPassword: '',
  confirmPassword: '',
})

const statusLabel = computed(() => {
  const s = profile.value?.status
  if (s === 0) return { text: '启用', type: 'success' as const }
  if (s === -10) return { text: '禁用', type: 'warning' as const }
  if (s === -1) return { text: '已删除', type: 'default' as const }
  return { text: '未知', type: 'default' as const }
})

function formatDateTime(value?: string) {
  if (!value) return '—'
  return value.replace('T', ' ').slice(0, 16)
}

async function load() {
  loading.value = true
  try {
    const [p, m] = await Promise.all([fetchProfile(), fetchProfileMeta()])
    profile.value = p
    meta.value = m
  } catch (e) {
    message.error(e instanceof Error ? e.message : '加载失败')
  } finally {
    loading.value = false
  }
}

function startEdit() {
  if (!profile.value) return
  editForm.realName = profile.value.realName || ''
  editForm.email = profile.value.email || ''
  editForm.phone = profile.value.phone || ''
  editForm.position = profile.value.position || ''
  editing.value = true
  showPasswordForm.value = false
}

function cancelEdit() {
  editing.value = false
}

function openPasswordForm() {
  passwordForm.currentPassword = ''
  passwordForm.newPassword = ''
  passwordForm.confirmPassword = ''
  showPasswordForm.value = true
  editing.value = false
}

function cancelPassword() {
  showPasswordForm.value = false
}

async function onSaveProfile() {
  if (!editForm.realName.trim() || !editForm.email.trim()) {
    message.warning('请填写真实姓名和邮箱')
    return
  }
  saving.value = true
  try {
    profile.value = await updateProfile({
      realName: editForm.realName.trim(),
      email: editForm.email.trim(),
      phone: editForm.phone.trim() || undefined,
      position: editForm.position.trim() || undefined,
    })
    if (auth.user) {
      auth.user.realName = profile.value.realName
      auth.user.email = profile.value.email
      auth.user.phone = profile.value.phone
      localStorage.setItem('ws_admin_user', JSON.stringify(auth.user))
    }
    editing.value = false
    message.success('个人资料已更新')
  } catch (e) {
    message.error(e instanceof Error ? e.message : '保存失败')
  } finally {
    saving.value = false
  }
}

async function onChangePassword() {
  if (!passwordForm.currentPassword || !passwordForm.newPassword || !passwordForm.confirmPassword) {
    message.warning('请填写完整密码信息')
    return
  }
  if (passwordForm.newPassword !== passwordForm.confirmPassword) {
    message.warning('两次输入的新密码不一致')
    return
  }
  const minLen = meta.value?.passwordMinLength || 6
  if (passwordForm.newPassword.length < minLen) {
    message.warning(meta.value?.passwordHint || `密码长度至少 ${minLen} 位`)
    return
  }
  changingPassword.value = true
  try {
    await changePassword({ ...passwordForm })
    const wasExpired = passwordExpired.value
    app.passwordExpired = false
    try {
      await app.loadBootstrap()
    } catch {
      /* 密码已经改成功。bootstrap 失败时先清掉过期标记，避免继续被拦在资料页 */
    }
    message.success('密码修改成功')
    showPasswordForm.value = false
    if (wasExpired && !app.passwordExpired) {
      const { default: router } = await import('@/router')
      await router.replace(app.homePath())
    }
  } catch (e) {
    message.error(e instanceof Error ? e.message : '修改密码失败')
  } finally {
    changingPassword.value = false
  }
}

onMounted(() => {
  void load()
  if (passwordExpired.value) {
    openPasswordForm()
  }
})
</script>

<template>
  <div class="mx-auto w-full max-w-6xl space-y-5">
    <NAlert v-if="passwordExpired" type="warning" title="密码已过期">
      请先修改密码后再继续使用系统。
    </NAlert>
    <NCard size="small" :loading="loading">
      <div
        v-if="!editing && !showPasswordForm"
        class="mb-4 flex justify-end"
      >
        <NSpace>
          <NButton v-if="!passwordExpired" type="primary" secondary @click="startEdit">
            <template #icon><NIcon><CreateOutline /></NIcon></template>
            编辑资料
          </NButton>
          <NButton v-if="!passwordExpired" @click="openPasswordForm">
            <template #icon><NIcon><KeyOutline /></NIcon></template>
            修改密码
          </NButton>
        </NSpace>
      </div>

      <template v-if="profile && !editing && !showPasswordForm">
        <NDescriptions label-placement="left" :column="2" bordered size="small">
          <NDescriptionsItem label="用户名">{{ profile.username }}</NDescriptionsItem>
          <NDescriptionsItem label="真实姓名">{{ profile.realName || '—' }}</NDescriptionsItem>
          <NDescriptionsItem label="邮箱">{{ profile.email || '—' }}</NDescriptionsItem>
          <NDescriptionsItem label="电话">{{ profile.phone || '—' }}</NDescriptionsItem>
          <NDescriptionsItem label="组织机构">
            {{ profile.organizationDisplayName || '未分配' }}
          </NDescriptionsItem>
          <NDescriptionsItem label="职位">{{ profile.position || '—' }}</NDescriptionsItem>
          <NDescriptionsItem label="状态">
            <NTag size="small" :type="statusLabel.type" :bordered="false">{{ statusLabel.text }}</NTag>
          </NDescriptionsItem>
          <NDescriptionsItem label="创建时间">{{ formatDateTime(profile.createdAt) }}</NDescriptionsItem>
          <NDescriptionsItem label="最后更新">{{ formatDateTime(profile.updatedAt) }}</NDescriptionsItem>
          <NDescriptionsItem label="角色权限" :span="2">
            <div class="flex flex-wrap gap-2">
              <NTag
                v-for="name in profile.roleNames || []"
                :key="name"
                size="small"
                type="info"
                :bordered="false"
              >
                {{ name }}
              </NTag>
              <span v-if="!(profile.roleNames && profile.roleNames.length)" class="text-slate-400">无角色</span>
            </div>
          </NDescriptionsItem>
        </NDescriptions>
      </template>

      <template v-else-if="editing">
        <NForm label-placement="top" class="max-w-xl">
          <NFormItem label="用户名">
            <NInput :value="profile?.username" disabled />
            <template #feedback>
              <span class="text-xs text-slate-400">用户名不可修改</span>
            </template>
          </NFormItem>
          <NFormItem label="真实姓名" required>
            <NInput v-model:value="editForm.realName" placeholder="真实姓名" />
          </NFormItem>
          <NFormItem label="邮箱" required>
            <NInput v-model:value="editForm.email" placeholder="邮箱" />
          </NFormItem>
          <NFormItem label="电话">
            <NInput v-model:value="editForm.phone" placeholder="电话" />
          </NFormItem>
          <NFormItem label="职位">
            <NInput v-model:value="editForm.position" placeholder="职位" />
          </NFormItem>
          <NFormItem label="组织机构">
            <NInput :value="profile?.organizationDisplayName || '未分配'" disabled />
          </NFormItem>
        </NForm>
        <div class="mt-2 flex justify-end gap-2">
          <NButton @click="cancelEdit">取消</NButton>
          <NButton type="primary" :loading="saving" @click="onSaveProfile">
            <template #icon><NIcon><SaveOutline /></NIcon></template>
            保存
          </NButton>
        </div>
      </template>

      <template v-else-if="showPasswordForm">
        <NForm label-placement="top" class="max-w-md">
          <NFormItem label="当前密码" required>
            <NInput
              v-model:value="passwordForm.currentPassword"
              type="password"
              show-password-on="click"
              autocomplete="current-password"
              placeholder="请输入当前密码"
            />
          </NFormItem>
          <NFormItem label="新密码" required>
            <div class="w-full">
              <NInput
                v-model:value="passwordForm.newPassword"
                type="password"
                show-password-on="click"
                autocomplete="new-password"
                placeholder="请输入新密码"
              />
              <p class="mt-1 text-xs leading-5 text-slate-400">
                {{ meta?.passwordHint || '请按系统密码策略设置' }}
              </p>
            </div>
          </NFormItem>
          <NFormItem label="确认新密码" required>
            <NInput
              v-model:value="passwordForm.confirmPassword"
              type="password"
              show-password-on="click"
              autocomplete="new-password"
              placeholder="请再次输入新密码"
            />
          </NFormItem>
        </NForm>
        <div class="mt-2 flex justify-end gap-2">
          <NButton v-if="!passwordExpired" @click="cancelPassword">取消</NButton>
          <NButton type="primary" :loading="changingPassword" @click="onChangePassword">
            <template #icon><NIcon><KeyOutline /></NIcon></template>
            确认修改
          </NButton>
        </div>
      </template>
    </NCard>
  </div>
</template>
