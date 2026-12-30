<template>
  <view class="page">
    <view v-if="loading" class="card card-list"><xr-state type="loading" /></view>
    <xr-state v-else-if="loadError" type="error" title="加载失败" :desc="loadError" action="重新加载" @action="load" />
    <xr-state v-else-if="!allowed" icon="lock" title="暂无修改资料的权限" desc="如需修改，请联系管理员" />
    <template v-else>
      <view class="card">
        <xr-notice type="error" :text="error" />
        <xr-field v-model="form.realName" label="姓名" required icon="user" placeholder="请输入姓名" :maxlength="50" />
        <xr-field v-model="form.email" label="邮箱" required icon="mail" placeholder="请输入邮箱" :maxlength="100" />
        <xr-field v-model="form.phone" label="电话" icon="phone" placeholder="选填" :maxlength="20" />
        <xr-field v-model="form.position" label="职位" icon="briefcase" placeholder="选填" :maxlength="100" />
      </view>
      <button class="btn btn-block" hover-class="btn-pressed" :loading="saving" :disabled="saving" @click="save">保存</button>
    </template>
  </view>
</template>

<script setup>
import { computed, reactive, ref } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { updateProfile } from '@/api/user'
import { requireLogin } from '@/composables/useAuthGuard'
import { PERMISSIONS, useUserStore } from '@/store/user'
import { toast } from '@/utils/feedback'
import { isEmail } from '@/utils/format'
import { ROUTES, back } from '@/utils/nav'
import { isHandledError } from '@/utils/request'

const user = useUserStore()
const form = reactive({ realName: '', email: '', phone: '', position: '' })
const loading = ref(true)
const loadError = ref('')
const error = ref('')
const saving = ref(false)
const allowed = computed(() => user.can(PERMISSIONS.profileRead) && user.can(PERMISSIONS.profileUpdate))

async function load() {
  loading.value = true
  loadError.value = ''
  try {
    const u = (await user.ensureLoaded()) || {}
    Object.keys(form).forEach((k) => {
      form[k] = u[k] || ''
    })
  } catch (e) {
    if (isHandledError(e)) return
    loadError.value = e.message
  }
  loading.value = false
}

async function save() {
  if (saving.value) return
  const data = {}
  Object.keys(form).forEach((k) => {
    data[k] = form[k].trim()
  })
  if (!data.realName) error.value = '请输入姓名'
  else if (!data.email) error.value = '请输入邮箱'
  else if (!isEmail(data.email)) error.value = '邮箱格式不正确'
  else if (data.phone && !/^[0-9+\-() ]{5,20}$/.test(data.phone)) error.value = '电话格式不正确'
  else error.value = ''
  if (error.value) return

  saving.value = true
  try {
    user.setProfile(await updateProfile(data))
    toast('已保存', 'success')
    setTimeout(back, 800)
  } catch (e) {
    saving.value = false
    if (!isHandledError(e)) error.value = e.message
  }
}

onLoad(() => {
  if (requireLogin(ROUTES.profileEdit)) load()
})
</script>
