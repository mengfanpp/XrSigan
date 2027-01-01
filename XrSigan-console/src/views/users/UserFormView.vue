<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import {
  NButton,
  NCard,
  NCheckbox,
  NCheckboxGroup,
  NForm,
  NFormItem,
  NIcon,
  NInput,
  NRadio,
  NRadioGroup,
  NSpace,
  useMessage,
} from 'naive-ui'
import { ArrowBackOutline, SaveOutline } from '@vicons/ionicons5'
import { createUser, fetchUser, fetchUserMeta, updateUser } from '@/api/users'
import { fetchOrganizationOptions, type AdminOrganization } from '@/api/organizations'
import type { UserMeta } from '@/types/admin'
import OrgTreePicker from '@/components/OrgTreePicker.vue'

const route = useRoute()
const router = useRouter()
const message = useMessage()

const editingId = computed(() => (typeof route.params.id === 'string' ? route.params.id : ''))
const isEdit = computed(() => Boolean(editingId.value))
const loading = ref(false)
const saving = ref(false)
const meta = ref<UserMeta | null>(null)
const orgTree = ref<AdminOrganization[]>([])
const orgDisplayName = ref<string | null>(null)

const form = reactive({
  username: '',
  password: '',
  email: '',
  realName: '',
  phone: '',
  gender: null as number | null,
  position: '',
  status: 0,
  organizationId: null as string | null,
  roleIds: [] as string[],
})

async function load() {
  loading.value = true
  try {
    const [metaData, options] = await Promise.all([fetchUserMeta(), fetchOrganizationOptions()])
    meta.value = metaData
    orgTree.value = (options || []).map((item) => ({ id: item.id, name: item.name }))
    if (isEdit.value) {
      const user = await fetchUser(editingId.value)
      form.username = user.username
      form.email = user.email || ''
      form.realName = user.realName || ''
      form.phone = user.phone || ''
      form.gender = user.gender ?? null
      form.position = user.position || ''
      form.status = user.status ?? 0
      form.organizationId = user.organizationId || null
      form.roleIds = user.roleIds || []
      form.password = ''
      orgDisplayName.value = user.organizationDisplayName || null
    }
  } catch (e) {
    message.error(e instanceof Error ? e.message : '加载失败')
  } finally {
    loading.value = false
  }
}

async function onSubmit() {
  if (!form.username.trim() || !form.email.trim() || !form.realName.trim()) {
    message.warning('请填写用户名、邮箱和真实姓名')
    return
  }
  if (!isEdit.value && !form.password) {
    message.warning('请设置初始密码')
    return
  }
  saving.value = true
  try {
    const payload = {
      username: form.username.trim(),
      password: form.password || undefined,
      email: form.email.trim(),
      realName: form.realName.trim(),
      phone: form.phone || undefined,
      gender: form.gender,
      position: form.position || undefined,
      status: form.status,
      organizationId: form.organizationId,
      roleIds: form.roleIds,
    }
    if (isEdit.value) {
      await updateUser(editingId.value, payload)
      message.success('用户已更新')
    } else {
      await createUser(payload)
      message.success('用户已创建')
    }
    await router.push({ name: 'users' })
  } catch (e) {
    message.error(e instanceof Error ? e.message : '保存失败')
  } finally {
    saving.value = false
  }
}

onMounted(() => void load())
</script>

<template>
  <div class="mx-auto w-full max-w-6xl space-y-4">
    <NCard size="small" :loading="loading" content-style="padding: 0">
      <div class="border-b border-slate-100 px-6 py-5 md:px-8">
        <div class="text-base font-medium text-slate-800">基本信息</div>
      </div>

      <NForm
        label-placement="top"
        class="px-6 py-5 md:px-8"
        @submit.prevent="onSubmit"
      >
        <div class="grid gap-x-6 gap-y-1 md:grid-cols-2">
          <NFormItem label="用户名" required>
            <NInput
              v-model:value="form.username"
              :disabled="isEdit"
              placeholder="3-50 个字符"
            />
            <template #feedback>
              <span class="text-slate-400">登录用账号，创建后不可修改</span>
            </template>
          </NFormItem>
          <NFormItem label="邮箱" required>
            <NInput v-model:value="form.email" placeholder="请输入邮箱" />
          </NFormItem>
          <NFormItem label="真实姓名" required>
            <NInput v-model:value="form.realName" placeholder="请输入真实姓名" />
          </NFormItem>
          <NFormItem label="手机号">
            <NInput v-model:value="form.phone" placeholder="请输入手机号" />
          </NFormItem>
          <NFormItem label="性别">
            <NRadioGroup v-model:value="form.gender">
              <NSpace>
                <NRadio :value="0">女</NRadio>
                <NRadio :value="1">男</NRadio>
              </NSpace>
            </NRadioGroup>
          </NFormItem>
          <NFormItem label="职位">
            <NInput v-model:value="form.position" placeholder="请输入职位" />
          </NFormItem>
        </div>

        <NFormItem label="组织机构">
          <OrgTreePicker
            v-model="form.organizationId"
            v-model:display-name="orgDisplayName"
            :tree="orgTree"
            placeholder="请选择组织机构"
          />
          <template #feedback>
            <span class="text-slate-400">点击选择用户所属组织</span>
          </template>
        </NFormItem>

        <NFormItem :label="isEdit ? '新密码' : '密码'" :required="!isEdit">
          <NInput
            v-model:value="form.password"
            type="password"
            show-password-on="click"
            :placeholder="
              isEdit
                ? '留空则不修改'
                : meta?.passwordHint || '请按系统密码策略设置密码'
            "
          />
          <template #feedback>
            <span class="text-slate-400">
              {{
                isEdit
                  ? '留空则不修改密码'
                  : meta?.passwordHint || '请按系统密码策略设置密码'
              }}
            </span>
          </template>
        </NFormItem>

        <NFormItem label="角色">
          <div class="w-full rounded-lg border border-slate-200 bg-slate-50/80 p-3">
            <div v-if="!(meta?.roles || []).length" class="py-4 text-center text-sm text-slate-400">
              暂无可选角色
            </div>
            <NCheckboxGroup v-else v-model:value="form.roleIds" class="w-full !flex !flex-col gap-1">
              <div
                v-for="role in meta?.roles || []"
                :key="role.id"
                class="rounded-md px-2 py-1.5 hover:bg-white"
              >
                <NCheckbox :value="role.id">
                  <div class="ml-1">
                    <div class="text-sm font-medium text-slate-800">{{ role.name }}</div>
                    <div v-if="role.description" class="text-xs font-normal text-slate-500">
                      {{ role.description }}
                    </div>
                  </div>
                </NCheckbox>
              </div>
            </NCheckboxGroup>
          </div>
          <template #feedback>
            <span class="text-slate-400">可多选，用户将拥有所选角色的全部权限</span>
          </template>
        </NFormItem>

        <NFormItem label="状态" required>
          <NRadioGroup v-model:value="form.status">
            <NSpace>
              <NRadio :value="0">启用</NRadio>
              <NRadio :value="-10">禁用</NRadio>
            </NSpace>
          </NRadioGroup>
        </NFormItem>
      </NForm>

      <div class="flex justify-end gap-3 border-t border-slate-100 bg-slate-50/80 px-6 py-4 md:px-8">
        <NButton @click="router.push({ name: 'users' })">
          <template #icon><NIcon><ArrowBackOutline /></NIcon></template>
          取消
        </NButton>
        <NButton type="primary" :loading="saving" @click="onSubmit">
          <template #icon><NIcon><SaveOutline /></NIcon></template>
          {{ isEdit ? '保存' : '保存用户' }}
        </NButton>
      </div>
    </NCard>
  </div>
</template>
