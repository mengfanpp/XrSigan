<script setup lang="ts">
import { computed, h, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import {
  NAvatar,
  NBreadcrumb,
  NBreadcrumbItem,
  NButton,
  NDropdown,
  NIcon,
  NLayout,
  NLayoutContent,
  NLayoutHeader,
  NLayoutSider,
  NMenu,
  type DropdownOption,
  type MenuOption,
} from 'naive-ui'
import {
  BusinessOutline,
  ChevronDownOutline,
  CloudUploadOutline,
  DocumentTextOutline,
  FlagOutline,
  GridOutline,
  HelpCircleOutline,
  HomeOutline,
  ImagesOutline,
  KeyOutline,
  LinkOutline,
  ListOutline,
  LogOutOutline,
  MapOutline,
  MenuOutline,
  NewspaperOutline,
  OpenOutline,
  PeopleOutline,
  PersonOutline,
  PricetagOutline,
  RibbonOutline,
  SettingsOutline,
  ShieldCheckmarkOutline,
  SparklesOutline,
} from '@vicons/ionicons5'
import { useAuthStore } from '@/stores/auth'
import { useAppStore } from '@/stores/app'
import { useLicenseStore } from '@/stores/license'
import LicenseNotice from '@/components/LicenseNotice.vue'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
const app = useAppStore()
const license = useLicenseStore()
const collapsed = ref(false)

function icon(comp: unknown) {
  return () => h(NIcon, null, { default: () => h(comp as object) })
}

const menuOptions = computed<MenuOption[]>(() => {
  const items: MenuOption[] = []

  if (app.can('dashboard')) {
    items.push({ label: '仪表板', key: 'dashboard', icon: icon(GridOutline) })
  }

  if (app.aiEnabled && (app.can('ai') || app.can('ai-knowledge') || app.can('ai-settings'))) {
    items.push({
      label: 'AI 助手',
      key: 'ai-group',
      icon: icon(SparklesOutline),
      children: [
        ...(app.can('ai') ? [{ label: '对话', key: 'ai', icon: icon(SparklesOutline) }] : []),
        ...(app.can('ai-knowledge')
          ? [{ label: '知识库', key: 'ai-knowledge', icon: icon(DocumentTextOutline) }]
          : []),
        ...(app.can('ai-settings')
          ? [{ label: '配置', key: 'ai-settings', icon: icon(SettingsOutline) }]
          : []),
      ],
    })
  }

  if (app.workflowEnabled && (app.can('processes') || app.can('tasks'))) {
    items.push({
      label: '流程管理',
      key: 'workflow-group',
      icon: icon(ListOutline),
      children: [
        ...(app.can('processes')
          ? [{ label: '流程列表', key: 'processes', icon: icon(FlagOutline) }]
          : []),
        ...(app.can('tasks')
          ? [{ label: '待办任务', key: 'tasks', icon: icon(DocumentTextOutline) }]
          : []),
      ],
    })
  }

  if (app.cmsEnabled) {
    const cmsChildren: MenuOption[] = (
      [
        {
          label: '站点设置',
          perm: 'cms-site-settings',
          route: 'cms/site-settings',
          iconComp: SettingsOutline,
        },
        { label: '菜单管理', perm: 'cms-menus', route: 'cms/menus', iconComp: MenuOutline },
        { label: '单页管理', perm: 'cms-pages', route: 'cms/pages', iconComp: DocumentTextOutline },
        { label: '文章管理', perm: 'cms-articles', route: 'cms/articles', iconComp: NewspaperOutline },
        { label: 'Banner 管理', perm: 'cms-banners', route: 'cms/banners', iconComp: ImagesOutline },
        { label: '常见问题', perm: 'cms-faqs', route: 'cms/faqs', iconComp: HelpCircleOutline },
        { label: '友情链接', perm: 'cms-links', route: 'cms/links', iconComp: LinkOutline },
      ] as const
    )
      .filter((c) => app.can(c.perm))
      .map((c) => ({ label: c.label, key: c.route, icon: icon(c.iconComp) }))
    if (cmsChildren.length) {
      cmsChildren.push({
        label: '预览官网',
        key: 'cms-preview',
        icon: icon(OpenOutline),
      })
      items.push({
        label: '网站管理',
        key: 'cms-group',
        icon: icon(BusinessOutline),
        children: cmsChildren,
      })
    }
  }

  if (app.can('operation-logs') || app.can('uploads')) {
    items.push({
      label: '审计管理',
      key: 'audit-group',
      icon: icon(ShieldCheckmarkOutline),
      children: [
        ...(app.can('operation-logs')
          ? [{ label: '操作日志', key: 'operation-logs', icon: icon(DocumentTextOutline) }]
          : []),
        ...(app.can('uploads')
          ? [{ label: '上传管理', key: 'uploads', icon: icon(CloudUploadOutline) }]
          : []),
      ],
    })
  }

  const systemChildren: MenuOption[] = []
  if (app.can('users')) systemChildren.push({ label: '用户管理', key: 'users', icon: icon(PeopleOutline) })
  if (app.can('roles')) systemChildren.push({ label: '角色管理', key: 'roles', icon: icon(KeyOutline) })
  if (app.can('tags')) systemChildren.push({ label: '标签管理', key: 'tags', icon: icon(PricetagOutline) })
  if (app.can('terms-rules')) systemChildren.push({ label: '条款与规则', key: 'terms-rules', icon: icon(DocumentTextOutline) })
  if (app.can('regions')) systemChildren.push({ label: '行政区划', key: 'regions', icon: icon(MapOutline) })
  if (app.can('organizations')) systemChildren.push({ label: '组织机构管理', key: 'organizations', icon: icon(BusinessOutline) })
  if (app.can('settings')) {
    systemChildren.push({ label: '登录限流', key: 'settings-login-ratelimit', icon: icon(SettingsOutline) })
    systemChildren.push({ label: '单设备登录', key: 'settings-single-session', icon: icon(SettingsOutline) })
    systemChildren.push({ label: '系统设置', key: 'settings', icon: icon(SettingsOutline) })
    if (license.available) {
      systemChildren.push({ label: '授权信息', key: 'settings-license', icon: icon(RibbonOutline) })
    }
  }
  if (systemChildren.length) {
    items.push({
      label: '系统管理',
      key: 'system-group',
      icon: icon(SettingsOutline),
      children: systemChildren,
    })
  }

  return items
})

const activeKey = computed(() => {
  const path = route.path
  if (path.startsWith('/users')) return 'users'
  if (path.startsWith('/ai/settings')) return 'ai-settings'
  if (path.startsWith('/ai/knowledge')) return 'ai-knowledge'
  if (path.startsWith('/ai')) return 'ai'
  if (path.startsWith('/roles')) return 'roles'
  if (path.startsWith('/organizations')) return 'organizations'
  if (path.startsWith('/settings/login-ratelimit')) return 'settings-login-ratelimit'
  if (path.startsWith('/settings/single-session')) return 'settings-single-session'
  if (path.startsWith('/settings/license')) return 'settings-license'
  if (path.startsWith('/settings')) return 'settings'
  if (path.startsWith('/cms/links')) return 'cms/links'
  if (path.startsWith('/cms/banners')) return 'cms/banners'
  if (path.startsWith('/cms/faqs')) return 'cms/faqs'
  if (path.startsWith('/cms/site-settings')) return 'cms/site-settings'
  if (path.startsWith('/cms/menus')) return 'cms/menus'
  if (path.startsWith('/cms/pages')) return 'cms/pages'
  if (path.startsWith('/cms/articles')) return 'cms/articles'
  if (path.startsWith('/cms')) return path.replace(/^\//, '')
  return String(route.name || 'dashboard')
})

function portalHomeUrl() {
  const fromEnv = (import.meta.env.VITE_PORTAL_URL as string | undefined)?.trim()
  if (fromEnv) return fromEnv.replace(/\/?$/, '/')
  // 本地 Vite 与后端不同源；生产若 SPA 与门户同域则打开根路径
  if (import.meta.env.DEV) return 'http://localhost:8088/'
  return '/'
}

function onMenuUpdate(key: string) {
  if (key.endsWith('-group')) return
  if (key === 'cms-preview') {
    window.open(portalHomeUrl(), '_blank', 'noopener,noreferrer')
    return
  }
  if (key.startsWith('cms/')) {
    void router.push(`/${key}`)
    return
  }
  void router.push({ name: key })
}

const userOptions: DropdownOption[] = [
  {
    label: '个人资料',
    key: 'profile',
    icon: icon(PersonOutline),
  },
  {
    label: '退出登录',
    key: 'logout',
    icon: icon(LogOutOutline),
  },
]

function onUserSelect(key: string) {
  if (key === 'logout') {
    auth.logout()
    void router.replace({ name: 'login' })
    return
  }
  if (key === 'profile') {
    void router.push({ name: 'profile' })
  }
}
</script>

<template>
  <NLayout class="h-full" has-sider>
    <NLayoutSider
      bordered
      collapse-mode="width"
      :collapsed-width="64"
      :width="232"
      :collapsed="collapsed"
      show-trigger
      :native-scrollbar="false"
      :inverted="true"
      @collapse="collapsed = true"
      @expand="collapsed = false"
    >
      <div class="flex h-14 items-center gap-2 border-b border-white/10 px-4">
        <span class="inline-flex h-8 w-8 items-center justify-center rounded-md bg-blue-500 text-sm font-semibold text-white">
          XS
        </span>
        <div v-show="!collapsed" class="min-w-0">
          <div class="truncate text-sm font-semibold text-white">
            {{ app.branding.systemName }}
          </div>
          <div v-if="app.branding.systemVersion" class="truncate text-xs text-white/50">
            v{{ app.branding.systemVersion }}
          </div>
        </div>
      </div>
      <NMenu
        :collapsed="collapsed"
        :collapsed-width="64"
        :inverted="true"
        :options="menuOptions"
        :value="activeKey"
        @update:value="onMenuUpdate"
      />
    </NLayoutSider>

    <NLayout>
      <NLayoutHeader bordered class="flex h-14 items-center justify-between px-5">
        <NBreadcrumb>
          <NBreadcrumbItem @click="router.push({ name: 'dashboard' })">
            <NIcon class="align-middle"><HomeOutline /></NIcon>
          </NBreadcrumbItem>
          <NBreadcrumbItem>{{ route.meta.title || '管理后台' }}</NBreadcrumbItem>
        </NBreadcrumb>
        <NDropdown :options="userOptions" @select="onUserSelect">
          <NButton quaternary class="!px-2">
            <span class="inline-flex items-center gap-2.5">
              <NAvatar round size="small" class="bg-blue-600 text-white">
                <NIcon><PersonOutline /></NIcon>
              </NAvatar>
              <span>{{ auth.displayName }}</span>
              <NIcon :size="14" class="text-slate-400">
                <ChevronDownOutline />
              </NIcon>
            </span>
          </NButton>
        </NDropdown>
      </NLayoutHeader>
      <LicenseNotice />
      <NLayoutContent
        content-style="padding: 24px 32px 32px;"
        class="min-h-[calc(100vh-56px)] bg-slate-100/70"
      >
        <RouterView />
      </NLayoutContent>
    </NLayout>
  </NLayout>
</template>
