<script setup>
import { computed, nextTick, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { createGroup, deleteGroup, getGroups, getPermissions, getUsers, updateGroup } from '../services/auth'

const loading = ref(false)
const submitting = ref(false)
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
  const [users, permissions] = await Promise.all([getUsers(), getPermissions()])
  userOptions.value = users
  permissionOptions.value = permissions
}

const loadGroups = async () => {
  loading.value = true
  try {
    groups.value = await getGroups()
  } finally {
    loading.value = false
  }
}

const loadAll = async () => {
  await Promise.all([loadOptions(), loadGroups()])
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
    await loadGroups()
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '保存用户组失败')
  } finally {
    submitting.value = false
  }
}

const handleDelete = async (row) => {
  try {
    await deleteGroup(row.id)
    ElMessage.success('用户组删除成功')
    await loadGroups()
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '删除用户组失败')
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
          <el-button @click="loadAll">刷新</el-button>
          <el-button type="primary" @click="openCreateDialog">新增用户组</el-button>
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
            <el-button link type="primary" @click="openEditDialog(scope.row)">编辑</el-button>
            <el-popconfirm title="确定删除这个用户组吗？" @confirm="handleDelete(scope.row)">
              <template #reference>
                <el-button link type="danger">删除</el-button>
              </template>
            </el-popconfirm>
          </div>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog v-model="dialogVisible" :title="isCreateMode ? '新增用户组' : '编辑用户组'" width="560px">
      <el-form ref="formRef" :model="form" :rules="rules" label-position="top">
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="编码" prop="code">
              <el-input v-model="form.code" maxlength="50" placeholder="如 ADMIN" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="名称" prop="name">
              <el-input v-model="form.name" maxlength="100" placeholder="请输入名称" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="说明">
          <el-input v-model="form.description" maxlength="255" placeholder="请输入用户组说明" />
        </el-form-item>
        <el-form-item label="绑定用户">
          <el-select v-model="form.userIds" multiple filterable placeholder="请选择用户" style="width: 100%">
            <el-option v-for="item in userOptions" :key="item.id" :label="item.username" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="绑定权限">
          <el-select v-model="form.permissionIds" multiple filterable placeholder="请选择权限" style="width: 100%">
            <el-option v-for="item in permissionOptions" :key="item.id" :label="`${item.module} / ${item.code}`" :value="item.id" />
          </el-select>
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

.tag-item {
  margin: 0 8px 8px 0;
}
</style>
