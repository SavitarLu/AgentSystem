import { createRouter, createWebHistory } from 'vue-router'
import MainLayout from '../layouts/MainLayout.vue'
import LoginView from '../views/LoginView.vue'
import PermissionManagementView from '../views/PermissionManagementView.vue'
import ReportsView from '../views/ReportsView.vue'
import SystemSettingsView from '../views/SystemSettingsView.vue'
import UserGroupManagementView from '../views/UserGroupManagementView.vue'
import UserManagementView from '../views/UserManagementView.vue'
import WelcomeView from '../views/WelcomeView.vue'
import { isAuthenticated } from '../utils/auth'

const router = createRouter({
  history: createWebHistory(),
  routes: [
    {
      path: '/login',
      name: 'login',
      component: LoginView,
      meta: { guestOnly: true, title: '登录' },
    },
    {
      path: '/',
      component: MainLayout,
      meta: { requiresAuth: true },
      redirect: '/welcome',
      children: [
        {
          path: 'welcome',
          name: 'welcome',
          component: WelcomeView,
          meta: { requiresAuth: true, title: '欢迎页' },
        },
        {
          path: 'users',
          name: 'users',
          component: UserManagementView,
          meta: { requiresAuth: true, title: '用户管理' },
        },
        {
          path: 'groups',
          name: 'groups',
          component: UserGroupManagementView,
          meta: { requiresAuth: true, title: '用户组管理' },
        },
        {
          path: 'permissions',
          name: 'permissions',
          component: PermissionManagementView,
          meta: { requiresAuth: true, title: '权限管理' },
        },
        {
          path: 'reports',
          name: 'reports',
          component: ReportsView,
          meta: { requiresAuth: true, title: '报表查询' },
        },
        {
          path: 'settings',
          name: 'settings',
          component: SystemSettingsView,
          meta: { requiresAuth: true, title: '系统设置' },
        },
      ],
    },
    {
      path: '/:pathMatch(.*)*',
      redirect: '/welcome',
    },
  ],
})

router.beforeEach((to) => {
  const loggedIn = isAuthenticated()

  if (to.meta.requiresAuth && !loggedIn) {
    return {
      path: '/login',
      query: to.path !== '/welcome' ? { redirect: to.fullPath } : undefined,
    }
  }

  if (to.meta.guestOnly && loggedIn) {
    return '/welcome'
  }

  return true
})

export default router
