<script setup lang="ts">
import { NCard, NResult } from 'naive-ui'
import { useRoute } from 'vue-router'

const route = useRoute()
</script>

<template>
  <NCard>
    <NResult
      status="info"
      :title="String(route.meta.title || '功能建设中')"
      description="该模块将与旧管理端功能对齐后接入。当前迭代优先完成登录壳层与用户管理。"
    />
  </NCard>
</template>
