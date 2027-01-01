import { createRouter, createWebHistory, type RouteRecordRaw } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import { useAppStore } from '@/stores/app'
import { useLicenseStore } from '@/stores/license'
import { redirectIfUnlicensed } from '@/utils/license'

const routes: RouteRecordRaw[] = [
  {
    path: '/login',
    name: 'login',
    component: () => import('@/views/login/LoginView.vue'),
    meta: { public: true, title: '登录' },
  },
  {
    path: '/forgot-password',
    name: 'forgot-password',
    component: () => import('@/views/login/ForgotPasswordView.vue'),
    meta: { public: true, title: '忘记密码' },
  },
  {
    path: '/reset-password',
    name: 'reset-password',
    component: () => import('@/views/login/ResetPasswordView.vue'),
    meta: { public: true, title: '重置密码' },
  },
  {
    path: '/no-access',
    name: 'no-access',
    component: () => import('@/views/common/NoAccessView.vue'),
    meta: { title: '无访问权限', noAccess: true },
  },
  {
    path: '/server-error',
    name: 'server-error',
    component: () => import('@/views/common/ServerErrorView.vue'),
    meta: { public: true, title: '服务器错误' },
  },
  {
    path: '/not-found',
    name: 'not-found',
    component: () => import('@/views/common/NotFoundView.vue'),
    meta: { public: true, title: '页面不存在' },
  },
  {
    path: '/',
    component: () => import('@/layouts/AdminLayout.vue'),
    redirect: () => {
      const app = useAppStore()
      return app.ready ? app.homePath() : '/dashboard'
    },
    children: [
      {
        path: 'dashboard',
        name: 'dashboard',
        component: () => import('@/views/dashboard/DashboardView.vue'),
        meta: { title: '仪表板', menu: 'dashboard' },
      },
      {
        path: 'ai',
        name: 'ai',
        component: () => import('@/views/ai/AiChatView.vue'),
        meta: { title: '对话', menu: 'ai', module: 'ai' },
      },
      {
        path: 'ai/settings',
        name: 'ai-settings',
        component: () => import('@/views/ai/AiSettingsView.vue'),
        // menu 须与 bootstrap 菜单权限 key 一致（仅有 ai，无独立 ai-settings）
        meta: { title: '配置', menu: 'ai-settings', module: 'ai' },
      },
      {
        path: 'ai/knowledge',
        name: 'ai-knowledge',
        component: () => import('@/views/ai/AiKnowledgeView.vue'),
        meta: { title: '知识库', menu: 'ai-knowledge', module: 'ai' },
      },
      {
        path: 'users',
        name: 'users',
        component: () => import('@/views/users/UserListView.vue'),
        meta: { title: '用户管理', menu: 'users' },
      },
      {
        path: 'users/create',
        name: 'users-create',
        component: () => import('@/views/users/UserFormView.vue'),
        meta: { title: '新建用户', menu: 'users' },
      },
      {
        path: 'users/:id/edit',
        name: 'users-edit',
        component: () => import('@/views/users/UserFormView.vue'),
        meta: { title: '编辑用户', menu: 'users' },
      },
      {
        path: 'users/:id',
        name: 'users-detail',
        component: () => import('@/views/users/UserDetailView.vue'),
        meta: { title: '用户详情', menu: 'users' },
      },
      {
        path: 'roles',
        name: 'roles',
        component: () => import('@/views/roles/RoleListView.vue'),
        meta: { title: '角色管理', menu: 'roles' },
      },
      {
        path: 'roles/create',
        name: 'roles-create',
        component: () => import('@/views/roles/RoleFormView.vue'),
        meta: { title: '新建角色', menu: 'roles' },
      },
      {
        path: 'roles/:id/edit',
        name: 'roles-edit',
        component: () => import('@/views/roles/RoleFormView.vue'),
        meta: { title: '编辑角色', menu: 'roles' },
      },
      {
        path: 'roles/:id',
        name: 'roles-detail',
        component: () => import('@/views/roles/RoleDetailView.vue'),
        meta: { title: '角色详情', menu: 'roles' },
      },
      {
        path: 'organizations',
        name: 'organizations',
        component: () => import('@/views/organizations/OrgListView.vue'),
        meta: { title: '组织机构管理', menu: 'organizations' },
      },
      {
        path: 'organizations/create',
        name: 'organizations-create',
        component: () => import('@/views/organizations/OrgFormView.vue'),
        meta: { title: '新建组织机构', menu: 'organizations' },
      },
      {
        path: 'organizations/:id/edit',
        name: 'organizations-edit',
        component: () => import('@/views/organizations/OrgFormView.vue'),
        meta: { title: '编辑组织机构', menu: 'organizations' },
      },
      {
        path: 'tags',
        name: 'tags',
        component: () => import('@/views/tags/TagListView.vue'),
        meta: { title: '标签管理', menu: 'tags' },
      },
      {
        path: 'tags/create',
        name: 'tags-create',
        component: () => import('@/views/tags/TagFormView.vue'),
        meta: { title: '新建标签', menu: 'tags' },
      },
      {
        path: 'tags/:id/edit',
        name: 'tags-edit',
        component: () => import('@/views/tags/TagFormView.vue'),
        meta: { title: '编辑标签', menu: 'tags' },
      },
      {
        path: 'tags/:id',
        name: 'tags-detail',
        component: () => import('@/views/tags/TagDetailView.vue'),
        meta: { title: '标签详情', menu: 'tags' },
      },
      {
        path: 'terms-rules',
        name: 'terms-rules',
        component: () => import('@/views/terms-rules/TermsRuleListView.vue'),
        meta: { title: '条款与规则', menu: 'terms-rules' },
      },
      {
        path: 'terms-rules/create',
        name: 'terms-rules-create',
        component: () => import('@/views/terms-rules/TermsRuleFormView.vue'),
        meta: { title: '新建条款与规则', menu: 'terms-rules' },
      },
      {
        path: 'terms-rules/:id/edit',
        name: 'terms-rules-edit',
        component: () => import('@/views/terms-rules/TermsRuleFormView.vue'),
        meta: { title: '编辑条款与规则', menu: 'terms-rules' },
      },
      {
        path: 'terms-rules/:id',
        name: 'terms-rules-detail',
        component: () => import('@/views/terms-rules/TermsRuleDetailView.vue'),
        meta: { title: '条款与规则详情', menu: 'terms-rules' },
      },
      {
        path: 'regions',
        name: 'regions',
        component: () => import('@/views/regions/RegionListView.vue'),
        meta: { title: '行政区划', menu: 'regions' },
      },
      {
        path: 'settings',
        name: 'settings',
        component: () => import('@/views/settings/SettingsView.vue'),
        meta: { title: '系统设置', menu: 'settings' },
      },
      {
        path: 'settings/login-ratelimit',
        name: 'settings-login-ratelimit',
        component: () => import('@/views/settings/LoginRateLimitView.vue'),
        meta: { title: '登录限流', menu: 'settings' },
      },
      {
        path: 'settings/single-session',
        name: 'settings-single-session',
        component: () => import('@/views/settings/SingleSessionView.vue'),
        meta: { title: '单设备登录', menu: 'settings' },
      },
      {
        path: 'settings/license',
        name: 'settings-license',
        component: () => import('@/views/settings/LicenseView.vue'),
        meta: { title: '授权信息', menu: 'settings', module: 'license' },
      },
      {
        path: 'operation-logs',
        name: 'operation-logs',
        component: () => import('@/views/operation-logs/OperationLogListView.vue'),
        meta: { title: '操作日志', menu: 'operation-logs' },
      },
      {
        path: 'uploads',
        name: 'uploads',
        component: () => import('@/views/uploads/UploadListView.vue'),
        meta: { title: '上传管理', menu: 'uploads' },
      },
      {
        path: 'profile',
        name: 'profile',
        component: () => import('@/views/profile/ProfileView.vue'),
        meta: { title: '个人资料' },
      },
      {
        path: 'cms/site-settings',
        name: 'cms-site-settings',
        component: () => import('@/views/cms/site-settings/CmsSiteSettingsView.vue'),
        meta: { title: '站点设置', menu: 'cms-site-settings', module: 'cms' },
      },
      {
        path: 'cms/links',
        name: 'cms-links',
        component: () => import('@/views/cms/links/CmsLinkListView.vue'),
        meta: { title: '友情链接', menu: 'cms-links', module: 'cms' },
      },
      {
        path: 'cms/links/create',
        name: 'cms-links-create',
        component: () => import('@/views/cms/links/CmsLinkFormView.vue'),
        meta: { title: '新建友情链接', menu: 'cms-links', module: 'cms' },
      },
      {
        path: 'cms/links/:id/edit',
        name: 'cms-links-edit',
        component: () => import('@/views/cms/links/CmsLinkFormView.vue'),
        meta: { title: '编辑友情链接', menu: 'cms-links', module: 'cms' },
      },
      {
        path: 'cms/banners',
        name: 'cms-banners',
        component: () => import('@/views/cms/banners/CmsBannerListView.vue'),
        meta: { title: 'Banner 管理', menu: 'cms-banners', module: 'cms' },
      },
      {
        path: 'cms/banners/create',
        name: 'cms-banners-create',
        component: () => import('@/views/cms/banners/CmsBannerFormView.vue'),
        meta: { title: '新建 Banner', menu: 'cms-banners', module: 'cms' },
      },
      {
        path: 'cms/banners/:id/edit',
        name: 'cms-banners-edit',
        component: () => import('@/views/cms/banners/CmsBannerFormView.vue'),
        meta: { title: '编辑 Banner', menu: 'cms-banners', module: 'cms' },
      },
      {
        path: 'cms/faqs',
        name: 'cms-faqs',
        component: () => import('@/views/cms/faqs/CmsFaqListView.vue'),
        meta: { title: '常见问题', menu: 'cms-faqs', module: 'cms' },
      },
      {
        path: 'cms/faqs/create',
        name: 'cms-faqs-create',
        component: () => import('@/views/cms/faqs/CmsFaqFormView.vue'),
        meta: { title: '新建常见问题', menu: 'cms-faqs', module: 'cms' },
      },
      {
        path: 'cms/faqs/:id/edit',
        name: 'cms-faqs-edit',
        component: () => import('@/views/cms/faqs/CmsFaqFormView.vue'),
        meta: { title: '编辑常见问题', menu: 'cms-faqs', module: 'cms' },
      },
      {
        path: 'cms/pages',
        name: 'cms-pages',
        component: () => import('@/views/cms/pages/CmsPageListView.vue'),
        meta: { title: '单页管理', menu: 'cms-pages', module: 'cms' },
      },
      {
        path: 'cms/pages/create',
        name: 'cms-pages-create',
        component: () => import('@/views/cms/pages/CmsPageFormView.vue'),
        meta: { title: '新建单页', menu: 'cms-pages', module: 'cms' },
      },
      {
        path: 'cms/pages/:id/edit',
        name: 'cms-pages-edit',
        component: () => import('@/views/cms/pages/CmsPageFormView.vue'),
        meta: { title: '编辑单页', menu: 'cms-pages', module: 'cms' },
      },
      {
        path: 'cms/articles',
        name: 'cms-articles',
        component: () => import('@/views/cms/articles/CmsArticleListView.vue'),
        meta: { title: '文章管理', menu: 'cms-articles', module: 'cms' },
      },
      {
        path: 'cms/articles/create',
        name: 'cms-articles-create',
        component: () => import('@/views/cms/articles/CmsArticleFormView.vue'),
        meta: { title: '新建文章', menu: 'cms-articles', module: 'cms' },
      },
      {
        path: 'cms/articles/:id/edit',
        name: 'cms-articles-edit',
        component: () => import('@/views/cms/articles/CmsArticleFormView.vue'),
        meta: { title: '编辑文章', menu: 'cms-articles', module: 'cms' },
      },
      {
        path: 'cms/menus',
        name: 'cms-menus',
        component: () => import('@/views/cms/menus/CmsMenuListView.vue'),
        meta: { title: '菜单管理', menu: 'cms-menus', module: 'cms' },
      },
      {
        path: 'cms/menus/:menuId/items',
        name: 'cms-menus-items',
        component: () => import('@/views/cms/menus/CmsMenuItemsView.vue'),
        meta: { title: '菜单项', menu: 'cms-menus', module: 'cms' },
      },
      {
        path: 'cms/menus/:menuId/items/create',
        name: 'cms-menus-item-create',
        component: () => import('@/views/cms/menus/CmsMenuItemFormView.vue'),
        meta: { title: '新建菜单项', menu: 'cms-menus', module: 'cms' },
      },
      {
        path: 'cms/menus/:menuId/items/:itemId/edit',
        name: 'cms-menus-item-edit',
        component: () => import('@/views/cms/menus/CmsMenuItemFormView.vue'),
        meta: { title: '编辑菜单项', menu: 'cms-menus', module: 'cms' },
      },
      {
        path: 'cms/:rest(.*)*',
        name: 'cms',
        redirect: { name: 'not-found' },
        meta: { title: '页面不存在', module: 'cms' },
      },
      {
        path: 'processes',
        name: 'processes',
        component: () => import('@/views/processes/ProcessListView.vue'),
        meta: { title: '流程管理', menu: 'processes', module: 'workflow' },
      },
      {
        path: 'processes/create',
        name: 'processes-create',
        component: () => import('@/views/processes/ProcessFormView.vue'),
        meta: { title: '新建流程', menu: 'processes', module: 'workflow' },
      },
      {
        path: 'processes/:id',
        name: 'processes-detail',
        component: () => import('@/views/processes/ProcessDetailView.vue'),
        meta: { title: '流程详情', menu: 'processes', module: 'workflow' },
      },
      {
        path: 'processes/:id/edit',
        name: 'processes-edit',
        component: () => import('@/views/processes/ProcessFormView.vue'),
        meta: { title: '编辑流程', menu: 'processes', module: 'workflow' },
      },
      {
        path: 'tasks',
        name: 'tasks',
        component: () => import('@/views/processes/TaskListView.vue'),
        meta: { title: '待办任务', menu: 'tasks', module: 'workflow' },
      },
    ],
  },
  {
    path: '/:pathMatch(.*)*',
    name: 'catch-all',
    redirect: { name: 'not-found' },
    meta: { public: true, title: '页面不存在' },
  },
]

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes,
})

function resolveHome(app: ReturnType<typeof useAppStore>) {
  return app.homePath()
}

router.beforeEach(async (to) => {
  if (await redirectIfUnlicensed()) {
    return false
  }

  const auth = useAuthStore()
  const app = useAppStore()
  if (!auth.bootstrapped) {
    await auth.bootstrap()
  }

  const isPublic = Boolean(to.meta.public)
  const isNoAccess = Boolean(to.meta.noAccess)

  if (!isPublic && !auth.isAuthenticated) {
    return { name: 'login', query: { redirect: to.fullPath } }
  }

  if (to.name === 'login' && auth.isAuthenticated) {
    if (app.passwordExpired) {
      return { name: 'profile', query: { expired: 'true' } }
    }
    return resolveHome(app)
  }

  if (!isPublic && auth.isAuthenticated && app.passwordExpired && to.name !== 'profile') {
    return { name: 'profile', query: { expired: 'true' } }
  }

  if (isNoAccess) {
    if (app.ready && app.hasAnyMenuAccess) {
      return resolveHome(app)
    }
    return true
  }

  if (!isPublic && app.ready && !app.hasAnyMenuAccess) {
    return { name: 'no-access' }
  }

  if (!isPublic && to.meta.module === 'cms' && !app.cmsEnabled) {
    return resolveHome(app)
  }
  if (!isPublic && to.meta.module === 'workflow' && !app.workflowEnabled) {
    return resolveHome(app)
  }
  if (!isPublic && to.meta.module === 'ai' && !app.aiEnabled) {
    return resolveHome(app)
  }

  if (!isPublic && app.ready) {
    const license = useLicenseStore()
    const loading = license.ensureLoaded()
    if (to.meta.module === 'license') {
      await loading
      if (!license.available) return resolveHome(app)
    }
  }

  const menuKey = typeof to.meta.menu === 'string' ? to.meta.menu : ''
  if (menuKey && auth.isAuthenticated && app.ready && !app.can(menuKey)) {
    const home = resolveHome(app)
    if (home === to.path || (home === '/no-access' && to.name === 'no-access')) {
      return true
    }
    return home
  }

  return true
})

router.afterEach((to) => {
  const app = useAppStore()
  const page = typeof to.meta.title === 'string' ? to.meta.title : 'Admin'
  document.title = `${page} · ${app.branding.systemName || 'XrSigan'}`
})

export default router
