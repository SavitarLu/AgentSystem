import { createRouter, createWebHistory } from 'vue-router'
import MainLayout from '../layouts/MainLayout.vue'
import { protectedRoutes } from '../constants/navigation'
import LoginView from '../views/LoginView.vue'
import { hasPermission, isAuthenticated } from '../utils/auth'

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
      children: protectedRoutes,
    },
    {
      path: '/:pathMatch(.*)*',
      redirect: '/welcome',
    },
  ],
})

router.beforeEach((to) => {
  const loggedIn = isAuthenticated()
  const hasWechatCallback = Boolean(to.query.wechatTicket || to.query.wechatError)

  if (to.meta.requiresAuth && !loggedIn) {
    return {
      path: '/login',
      query: to.path !== '/welcome' ? { redirect: to.fullPath } : undefined,
    }
  }

  if (to.meta.guestOnly && loggedIn && !hasWechatCallback) {
    return '/welcome'
  }

  if (to.meta.permission && !hasPermission(to.meta.permission)) {
    return '/welcome'
  }

  return true
})

export default router
