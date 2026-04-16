<script setup>
import { computed, onMounted, onUnmounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { getDashboardSummary } from '../services/auth'
import { getRequestErrorMessage } from '../utils/feedback'
import { getAuthSession, getSessionUser } from '../utils/auth'

const loading = ref(true)
const now = ref(new Date())
const notices = ref([])
const stats = ref({ userCount: 0, groupCount: 0, permissionCount: 0, settingCount: 0, logCount: 0 })
const recentLogs = ref([])
const timer = ref(null)

const session = computed(() => getAuthSession())
const currentUser = computed(() => getSessionUser())
const currentTimeText = computed(() => now.value.toLocaleString('zh-CN', { hour12: false }))
const loginTimeText = computed(() => {
  if (!session.value?.loginAt) {
    return '未知'
  }
  return new Date(session.value.loginAt).toLocaleString('zh-CN', { hour12: false })
})

const loadSummary = async () => {
  loading.value = true
  try {
    const data = await getDashboardSummary()
    notices.value = data.notices || []
    stats.value = data.stats || stats.value
    recentLogs.value = data.recentLogs || []
  } catch (error) {
    ElMessage.error(getRequestErrorMessage(error, '加载欢迎页数据失败'))
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  loadSummary()
  timer.value = window.setInterval(() => {
    now.value = new Date()
  }, 1000)
})

onUnmounted(() => {
  if (timer.value) {
    window.clearInterval(timer.value)
  }
})
</script>

<template>
  <div class="welcome-page" v-loading="loading">
    <el-row :gutter="20">
      <el-col :span="16">
        <el-card class="panel hero-panel" shadow="never">
          <p class="eyebrow">WELCOME</p>
          <h3>欢迎回来，{{ currentUser?.displayName || currentUser?.username || '管理员' }}</h3>
          <p class="hero-text">当前系统已接入登录鉴权、用户管理、组织权限、报表查询与系统设置，适合做统一后台的基础骨架。</p>
          <div class="hero-grid">
            <div class="hero-item">
              <span class="label">当前日期时间</span>
              <strong>{{ currentTimeText }}</strong>
            </div>
            <div class="hero-item">
              <span class="label">本次登录 IP</span>
              <strong>{{ session?.loginIp || '未知' }}</strong>
            </div>
            <div class="hero-item">
              <span class="label">登录时间</span>
              <strong>{{ loginTimeText }}</strong>
            </div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="8">
        <el-card class="panel" shadow="never">
          <template #header>
            <div class="panel-header">
              <span>滚动公告</span>
            </div>
          </template>
          <el-carousel v-if="notices.length > 0" direction="vertical" :autoplay="true" height="180px" indicator-position="none">
            <el-carousel-item v-for="(notice, index) in notices" :key="index">
              <div class="notice-item">{{ notice }}</div>
            </el-carousel-item>
          </el-carousel>
          <el-empty v-else class="panel-empty" description="暂时没有公告，系统运行正常。" :image-size="84" />
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="20" class="stats-row">
      <el-col :span="6">
        <el-card class="panel stat-card" shadow="never">
          <span class="label">用户总数</span>
          <strong>{{ stats.userCount }}</strong>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card class="panel stat-card" shadow="never">
          <span class="label">用户组数量</span>
          <strong>{{ stats.groupCount }}</strong>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card class="panel stat-card" shadow="never">
          <span class="label">权限点数量</span>
          <strong>{{ stats.permissionCount }}</strong>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card class="panel stat-card" shadow="never">
          <span class="label">审计日志数</span>
          <strong>{{ stats.logCount }}</strong>
        </el-card>
      </el-col>
    </el-row>

    <el-card class="panel" shadow="never">
      <template #header>
        <div class="panel-header">
          <span>最新操作记录</span>
        </div>
      </template>
      <el-timeline v-if="recentLogs.length > 0">
        <el-timeline-item v-for="item in recentLogs" :key="item.id" :timestamp="item.createdAt" placement="top">
          <div class="timeline-item">
            <strong>{{ item.module }} / {{ item.action }}</strong>
            <p>{{ item.detail }}</p>
            <span>操作人：{{ item.operator }}</span>
          </div>
        </el-timeline-item>
      </el-timeline>
      <el-empty v-else class="panel-empty" description="还没有最近操作记录，完成一次管理动作后会显示在这里。" :image-size="84" />
    </el-card>
  </div>
</template>

<style scoped>
.welcome-page {
  display: grid;
  gap: 20px;
}

.panel {
  border-radius: 24px;
  background: rgba(255, 255, 255, 0.92);
  box-shadow: 0 24px 60px rgba(31, 45, 61, 0.14);
  backdrop-filter: blur(18px);
}

.hero-panel {
  min-height: 280px;
}

.eyebrow {
  margin: 0 0 8px;
  font-size: 13px;
  font-weight: 700;
  color: #409eff;
  letter-spacing: 0.16em;
}

h3 {
  margin: 0;
  font-size: 32px;
}

.hero-text {
  margin: 14px 0 24px;
  color: #606266;
  line-height: 1.8;
}

.hero-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 16px;
}

.hero-item,
.stat-card {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.label {
  color: #909399;
  font-size: 13px;
}

.hero-item strong,
.stat-card strong {
  font-size: 24px;
}

.notice-item {
  height: 100%;
  display: flex;
  align-items: center;
  padding: 0 12px;
  color: #1f2d3d;
  line-height: 1.9;
}

.stats-row {
  margin: 0 !important;
}

.panel-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.timeline-item p {
  margin: 6px 0;
  color: #606266;
}

.timeline-item span {
  color: #909399;
  font-size: 13px;
}

.panel-empty {
  padding: 18px 0;
}

@media (max-width: 960px) {
  .hero-grid {
    grid-template-columns: 1fr;
  }
}
</style>
