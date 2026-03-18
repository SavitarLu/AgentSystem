<script setup>
import { computed, nextTick, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { createPermission, deletePermission, getPermissions, updatePermission } from '../services/auth'

const loading = ref(false)
const submitting = ref(false)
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

const rules = {
  code: [{ required: true, message: '请输入权限编码', trigger: 'blur' }],
  name: [{ required: true, message: '请输入权限名称', trigger: 'blur' }],
  module: [{ required: true, message: '请输入所属模块', trigger: 'blur' }],
}

const loadPermissions = async () => {
  loading.value = true
  try {
    permissions.value = await getPermissions()
  } finally {
    loading.value = false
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
    ElMessage.error(error.response?.data?.message || '保存权限失败')
  } finally {
    submitting.value = false
  }
}

const handleDelete = async (row) => {
  try {
    await deletePermission(row.id)
    ElMessage.success('权限删除成功')
    await loadPermissions()
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '删除权限失败')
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
          <el-button @click="loadPermissions">刷新</el-button>
          <el-button type="primary" @click="openCreateDialog">新增权限</el-button>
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
            <el-button link type="primary" @click="openEditDialog(scope.row)">编辑</el-button>
            <el-popconfirm title="确定删除这个权限吗？" @confirm="handleDelete(scope.row)">
              <template #reference>
                <el-button link type="danger">删除</el-button>
              </template>
            </el-popconfirm>
          </div>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog v-model="dialogVisible" :title="isCreateMode ? '新增权限' : '编辑权限'" width="520px">
      <el-form ref="formRef" :model="form" :rules="rules" label-position="top">
        <el-form-item label="权限编码" prop="code">
          <el-input v-model="form.code" placeholder="如 USER_MANAGE" />
        </el-form-item>
        <el-form-item label="权限名称" prop="name">
          <el-input v-model="form.name" placeholder="如 用户管理" />
        </el-form-item>
        <el-form-item label="所属模块" prop="module">
          <el-input v-model="form.module" placeholder="如 组织权限" />
        </el-form-item>
        <el-form-item label="说明">
          <el-input v-model="form.description" type="textarea" :rows="3" placeholder="请输入权限说明" />
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button @click="dialogVisible = false">取消</el-button>
          <el-button type="primary" :loading="submitting" @click="submitForm">保存</el-button>
        </div>
      </template>
    </el-dialog>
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
.dialog-footer {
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
</style>
