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
    <el-aside class="layout-aside" width="240px">
      <div class="brand-block">
        <p class="brand-tag">SMART OPS</p>
        <h1>智能执行系统</h1>
      </div>
      <el-menu :default-active="activeMenu" class="menu" @select="handleSelect">
        <el-menu-item v-for="item in menus" :key="item.index" :index="item.index">
          {{ item.label }}
        </el-menu-item>
      </el-menu>
    </el-aside>

    <el-container>
      <el-header class="layout-header">
        <div>
          <p class="header-subtitle">统一管理台</p>
          <h2>{{ pageTitle }}</h2>
        </div>
        <div class="header-actions">
          <div class="user-card">
            <span class="user-name">{{ currentUser?.displayName || currentUser?.username || '未命名用户' }}</span>
            <span class="user-role">当前在线</span>
          </div>
          <el-button type="danger" plain @click="logout">退出登录</el-button>
        </div>
      </el-header>

      <el-main class="layout-main">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<style scoped>
.layout-shell {
  min-height: 100vh;
}

.layout-aside {
  padding: 24px 16px;
  background: rgba(18, 35, 63, 0.94);
  color: #fff;
  border-right: 1px solid rgba(255, 255, 255, 0.08);
}

.brand-block {
  padding: 8px 12px 20px;
}

.brand-tag {
  margin: 0 0 8px;
  color: #8cc5ff;
  font-size: 12px;
  letter-spacing: 0.18em;
}

.brand-block h1 {
  margin: 0;
  font-size: 28px;
  line-height: 1.2;
}

.menu {
  border-right: none;
  background: transparent;
}

.menu :deep(.el-menu-item) {
  color: rgba(255, 255, 255, 0.82);
  border-radius: 12px;
  margin-bottom: 8px;
}

.menu :deep(.el-menu-item.is-active) {
  color: #fff;
  background: linear-gradient(135deg, #409eff 0%, #6eb6ff 100%);
}

.menu :deep(.el-menu-item:hover) {
  background: rgba(255, 255, 255, 0.08);
}

.layout-header {
  height: auto;
  padding: 24px 28px 0;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
}

.header-subtitle {
  margin: 0 0 6px;
  color: #409eff;
  font-size: 13px;
  font-weight: 700;
  letter-spacing: 0.12em;
}

.layout-header h2 {
  margin: 0;
  font-size: 30px;
}

.header-actions {
  display: flex;
  align-items: center;
  gap: 16px;
}

.user-card {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
}

.user-name {
  font-weight: 700;
}

.user-role {
  color: #606266;
  font-size: 13px;
}

.layout-main {
  padding: 24px 28px 28px;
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
