<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { confirmDeleteAction } from '../utils/confirm'
import {
  createBabyCareRecord,
  deleteBabyCareRecord,
  getBabyCareProfile,
  getBabyCareRecords,
  getBabyCareReport,
  updateBabyCareProfile,
} from '../services/auth'
import { getRequestErrorMessage } from '../utils/feedback'

const recordTypes = [
  { label: '喝奶', value: 'FEEDING' },
  { label: '便便', value: 'STOOL' },
]

const loading = ref(false)
const submitting = ref(false)
const profileSaving = ref(false)
const deletingId = ref(null)
const profileFormRef = ref()
const formRef = ref()
const records = ref([])
const report = ref({
  summary: { feedingCount: 0, stoolCount: 0, totalAmountMl: 0, lastFeedingAt: '', lastStoolAt: '' },
  days: [],
  records: [],
})
const todayReport = ref({
  summary: { feedingCount: 0, stoolCount: 0, totalAmountMl: 0, lastFeedingAt: '', lastStoolAt: '' },
  days: [],
  records: [],
})

const profileForm = reactive({
  birthDate: '',
})

const form = reactive({
  type: 'FEEDING',
  occurredAt: '',
  amountMl: null,
  note: '',
})

const filters = reactive({
  type: '',
  dateRange: [],
})

const reportRange = ref([])

const profileButtonText = computed(() => (profileSaving.value ? '保存中...' : profileForm.birthDate ? '保存出生日期' : '先保存出生日期'))
const submitButtonText = computed(() => (submitting.value ? '记录中...' : '保存记录'))
const todayTotalAmountMl = computed(() => todayReport.value?.summary?.totalAmountMl || 0)
const emptyDescription = computed(() => {
  if (filters.type || filters.dateRange?.length === 2) {
    return '当前筛选条件下没有宝宝照护记录。'
  }
  return '还没有宝宝照护记录，先添加一次喝奶或便便时间。'
})

const createDateTimeValue = (date = new Date()) => {
  const pad = (value) => String(value).padStart(2, '0')
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}T${pad(date.getHours())}:${pad(date.getMinutes())}:00`
}

const createDateValue = (date = new Date()) => {
  const pad = (value) => String(value).padStart(2, '0')
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}`
}

const resetForm = () => {
  form.type = 'FEEDING'
  form.occurredAt = createDateTimeValue()
  form.amountMl = null
  form.note = ''
  formRef.value?.clearValidate()
}

const formatDateTime = (value) => {
  if (!value) {
    return '-'
  }
  return value.replace('T', ' ').slice(0, 16)
}

const formatAmount = (amountMl) => {
  if (amountMl === null || amountMl === undefined) {
    return '-'
  }
  return `${amountMl} ml`
}

const formatReferenceTotal = (reference) => {
  if (!reference?.dailyTotalRange) {
    return '-'
  }
  return `${reference.dailyTotalRange} ml`
}

const formatFeedingReference = (reference) => {
  if (!reference) {
    return '-'
  }
  const intervalText = reference.intervalHoursRange ? `，间隔 ${reference.intervalHoursRange}h` : ''
  return `单次 ${reference.singleAmountRange} ml，每日 ${reference.dailyCountRange} 次${intervalText}`
}

const resolveComparisonTag = (status) => {
  const tagMap = {
    IN_RANGE: 'success',
    LOW: 'warning',
    HIGH: 'danger',
  }
  return tagMap[status] || 'info'
}

const formatDailyTotalComparison = (row) => {
  if (row.dailyTotalStatus === 'LOW') {
    return `偏低 ${Math.abs(row.dailyTotalDiffMl || 0)} ml`
  }
  if (row.dailyTotalStatus === 'HIGH') {
    return `偏高 ${Math.abs(row.dailyTotalDiffMl || 0)} ml`
  }
  return row.dailyTotalStatusName || '-'
}

const disableFutureDate = (date) => date.getTime() > Date.now()

const loadData = async () => {
  loading.value = true
  try {
    const recordParams = {}
    if (filters.type) {
      recordParams.type = filters.type
    }
    if (filters.dateRange?.length === 2) {
      recordParams.startTime = `${filters.dateRange[0]}T00:00:00`
      recordParams.endTime = `${filters.dateRange[1]}T23:59:59`
    }

    const reportParams = {}
    if (reportRange.value?.length === 2) {
      reportParams.startDate = reportRange.value[0]
      reportParams.endDate = reportRange.value[1]
    }
    const today = createDateValue()

    const [profileData, recordsData, reportData, todayReportData] = await Promise.all([
      getBabyCareProfile(),
      getBabyCareRecords(recordParams),
      getBabyCareReport(reportParams),
      getBabyCareReport({ startDate: today, endDate: today }),
    ])
    profileForm.birthDate = profileData.birthDate || ''
    records.value = recordsData
    report.value = reportData
    todayReport.value = todayReportData
  } catch (error) {
    ElMessage.error(getRequestErrorMessage(error, '加载宝宝记录失败'))
  } finally {
    loading.value = false
  }
}

const saveProfile = async () => {
  if (!profileFormRef.value || profileSaving.value) {
    return
  }

  const valid = await profileFormRef.value.validate().catch(() => false)
  if (!valid) {
    return
  }

  profileSaving.value = true
  try {
    const profile = await updateBabyCareProfile({ birthDate: profileForm.birthDate })
    profileForm.birthDate = profile.birthDate || ''
    ElMessage.success('宝宝出生日期已保存')
    await loadData()
  } catch (error) {
    ElMessage.error(getRequestErrorMessage(error, '保存出生日期失败'))
  } finally {
    profileSaving.value = false
  }
}

const submitRecord = async () => {
  if (!formRef.value || submitting.value) {
    return
  }

  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) {
    return
  }

  submitting.value = true
  try {
    await createBabyCareRecord({
      type: form.type,
      occurredAt: form.occurredAt,
      amountMl: form.type === 'FEEDING' ? form.amountMl : null,
      note: form.note.trim() || null,
    })
    ElMessage.success('宝宝记录已保存')
    resetForm()
    await loadData()
  } catch (error) {
    ElMessage.error(getRequestErrorMessage(error, '保存宝宝记录失败'))
  } finally {
    submitting.value = false
  }
}

const resetFilters = async () => {
  filters.type = ''
  filters.dateRange = []
  await loadData()
}

const resetReportRange = async () => {
  const end = new Date()
  const start = new Date()
  start.setDate(end.getDate() - 6)
  reportRange.value = [createDateValue(start), createDateValue(end)]
  await loadData()
}

const handleDelete = async (row) => {
  if (deletingId.value) {
    return
  }

  const confirmed = await confirmDeleteAction(`确定删除这条${row.typeName}记录吗？`)
  if (!confirmed) {
    return
  }

  deletingId.value = row.id
  try {
    await deleteBabyCareRecord(row.id)
    ElMessage.success('宝宝记录已删除')
    await loadData()
  } catch (error) {
    ElMessage.error(getRequestErrorMessage(error, '删除宝宝记录失败'))
  } finally {
    deletingId.value = null
  }
}

const rules = {
  type: [{ required: true, message: '请选择记录类型', trigger: 'change' }],
  occurredAt: [{ required: true, message: '请选择发生时间', trigger: 'change' }],
  amountMl: [
    {
      validator: (_rule, value, callback) => {
        if (form.type === 'FEEDING' && value !== null && value !== undefined && value !== '' && (value < 0 || value > 2000)) {
          callback(new Error('奶量需在0到2000ml之间'))
          return
        }
        callback()
      },
      trigger: 'change',
    },
  ],
}

const profileRules = {
  birthDate: [{ required: true, message: '请选择宝宝出生日期', trigger: 'change' }],
}

onMounted(() => {
  resetForm()
  const end = new Date()
  const start = new Date()
  start.setDate(end.getDate() - 6)
  reportRange.value = [createDateValue(start), createDateValue(end)]
  loadData()
})
</script>

<template>
  <div class="page-grid">
    <el-card class="panel" shadow="never">
      <template #header>
        <div class="header-row">
          <div>
            <h3>宝宝资料</h3>
            <p class="helper-text">出生日期只需要保存一次，报表会按日龄自动对照参考奶量。</p>
          </div>
          <el-tag v-if="profileForm.birthDate" type="success" effect="light">已填写</el-tag>
        </div>
      </template>

      <el-form ref="profileFormRef" :model="profileForm" :rules="profileRules" class="profile-form" label-position="top">
        <el-form-item label="出生日期" prop="birthDate">
          <el-date-picker
            v-model="profileForm.birthDate"
            :disabled="profileSaving"
            :disabled-date="disableFutureDate"
            type="date"
            value-format="YYYY-MM-DD"
            placeholder="选择宝宝出生日期"
          />
        </el-form-item>
        <el-form-item class="form-actions">
          <el-button type="primary" :loading="profileSaving" @click="saveProfile">{{ profileButtonText }}</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card class="panel" shadow="never">
      <template #header>
        <div class="header-row">
          <div>
            <h3>宝宝记录</h3>
            <p class="helper-text">记录喝奶和便便时间，随手补充奶量与备注。</p>
          </div>
        </div>
      </template>

      <el-form ref="formRef" :model="form" :rules="rules" class="record-form" label-position="top">
        <el-form-item label="类型" prop="type">
          <el-radio-group v-model="form.type" :disabled="submitting">
            <el-radio-button v-for="item in recordTypes" :key="item.value" :label="item.value">
              {{ item.label }}
            </el-radio-button>
          </el-radio-group>
        </el-form-item>

        <el-form-item label="时间" prop="occurredAt">
          <el-date-picker
            v-model="form.occurredAt"
            :disabled="submitting"
            type="datetime"
            value-format="YYYY-MM-DDTHH:mm:ss"
            placeholder="选择时间"
          />
        </el-form-item>

        <el-form-item v-if="form.type === 'FEEDING'" label="奶量 ml" prop="amountMl">
          <el-input-number
            v-model="form.amountMl"
            :disabled="submitting"
            :min="0"
            :max="2000"
            :step="10"
            controls-position="right"
            class="amount-input"
          />
        </el-form-item>

        <el-form-item label="备注">
          <el-input v-model="form.note" :disabled="submitting" maxlength="255" clearable placeholder="可写奶粉、母乳、颜色、状态等" />
        </el-form-item>

        <el-form-item class="form-actions">
          <el-button :disabled="submitting" @click="resetForm">重置</el-button>
          <el-button type="primary" :loading="submitting" @click="submitRecord">{{ submitButtonText }}</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <div class="stats-grid">
      <el-card class="panel stat-card" shadow="never"><span>喝奶次数</span><strong>{{ report.summary.feedingCount }}</strong></el-card>
      <el-card class="panel stat-card" shadow="never"><span>便便次数</span><strong>{{ report.summary.stoolCount }}</strong></el-card>
      <el-card class="panel stat-card" shadow="never"><span>今日奶量</span><strong>{{ todayTotalAmountMl }} ml</strong></el-card>
      <el-card class="panel stat-card" shadow="never"><span>最近喝奶</span><strong>{{ formatDateTime(report.summary.lastFeedingAt) }}</strong></el-card>
    </div>

    <el-card class="panel" shadow="never">
      <template #header>
        <div class="header-row">
          <div>
            <h3>照护报表</h3>
            <p class="helper-text">按日期汇总宝宝喝奶、便便和奶量变化。</p>
          </div>
          <div class="toolbar">
            <el-date-picker
              v-model="reportRange"
              :disabled="loading"
              type="daterange"
              start-placeholder="开始日期"
              end-placeholder="结束日期"
              value-format="YYYY-MM-DD"
            />
            <el-button :disabled="loading" @click="resetReportRange">最近7天</el-button>
            <el-button type="primary" :loading="loading" @click="loadData">刷新报表</el-button>
          </div>
        </div>
      </template>

      <el-table :data="report.days" border stripe v-loading="loading">
        <el-table-column prop="date" label="日期" min-width="130" />
        <el-table-column label="日龄" min-width="110">
          <template #default="scope">{{ scope.row.ageLabel || '-' }}</template>
        </el-table-column>
        <el-table-column prop="feedingCount" label="喝奶次数" min-width="120" />
        <el-table-column label="总奶量" min-width="120">
          <template #default="scope">{{ scope.row.totalAmountMl }} ml</template>
        </el-table-column>
        <el-table-column label="参考总量" min-width="140">
          <template #default="scope">{{ formatReferenceTotal(scope.row.feedingReference) }}</template>
        </el-table-column>
        <el-table-column label="总量对比" min-width="140">
          <template #default="scope">
            <el-tag :type="resolveComparisonTag(scope.row.dailyTotalStatus)" effect="light">
              {{ formatDailyTotalComparison(scope.row) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="喂养参考" min-width="260" show-overflow-tooltip>
          <template #default="scope">{{ formatFeedingReference(scope.row.feedingReference) }}</template>
        </el-table-column>
        <el-table-column prop="stoolCount" label="便便次数" min-width="120" />
        <el-table-column label="第一条记录" min-width="170">
          <template #default="scope">{{ formatDateTime(scope.row.firstRecordAt) }}</template>
        </el-table-column>
        <el-table-column label="最后一条记录" min-width="170">
          <template #default="scope">{{ formatDateTime(scope.row.lastRecordAt) }}</template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-card class="panel" shadow="never">
      <template #header>
        <div class="header-row">
          <div>
            <h3>记录明细</h3>
            <p class="helper-text">按类型和日期筛选宝宝照护记录。</p>
          </div>
        </div>
      </template>

      <el-form inline class="filter-form">
        <el-form-item label="类型">
          <el-select v-model="filters.type" :disabled="loading" clearable placeholder="全部类型" style="width: 160px">
            <el-option v-for="item in recordTypes" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="日期范围">
          <el-date-picker
            v-model="filters.dateRange"
            :disabled="loading"
            type="daterange"
            start-placeholder="开始日期"
            end-placeholder="结束日期"
            value-format="YYYY-MM-DD"
          />
        </el-form-item>
        <el-form-item>
          <el-button :disabled="loading" @click="resetFilters">重置</el-button>
          <el-button type="primary" :loading="loading" @click="loadData">查询</el-button>
        </el-form-item>
      </el-form>

      <el-table :data="records" border stripe v-loading="loading">
        <el-table-column label="时间" min-width="180">
          <template #default="scope">{{ formatDateTime(scope.row.occurredAt) }}</template>
        </el-table-column>
        <el-table-column prop="typeName" label="类型" min-width="100" />
        <el-table-column label="奶量" min-width="100">
          <template #default="scope">{{ formatAmount(scope.row.amountMl) }}</template>
        </el-table-column>
        <el-table-column prop="note" label="备注" min-width="240" show-overflow-tooltip />
        <el-table-column prop="createdBy" label="记录人" min-width="120" />
        <el-table-column label="操作" width="120" fixed="right">
          <template #default="scope">
            <el-button link type="danger" :loading="deletingId === scope.row.id" @click="handleDelete(scope.row)">删除</el-button>
          </template>
        </el-table-column>
        <template #empty>
          <el-empty class="table-empty" :description="emptyDescription" :image-size="88" />
        </template>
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

.header-row,
.toolbar {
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

.profile-form,
.record-form,
.filter-form {
  display: flex;
  flex-wrap: wrap;
  align-items: flex-start;
  gap: 12px 18px;
}

.form-actions {
  align-self: flex-end;
}

.amount-input {
  width: 160px;
}

.stats-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 20px;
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
  font-size: 24px;
  line-height: 1.2;
}

.toolbar {
  align-items: center;
  flex-wrap: wrap;
}

.table-empty {
  padding: 28px 0;
}

@media (max-width: 960px) {
  .header-row,
  .toolbar {
    flex-direction: column;
    align-items: flex-start;
  }

  .stats-grid {
    grid-template-columns: 1fr;
  }
}
</style>
