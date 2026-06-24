<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { getSettings, updateSetting } from '../services/auth'
import { getRequestErrorMessage } from '../utils/feedback'

const loading = ref(false)
const savingIds = ref([])
const settings = ref([])
const draftValues = reactive({})
const settingHints = {}

const groupedSettings = computed(() => {
  return settings.value.reduce((acc, item) => {
    if (!acc[item.category]) {
      acc[item.category] = []
    }
    acc[item.category].push(item)
    return acc
  }, {})
})
const categoryEntries = computed(() => Object.entries(groupedSettings.value))
const getSettingHint = (settingKey) => settingHints[settingKey] || ''

const loadSettings = async () => {
  loading.value = true
  try {
    const data = await getSettings()
    settings.value = data
    data.forEach((item) => {
      draftValues[item.id] = item.value
    })
  } catch (error) {
    ElMessage.error(getRequestErrorMessage(error, '加载系统设置失败'))
  } finally {
    loading.value = false
  }
}

const saveSetting = async (item) => {
  if (savingIds.value.includes(item.id)) {
    return
  }

  savingIds.value = [...savingIds.value, item.id]
  try {
    const updated = await updateSetting(item.id, { value: String(draftValues[item.id] ?? '').trim() })
    const target = settings.value.find((entry) => entry.id === item.id)
    if (target) {
      target.value = updated.value
      draftValues[item.id] = updated.value
    }
    ElMessage.success(`已保存 ${item.name}`)
  } catch (error) {
    ElMessage.error(getRequestErrorMessage(error, '保存系统设置失败'))
  } finally {
    savingIds.value = savingIds.value.filter((id) => id !== item.id)
  }
}

onMounted(loadSettings)
</script>

<template>
  <div class="page-grid" v-loading="loading">
    <el-card v-if="categoryEntries.length === 0 && !loading" class="panel empty-panel" shadow="never">
      <el-empty description="当前没有系统配置项，初始化后会展示在这里。" :image-size="96" />
    </el-card>

    <el-card v-for="[category, items] in categoryEntries" :key="category" class="panel" shadow="never">
      <template #header>
        <div class="header-row">
          <div>
            <h3>{{ category }}</h3>
            <p class="helper-text">维护该分类下的系统配置项。</p>
          </div>
        </div>
      </template>

      <div class="setting-list">
        <div v-for="item in items" :key="item.id" class="setting-item">
          <div>
            <strong>{{ item.name }}</strong>
            <p>{{ item.settingKey }}</p>
            <p v-if="getSettingHint(item.settingKey)" class="setting-hint">{{ getSettingHint(item.settingKey) }}</p>
          </div>
          <div class="setting-editor">
            <el-input v-model="draftValues[item.id]" :disabled="savingIds.includes(item.id)" type="textarea" :rows="2" />
            <el-button type="primary" :loading="savingIds.includes(item.id)" @click="saveSetting(item)">
              {{ savingIds.includes(item.id) ? '保存中...' : '保存' }}
            </el-button>
          </div>
        </div>
      </div>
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
}

h3 {
  margin: 0;
  font-size: 24px;
}

.helper-text {
  margin: 8px 0 0;
  color: #606266;
}

.setting-list {
  display: grid;
  gap: 16px;
}

.setting-item {
  display: grid;
  grid-template-columns: 220px 1fr;
  gap: 20px;
  padding: 18px 0;
  border-bottom: 1px solid rgba(31, 45, 61, 0.08);
}

.setting-item:last-child {
  border-bottom: none;
}

.setting-item p {
  margin: 8px 0 0;
  color: #909399;
}

.setting-hint {
  font-size: 13px;
  line-height: 1.6;
}

.setting-editor {
  display: flex;
  gap: 12px;
  align-items: flex-start;
}

.setting-editor .el-input {
  flex: 1;
}

.empty-panel {
  padding: 12px 0;
}

@media (max-width: 960px) {
  .setting-item {
    grid-template-columns: 1fr;
  }

  .setting-editor {
    flex-direction: column;
  }
}
</style>
