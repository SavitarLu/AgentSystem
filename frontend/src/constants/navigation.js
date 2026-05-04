export const protectedRoutes = [
  {
    path: 'welcome',
    name: 'welcome',
    component: () => import('../views/WelcomeView.vue'),
    meta: { requiresAuth: true, title: '欢迎页' },
  },
  {
    path: 'users',
    name: 'users',
    component: () => import('../views/UserManagementView.vue'),
    meta: { requiresAuth: true, title: '用户管理', permission: 'USER_MANAGE' },
  },
  {
    path: 'groups',
    name: 'groups',
    component: () => import('../views/UserGroupManagementView.vue'),
    meta: { requiresAuth: true, title: '用户组管理', permission: 'GROUP_MANAGE' },
  },
  {
    path: 'permissions',
    name: 'permissions',
    component: () => import('../views/PermissionManagementView.vue'),
    meta: { requiresAuth: true, title: '权限管理', permission: 'PERMISSION_MANAGE' },
  },
  {
    path: 'reports',
    name: 'reports',
    component: () => import('../views/ReportsView.vue'),
    meta: { requiresAuth: true, title: '报表查询', permission: 'REPORT_VIEW' },
  },
  {
    path: 'baby-care',
    name: 'baby-care',
    component: () => import('../views/BabyCareView.vue'),
    meta: { requiresAuth: true, title: '宝宝记录', permission: 'BABY_CARE_MANAGE' },
  },
  {
    path: 'settings',
    name: 'settings',
    component: () => import('../views/SystemSettingsView.vue'),
    meta: { requiresAuth: true, title: '系统设置', permission: 'SETTING_MANAGE' },
  },
]

export const navigationItems = protectedRoutes.map((route) => ({
  index: `/${route.path}`,
  label: route.meta.title,
  permission: route.meta.permission,
}))
