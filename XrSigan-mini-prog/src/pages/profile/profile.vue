<template>
  <view class="page">
    <view v-if="loading && !user.ready" class="card card-list"><xr-state type="loading" :rows="5" /></view>
    <xr-state v-else-if="error && !user.ready" type="error" title="加载失败" :desc="error" action="重新加载" @action="load" />
    <template v-else-if="user.user">
      <view class="head">
        <view class="head-avatar">{{ user.initialChar }}</view>
        <view class="head-name">{{ user.displayName }}</view>
        <view v-if="user.roles.length" class="head-tags">
          <text v-for="r in user.roles" :key="r" class="tag head-tag">{{ r }}</text>
        </view>
      </view>

      <view class="group-title">基本信息</view>
      <view class="card card-list">
        <xr-cell title="用户名" :value="user.user.username" strong />
        <xr-cell title="姓名" :value="user.user.realName || '未填写'" :strong="!!user.user.realName" />
        <xr-cell title="邮箱" :value="user.user.email || '未填写'" :strong="!!user.user.email" />
        <xr-cell title="电话" :value="user.user.phone || '未填写'" :strong="!!user.user.phone" last />
      </view>

      <view class="group-title">组织信息</view>
      <view class="card card-list">
        <xr-cell title="所属组织" :value="user.organization || '未分配'" :strong="!!user.organization" :last="!full" />
        <template v-if="full">
          <xr-cell title="职位" :value="user.user.position || '未填写'" :strong="!!user.user.position" />
          <xr-cell title="角色" :value="user.roles.join('、') || '未分配'" :strong="user.roles.length > 0" />
          <xr-cell title="创建时间" :value="formatDate(user.user.createdAt) || '—'" strong last />
        </template>
      </view>

      <button v-if="canEdit" class="btn btn-block" hover-class="btn-pressed" @click="go(ROUTES.profileEdit)">
        编辑资料
      </button>
    </template>
  </view>
</template>

<script setup>
import { computed, ref } from 'vue'
import { onLoad, onShow } from '@dcloudio/uni-app'
import { requireLogin } from '@/composables/useAuthGuard'
import { PERMISSIONS, useUserStore } from '@/store/user'
import { toastError } from '@/utils/feedback'
import { formatDate } from '@/utils/format'
import { ROUTES, go } from '@/utils/nav'
import { isHandledError } from '@/utils/request'

const user = useUserStore()
const loading = ref(true)
const error = ref('')
const full = computed(() => user.can(PERMISSIONS.profileRead))
// 编辑时要带上职位，所以同时需要读取权限
const canEdit = computed(() => full.value && user.can(PERMISSIONS.profileUpdate))
let allowed = false

async function load() {
  loading.value = true
  error.value = ''
  try {
    await user.load()
  } catch (e) {
    if (isHandledError(e)) return
    error.value = e.message
    if (user.ready) toastError(e)
  }
  loading.value = false
}

onLoad(() => {
  allowed = requireLogin(ROUTES.profile)
})
onShow(() => {
  if (allowed) load()
})
</script>

<style scoped>
.head {
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 24rpx 0 8rpx;
}
.head-avatar {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 144rpx;
  height: 144rpx;
  border-radius: 50%;
  font-size: 60rpx;
  font-weight: 600;
  color: #ffffff;
  background: linear-gradient(135deg, #2563eb, #60a5fa);
  box-shadow: 0 16rpx 36rpx rgba(37, 99, 235, 0.25);
}
.head-name {
  margin-top: 24rpx;
  font-size: 40rpx;
  font-weight: 600;
}
.head-tags {
  display: flex;
  flex-wrap: wrap;
  justify-content: center;
  margin-top: 12rpx;
}
.head-tag {
  margin: 4rpx 6rpx;
  background: #e1ebfd;
}
</style>
