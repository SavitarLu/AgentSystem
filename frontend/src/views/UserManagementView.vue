<script setup>
import { computed, nextTick, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { useRouter } from 'vue-router'
import { createUser, deleteUser, getUsers, updateUser } from '../services/auth'
import { clearAuthSession, getSessionUser } from '../utils/auth'

const router = useRouter()
const loading = ref(false)
const submitting = ref(false)
const users = ref([])
const keyword = ref('')
const dialogVisible = ref(false)
const dialogMode = ref('create')
const formRef = ref()
const currentUser = ref(getSessionUser())

const form = reactive({
  id: null,
  username: '',
  password: '',
})

const filteredUsers = computed(() => {
  const value = keyword.value.trim().toLowerCase()
  if (!value) {
    return users.value
  }
  return users.value.filter((item) => item.username.toLowerCase().includes(value))
})

const isCreateMode = computed(() => dialogMode.value === 'create')

const rules = {
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' },
    { min: 1, max: 50, message: '用户名长度不能超过50', trigger: 'blur' },
  ],
  password: [
    {
      validator: (_rule, value, callback) => {
        if (isCreateMode.value && !value) {
          callback(new Error('请输入密码'))
          return
        }
        if (value && (value.length < 6 || value.length > 100)) {
          callback(new Error('密码长度需在6到100之间'))
          return
        }
        callback()
      },
      trigger: 'blur',
    },
  ],
}

const loadUsers = async () => {
  loading.value = true
  try {
    users.value = await getUsers()
  } finally {
    loading.value = false
  }
}

const openCreateDialog = async () => {
  dialogMode.value = 'create'
  form.id = null
  form.username = ''
  form.password = ''
  dialogVisible.value = true
  await nextTick()
  formRef.value?.clearValidate()
}

const openEditDialog = async (row) => {
  dialogMode.value = 'edit'
  form.id = row.id
  form.username = row.username
  form.password = ''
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

  try {
    if (isCreateMode.value) {
      await createUser({ username: form.username.trim(), password: form.password.trim() })
      ElMessage.success('用户创建成功')
    } else {
      const previousUsername = users.value.find((item) => item.id === form.id)?.username
      const payload = { username: form.username.trim() }
      if (form.password.trim()) {
        payload.password = form.password.trim()
      }
      const updated = await updateUser(form.id, payload)
      ElMessage.success('用户更新成功')

      if (currentUser.value?.id === updated.id && previousUsername !== updated.username) {
        clearAuthSession()
        ElMessage.warning('当前登录用户已改名，请重新登录')
        await router.push('/login')
        return
      }
    }

    dialogVisible.value = false
    await loadUsers()
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '保存用户失败')
  } finally {
    submitting.value = false
  }
}

const handleDelete = async (row) => {
  try {
    await deleteUser(row.id)
    ElMessage.success('用户删除成功')
    if (currentUser.value?.id === row.id) {
      clearAuthSession()
      ElMessage.warning('当前登录用户已被删除，请重新登录')
      await router.push('/login')
      return
    }
    await loadUsers()
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '删除用户失败')
  }
}

onMounted(loadUsers)
</script>

<template>
  <el-card class="panel" shadow="never">
    <template #header>
      <div class="header-row">
        <div>
          <h3>用户管理</h3>
          <p class="helper-text">维护登录账号，支持新增、编辑、删除与检索。</p>
        </div>
        <div class="toolbar">
          <el-input v-model="keyword" placeholder="搜索用户名" clearable style="width: 220px" />
          <el-button @click="loadUsers">刷新</el-button>
          <el-button type="primary" @click="openCreateDialog">新增用户</el-button>
        </div>
      </div>
    </template>

    <el-table :data="filteredUsers" border stripe v-loading="loading">
      <el-table-column prop="id" label="ID" width="100" />
      <el-table-column prop="username" label="用户名" min-width="260" />
      <el-table-column label="操作" width="200" fixed="right">
        <template #default="scope">
          <div class="actions">
            <el-button link type="primary" @click="openEditDialog(scope.row)">编辑</el-button>
            <el-popconfirm title="确定删除这个用户吗？" @confirm="handleDelete(scope.row)">
              <template #reference>
                <el-button link type="danger">删除</el-button>
              </template>
            </el-popconfirm>
          </div>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog v-model="dialogVisible" :title="isCreateMode ? '新增用户' : '编辑用户'" width="460px">
      <el-form ref="formRef" :model="form" :rules="rules" label-position="top">
        <el-form-item label="用户名" prop="username">
          <el-input v-model="form.username" maxlength="50" placeholder="请输入用户名" />
        </el-form-item>
        <el-form-item label="密码" prop="password">
          <el-input
            v-model="form.password"
            type="password"
            show-password
            :placeholder="isCreateMode ? '请输入密码' : '留空表示不修改密码'"
          />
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

@media (max-width: 960px) {
  .header-row,
  .toolbar {
    flex-direction: column;
    align-items: flex-start;
  }
}
</style>
