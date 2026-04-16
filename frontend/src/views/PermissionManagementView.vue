<script setup>
import { computed, nextTick, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { createPermission, deletePermission, getPermissions, updatePermission } from '../services/auth'
import { confirmDeleteAction } from '../utils/confirm'
import { getRequestErrorMessage } from '../utils/feedback'

const loading = ref(false)
const refreshing = ref(false)
const submitting = ref(false)
const deletingId = ref(null)
const permissions = ref([])
const dialogVisible = ref(false)
const dialogMode = ref('create')
const formRef = ref()

const form = reactive({
  id: null,
  code: '',
  name: '',
  module: '',
  description: '',
})

const isCreateMode = computed(() => dialogMode.value === 'create')
const submitButtonText = computed(() => {
  if (submitting.value) {
    return isCreateMode.value ? '创建中...' : '保存中...'
  }
  return isCreateMode.value ? '创建权限' : '保存修改'
})

const rules = {
  code: [{ required: true, message: '请输入权限编码', trigger: 'blur' }],
  name: [{ required: true, message: '请输入权限名称', trigger: 'blur' }],
  module: [{ required: true, message: '请输入所属模块', trigger: 'blur' }],
}

const loadPermissions = async (options = {}) => {
  const { refreshIndicator = false } = options
  loading.value = true
  if (refreshIndicator) {
    refreshing.value = true
  }
  try {
    permissions.value = await getPermissions()
  } catch (error) {
    ElMessage.error(getRequestErrorMessage(error, '加载权限列表失败'))
  } finally {
    loading.value = false
    refreshing.value = false
  }
}

const resetForm = () => {
  form.id = null
  form.code = ''
  form.name = ''
  form.module = ''
  form.description = ''
}

const openCreateDialog = async () => {
  dialogMode.value = 'create'
  resetForm()
  dialogVisible.value = true
  await nextTick()
  formRef.value?.clearValidate()
}

const openEditDialog = async (row) => {
  dialogMode.value = 'edit'
  form.id = row.id
  form.code = row.code
  form.name = row.name
  form.module = row.module
  form.description = row.description || ''
  dialogVisible.value = true
  await nextTick()
  formRef.value?.clearValidate()
}

const submitForm = async () => {
  if (!formRef.value) {
    return
  }

  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) {
    return
  }

  submitting.value = true
  const payload = {
    code: form.code.trim(),
    name: form.name.trim(),
    module: form.module.trim(),
    description: form.description.trim(),
  }

  try {
    if (isCreateMode.value) {
      await createPermission(payload)
      ElMessage.success('权限创建成功')
    } else {
      await updatePermission(form.id, payload)
      ElMessage.success('权限更新成功')
    }
    dialogVisible.value = false
    await loadPermissions()
  } catch (error) {
    ElMessage.error(getRequestErrorMessage(error, '保存权限失败'))
  } finally {
    submitting.value = false
  }
}

const handleDelete = async (row) => {
  try {
    if (deletingId.value) {
      return
    }

    const confirmed = await confirmDeleteAction(`确定删除权限 "${row.code}" 吗？`)
    if (!confirmed) {
      return
    }

    deletingId.value = row.id
    await deletePermission(row.id)
    ElMessage.success('权限删除成功')
    await loadPermissions()
  } catch (error) {
    ElMessage.error(getRequestErrorMessage(error, '删除权限失败'))
  } finally {
    deletingId.value = null
  }
}

onMounted(loadPermissions)
</script>

<template>
  <el-card class="panel" shadow="never">
    <template #header>
      <div class="header-row">
        <div>
          <h3>权限管理</h3>
          <p class="helper-text">维护菜单与操作权限点，可供用户组统一分配。</p>
        </div>
        <div class="toolbar">
          <el-button :loading="refreshing" @click="loadPermissions({ refreshIndicator: true })">刷新</el-button>
          <el-button type="primary" :disabled="submitting || deletingId !== null" @click="openCreateDialog">新增权限</el-button>
        </div>
      </div>
    </template>

    <el-table :data="permissions" border stripe v-loading="loading">
      <el-table-column prop="code" label="权限编码" min-width="180" />
      <el-table-column prop="name" label="权限名称" min-width="180" />
      <el-table-column prop="module" label="所属模块" min-width="160" />
      <el-table-column prop="description" label="说明" min-width="260" />
      <el-table-column label="操作" width="200" fixed="right">
        <template #default="scope">
          <div class="actions">
            <el-button link type="primary" :disabled="submitting || deletingId !== null" @click="openEditDialog(scope.row)">编辑</el-button>
            <el-button
              link
              type="danger"
              :loading="deletingId === scope.row.id"
              :disabled="submitting || (deletingId !== null && deletingId !== scope.row.id)"
              @click="handleDelete(scope.row)"
            >
              删除
            </el-button>
          </div>
        </template>
      </el-table-column>
      <template #empty>
        <el-empty class="table-empty" description="当前没有权限点，先补充基础权限再分配给用户组。" :image-size="88" />
      </template>
    </el-table>

    <el-drawer
      v-model="dialogVisible"
      class="form-drawer"
      :title="isCreateMode ? '新增权限' : '编辑权限'"
      direction="rtl"
      size="min(520px, 92vw)"
      append-to-body
      :close-on-click-modal="false"
      :close-on-press-escape="!submitting"
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-position="top">
        <el-form-item label="权限编码" prop="code">
          <el-input v-model="form.code" :disabled="submitting" placeholder="如 USER_MANAGE" />
        </el-form-item>
        <el-form-item label="权限名称" prop="name">
          <el-input v-model="form.name" :disabled="submitting" placeholder="如 用户管理" />
        </el-form-item>
        <el-form-item label="所属模块" prop="module">
          <el-input v-model="form.module" :disabled="submitting" placeholder="如 组织权限" />
        </el-form-item>
        <el-form-item label="说明">
          <el-input v-model="form.description" :disabled="submitting" type="textarea" :rows="3" placeholder="请输入权限说明" />
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="drawer-footer">
          <el-button :disabled="submitting" @click="dialogVisible = false">取消</el-button>
          <el-button type="primary" :loading="submitting" @click="submitForm">{{ submitButtonText }}</el-button>
        </div>
      </template>
    </el-drawer>
  </el-card>
</template>

<style scoped>
.panel {
  border-radius: 24px;
  background: rgba(255, 255, 255, 0.92);
  box-shadow: 0 24px 60px rgba(31, 45, 61, 0.14);
  backdrop-filter: blur(18px);
}

.header-row,
.toolbar,
.actions,
.drawer-footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.header-row {
  align-items: flex-start;
}

h3 {
  margin: 0;
  font-size: 24px;
}

.helper-text {
  margin: 8px 0 0;
  color: #606266;
}

.form-drawer :deep(.el-drawer__header) {
  margin-bottom: 0;
  padding-bottom: 20px;
}

.form-drawer :deep(.el-drawer__body) {
  padding-top: 8px;
}

.table-empty {
  padding: 28px 0;
}
</style>
