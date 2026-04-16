<script setup>
import { computed, nextTick, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { createGroup, deleteGroup, getGroups, getPermissions, getUsers, updateGroup } from '../services/auth'
import { confirmDeleteAction } from '../utils/confirm'
import { getRequestErrorMessage } from '../utils/feedback'

const loading = ref(false)
const refreshing = ref(false)
const submitting = ref(false)
const deletingId = ref(null)
const groups = ref([])
const userOptions = ref([])
const permissionOptions = ref([])
const dialogVisible = ref(false)
const dialogMode = ref('create')
const formRef = ref()

const form = reactive({
  id: null,
  code: '',
  name: '',
  description: '',
  userIds: [],
  permissionIds: [],
})

const isCreateMode = computed(() => dialogMode.value === 'create')
const submitButtonText = computed(() => {
  if (submitting.value) {
    return isCreateMode.value ? '创建中...' : '保存中...'
  }
  return isCreateMode.value ? '创建用户组' : '保存修改'
})

const rules = {
  code: [
    { required: true, message: '请输入用户组编码', trigger: 'blur' },
    { max: 50, message: '用户组编码长度不能超过50', trigger: 'blur' },
  ],
  name: [
    { required: true, message: '请输入用户组名称', trigger: 'blur' },
    { max: 100, message: '用户组名称长度不能超过100', trigger: 'blur' },
  ],
}

const loadOptions = async () => {
  try {
    const [users, permissions] = await Promise.all([getUsers(), getPermissions()])
    userOptions.value = users
    permissionOptions.value = permissions
  } catch (error) {
    ElMessage.error(getRequestErrorMessage(error, '加载用户组选项失败'))
    throw error
  }
}

const loadGroups = async (options = {}) => {
  const { refreshIndicator = false } = options
  loading.value = true
  if (refreshIndicator) {
    refreshing.value = true
  }
  try {
    groups.value = await getGroups()
  } catch (error) {
    ElMessage.error(getRequestErrorMessage(error, '加载用户组列表失败'))
  } finally {
    loading.value = false
    refreshing.value = false
  }
}

const loadAll = async (options = {}) => {
  const { refreshIndicator = false } = options
  await Promise.all([loadOptions(), loadGroups({ refreshIndicator })])
}

const resetForm = () => {
  form.id = null
  form.code = ''
  form.name = ''
  form.description = ''
  form.userIds = []
  form.permissionIds = []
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
  form.description = row.description || ''
  form.userIds = [...(row.userIds || [])]
  form.permissionIds = [...(row.permissionIds || [])]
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
    description: form.description.trim(),
    userIds: form.userIds,
    permissionIds: form.permissionIds,
  }

  try {
    if (isCreateMode.value) {
      await createGroup(payload)
      ElMessage.success('用户组创建成功')
    } else {
      await updateGroup(form.id, payload)
      ElMessage.success('用户组更新成功')
    }
    dialogVisible.value = false
    await loadGroups({ refreshIndicator: false })
  } catch (error) {
    ElMessage.error(getRequestErrorMessage(error, '保存用户组失败'))
  } finally {
    submitting.value = false
  }
}

const handleDelete = async (row) => {
  try {
    if (deletingId.value) {
      return
    }

    const confirmed = await confirmDeleteAction(`确定删除用户组 "${row.name}" 吗？`)
    if (!confirmed) {
      return
    }

    deletingId.value = row.id
    await deleteGroup(row.id)
    ElMessage.success('用户组删除成功')
    await loadGroups()
  } catch (error) {
    ElMessage.error(getRequestErrorMessage(error, '删除用户组失败'))
  } finally {
    deletingId.value = null
  }
}

onMounted(loadAll)
</script>

<template>
  <el-card class="panel" shadow="never">
    <template #header>
      <div class="header-row">
        <div>
          <h3>用户组管理</h3>
          <p class="helper-text">按用户组聚合用户和权限，便于做批量授权。</p>
        </div>
        <div class="toolbar">
          <el-button :loading="refreshing" @click="loadAll({ refreshIndicator: true })">刷新</el-button>
          <el-button type="primary" :disabled="submitting || deletingId !== null" @click="openCreateDialog">新增用户组</el-button>
        </div>
      </div>
    </template>

    <el-table :data="groups" border stripe v-loading="loading">
      <el-table-column prop="code" label="编码" min-width="160" />
      <el-table-column prop="name" label="名称" min-width="180" />
      <el-table-column label="成员" min-width="220">
        <template #default="scope">
          <el-tag v-for="name in scope.row.usernames" :key="name" class="tag-item">{{ name }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="权限编码" min-width="260">
        <template #default="scope">
          <el-tag v-for="code in scope.row.permissionCodes" :key="code" type="success" class="tag-item">{{ code }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="description" label="说明" min-width="220" />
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
        <el-empty class="table-empty" description="当前还没有用户组，建议先创建组织分组方案。" :image-size="88" />
      </template>
    </el-table>

    <el-drawer
      v-model="dialogVisible"
      class="form-drawer"
      :title="isCreateMode ? '新增用户组' : '编辑用户组'"
      direction="rtl"
      size="min(560px, 92vw)"
      append-to-body
      :close-on-click-modal="false"
      :close-on-press-escape="!submitting"
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-position="top">
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="编码" prop="code">
              <el-input v-model="form.code" :disabled="submitting" maxlength="50" placeholder="如 ADMIN" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="名称" prop="name">
              <el-input v-model="form.name" :disabled="submitting" maxlength="100" placeholder="请输入名称" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="说明">
          <el-input v-model="form.description" :disabled="submitting" maxlength="255" placeholder="请输入用户组说明" />
        </el-form-item>
        <el-form-item label="绑定用户">
          <el-select v-model="form.userIds" :disabled="submitting" multiple filterable placeholder="请选择用户" style="width: 100%">
            <el-option v-for="item in userOptions" :key="item.id" :label="item.username" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="绑定权限">
          <el-select v-model="form.permissionIds" :disabled="submitting" multiple filterable placeholder="请选择权限" style="width: 100%">
            <el-option v-for="item in permissionOptions" :key="item.id" :label="`${item.module} / ${item.code}`" :value="item.id" />
          </el-select>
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

.tag-item {
  margin: 0 8px 8px 0;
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
