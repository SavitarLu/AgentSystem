<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { getReportData } from '../services/auth'

const loading = ref(false)
const modules = ['登录鉴权', '用户管理', '用户组管理', '权限管理', '系统设置']
const filters = reactive({
  module: '',
  keyword: '',
  dateRange: [],
})
const stats = ref({ userCount: 0, groupCount: 0, permissionCount: 0, settingCount: 0, logCount: 0 })
const total = ref(0)
const logs = ref([])

const loadReports = async () => {
  loading.value = true
  try {
    const params = {}
    if (filters.module) {
      params.module = filters.module
    }
    if (filters.keyword.trim()) {
      params.keyword = filters.keyword.trim()
    }
    if (filters.dateRange?.length === 2) {
      params.startTime = filters.dateRange[0]
      params.endTime = filters.dateRange[1]
    }
    const data = await getReportData(params)
    stats.value = data.stats
    total.value = data.total
    logs.value = data.logs
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '加载报表失败')
  } finally {
    loading.value = false
  }
}

const resetFilters = async () => {
  filters.module = ''
  filters.keyword = ''
  filters.dateRange = []
  await loadReports()
}

onMounted(loadReports)
</script>

<template>
  <div class="page-grid">
    <el-card class="panel" shadow="never">
      <template #header>
        <div class="header-row">
          <div>
            <h3>报表查询</h3>
            <p class="helper-text">按模块、关键字、时间范围过滤系统审计日志。</p>
          </div>
        </div>
      </template>

      <el-form inline class="filter-form">
        <el-form-item label="模块">
          <el-select v-model="filters.module" clearable placeholder="全部模块" style="width: 180px">
            <el-option v-for="item in modules" :key="item" :label="item" :value="item" />
          </el-select>
        </el-form-item>
        <el-form-item label="关键字">
          <el-input v-model="filters.keyword" placeholder="搜索动作、详情、操作人" clearable style="width: 240px" />
        </el-form-item>
        <el-form-item label="时间范围">
          <el-date-picker
            v-model="filters.dateRange"
            type="datetimerange"
            start-placeholder="开始时间"
            end-placeholder="结束时间"
            value-format="YYYY-MM-DDTHH:mm:ss"
          />
        </el-form-item>
        <el-form-item>
          <el-button @click="resetFilters">重置</el-button>
          <el-button type="primary" @click="loadReports">查询</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-row :gutter="20">
      <el-col :span="6"><el-card class="panel stat-card" shadow="never"><span>用户总数</span><strong>{{ stats.userCount }}</strong></el-card></el-col>
      <el-col :span="6"><el-card class="panel stat-card" shadow="never"><span>用户组</span><strong>{{ stats.groupCount }}</strong></el-card></el-col>
      <el-col :span="6"><el-card class="panel stat-card" shadow="never"><span>权限点</span><strong>{{ stats.permissionCount }}</strong></el-card></el-col>
      <el-col :span="6"><el-card class="panel stat-card" shadow="never"><span>筛选结果</span><strong>{{ total }}</strong></el-card></el-col>
    </el-row>

    <el-card class="panel" shadow="never">
      <el-table :data="logs" border stripe v-loading="loading">
        <el-table-column prop="createdAt" label="时间" min-width="180" />
        <el-table-column prop="module" label="模块" min-width="140" />
        <el-table-column prop="action" label="动作" min-width="140" />
        <el-table-column prop="operator" label="操作人" min-width="140" />
        <el-table-column prop="detail" label="详情" min-width="320" />
      </el-table>
    </el-card>
  </div>
</template>

<style scoped>
.page-grid {
  display: grid;
  gap: 20px;
}

.panel {
  border-radius: 24px;
  background: rgba(255, 255, 255, 0.92);
  box-shadow: 0 24px 60px rgba(31, 45, 61, 0.14);
  backdrop-filter: blur(18px);
}

.header-row {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
}

h3 {
  margin: 0;
  font-size: 24px;
}

.helper-text {
  margin: 8px 0 0;
  color: #606266;
}

.filter-form {
  display: flex;
  flex-wrap: wrap;
  gap: 12px 0;
}

.stat-card {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.stat-card span {
  color: #909399;
  font-size: 13px;
}

.stat-card strong {
  font-size: 28px;
}
</style>
