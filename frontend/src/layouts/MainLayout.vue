<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { navigationItems } from '../constants/navigation'
import { getCurrentUser } from '../services/auth'
import { clearAuthSession, getAuthSession, hasPermission, updateSessionUser } from '../utils/auth'

const router = useRouter()
const route = useRoute()
const sessionUser = ref(getAuthSession()?.user || null)

const activeMenu = computed(() => route.path)
const pageTitle = computed(() => route.meta.title || '智能执行系统')
const currentUser = computed(() => sessionUser.value)
const menus = computed(() => navigationItems.filter((item) => hasPermission(item.permission, sessionUser.value)))
const userInitial = computed(() => {
  const name = currentUser.value?.displayName || currentUser.value?.username || ''
  return name ? name.charAt(0).toUpperCase() : 'U'
})

const handleSelect = (index) => {
  router.push(index)
}

const refreshCurrentUser = async () => {
  if (!getAuthSession()?.token) {
    return
  }

  try {
    const profile = await getCurrentUser()
    updateSessionUser(profile)
    sessionUser.value = profile
  } catch {
    // Let the global HTTP interceptor handle expired sessions.
  }
}

const logout = async () => {
  clearAuthSession()
  sessionUser.value = null
  ElMessage.success('已退出登录')
  await router.push('/login')
}

onMounted(refreshCurrentUser)
</script>

<template>
  <el-container class="layout-shell">
    <el-aside class="layout-aside" width="248px">
      <div class="brand-block">
        <div class="brand-logo">
          <el-icon><Cpu /></el-icon>
        </div>
        <div>
          <p class="brand-tag">SMART OPS</p>
          <h1>智能执行系统</h1>
        </div>
      </div>
      <el-menu :default-active="activeMenu" class="menu" @select="handleSelect">
        <el-menu-item v-for="item in menus" :key="item.index" :index="item.index">
          <el-icon><component :is="item.icon" /></el-icon>
          <span>{{ item.label }}</span>
        </el-menu-item>
      </el-menu>
      <div class="aside-footer">
        <el-icon><InfoFilled /></el-icon>
        <span>统一后台 · v0.0.1</span>
      </div>
    </el-aside>

    <el-container>
      <el-header class="layout-header">
        <div class="header-title">
          <p class="header-subtitle">统一管理台</p>
          <h2>{{ pageTitle }}</h2>
        </div>
        <div class="header-actions">
          <div class="user-card">
            <el-avatar :size="42" class="user-avatar">{{ userInitial }}</el-avatar>
            <div class="user-meta">
              <span class="user-name">{{ currentUser?.displayName || currentUser?.username || '未命名用户' }}</span>
              <span class="user-role"><i class="online-dot"></i>当前在线</span>
            </div>
          </div>
          <el-button type="danger" plain @click="logout">
            <el-icon class="btn-icon"><SwitchButton /></el-icon>退出登录
          </el-button>
        </div>
      </el-header>

      <el-main class="layout-main">
        <router-view v-slot="{ Component }">
          <transition name="fade-slide" mode="out-in">
            <component :is="Component" />
          </transition>
        </router-view>
      </el-main>
    </el-container>
  </el-container>
</template>

<style scoped>
.layout-shell {
  min-height: 100vh;
}

.layout-aside {
  position: relative;
  display: flex;
  flex-direction: column;
  padding: 26px 18px 20px;
  background: var(--sidebar-bg);
  color: #fff;
  border-right: 1px solid rgba(255, 255, 255, 0.06);
  overflow: hidden;
}

.layout-aside::before {
  content: '';
  position: absolute;
  top: -80px;
  right: -60px;
  width: 220px;
  height: 220px;
  background: radial-gradient(circle, rgba(99, 102, 241, 0.45), transparent 70%);
  pointer-events: none;
}

.brand-block {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 6px 8px 24px;
}

.brand-logo {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 46px;
  height: 46px;
  border-radius: 14px;
  background: var(--brand-gradient);
  box-shadow: 0 10px 22px rgba(79, 141, 255, 0.4);
  font-size: 24px;
  color: #fff;
  flex-shrink: 0;
}

.brand-tag {
  margin: 0 0 4px;
  color: var(--brand-soft);
  font-size: 11px;
  letter-spacing: 0.2em;
}

.brand-block h1 {
  margin: 0;
  font-size: 21px;
  line-height: 1.2;
  white-space: nowrap;
}

.menu {
  flex: 1;
}

.menu :deep(.el-menu-item) {
  height: 50px;
  color: rgba(255, 255, 255, 0.78);
  border-radius: 13px;
  margin-bottom: 6px;
  font-weight: 500;
  transition: all 0.22s ease;
}

.menu :deep(.el-menu-item .el-icon) {
  font-size: 18px;
}

.menu :deep(.el-menu-item.is-active) {
  color: #fff;
  background: var(--brand-gradient);
  box-shadow: 0 12px 24px rgba(79, 141, 255, 0.36);
}

.menu :deep(.el-menu-item:not(.is-active):hover) {
  background: rgba(255, 255, 255, 0.09);
  color: #fff;
  transform: translateX(3px);
}

.aside-footer {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 14px 12px 4px;
  margin-top: 8px;
  border-top: 1px solid rgba(255, 255, 255, 0.08);
  color: rgba(255, 255, 255, 0.5);
  font-size: 12px;
}

.layout-header {
  height: auto;
  padding: 26px 30px 4px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
}

.header-subtitle {
  margin: 0 0 6px;
  color: var(--brand-strong);
  font-size: 13px;
  font-weight: 700;
  letter-spacing: 0.12em;
}

.layout-header h2 {
  margin: 0;
  font-size: 28px;
}

.header-actions {
  display: flex;
  align-items: center;
  gap: 16px;
}

.user-card {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 6px 14px 6px 6px;
  border-radius: 999px;
  background: var(--surface);
  box-shadow: var(--shadow-sm);
}

.user-avatar {
  background: var(--brand-gradient);
  color: #fff;
  font-weight: 700;
}

.user-meta {
  display: flex;
  flex-direction: column;
}

.user-name {
  font-weight: 700;
  line-height: 1.3;
}

.user-role {
  display: flex;
  align-items: center;
  gap: 5px;
  color: var(--text-muted);
  font-size: 12px;
}

.online-dot {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: #34d399;
  box-shadow: 0 0 0 3px rgba(52, 211, 153, 0.22);
}

.btn-icon {
  margin-right: 4px;
}

.layout-main {
  padding: 22px 30px 30px;
}

/* 路由切换过渡 */
.fade-slide-enter-active,
.fade-slide-leave-active {
  transition: opacity 0.28s ease, transform 0.28s ease;
}

.fade-slide-enter-from {
  opacity: 0;
  transform: translateY(12px);
}

.fade-slide-leave-to {
  opacity: 0;
  transform: translateY(-8px);
}

@media (max-width: 960px) {
  .layout-shell {
    flex-direction: column;
  }

  .layout-aside {
    width: 100% !important;
  }

  .layout-header {
    flex-direction: column;
    align-items: flex-start;
  }

  .header-actions {
    width: 100%;
    justify-content: space-between;
  }
}
</style>
