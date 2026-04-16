<script setup>
import { computed, nextTick, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { useRouter } from 'vue-router'
import { createUser, deleteUser, getCurrentUser, getUsers, updateUser } from '../services/auth'
import { confirmDeleteAction } from '../utils/confirm'
import { getRequestErrorMessage } from '../utils/feedback'
import { clearAuthSession, getAuthSession, saveAuthSession } from '../utils/auth'

const router = useRouter()
const pageLoading = ref(true)
const tableLoading = ref(false)
const submitting = ref(false)
const currentUser = ref(getAuthSession()?.user || null)
const users = ref([])
const dialogVisible = ref(false)
const dialogMode = ref('create')
const formRef = ref()

const form = reactive({
  id: null,
  username: '',
  password: '',
})

const isCreateMode = computed(() => dialogMode.value === 'create')
const dialogTitle = computed(() => (isCreateMode.value ? '新增用户' : '编辑用户'))
const passwordPlaceholder = computed(() => (isCreateMode.value ? '请输入密码' : '留空表示不修改密码'))
const submitButtonText = computed(() => {
  if (submitting.value) {
    return isCreateMode.value ? '创建中...' : '保存中...'
  }
  return isCreateMode.value ? '创建用户' : '保存修改'
})

const passwordValidator = (_rule, value, callback) => {
  if (isCreateMode.value && !value) {
    callback(new Error('请输入密码'))
    return
  }

  if (value && (value.length < 6 || value.length > 100)) {
    callback(new Error('密码长度需在6到100之间'))
    return
  }

  callback()
}

const rules = {
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' },
    { min: 1, max: 50, message: '用户名长度不能超过50', trigger: 'blur' },
  ],
  password: [{ validator: passwordValidator, trigger: 'blur' }],
}

const updateStoredCurrentUser = (profile) => {
  currentUser.value = profile
  const session = getAuthSession()
  if (session) {
    saveAuthSession({ ...session, user: profile })
  }
}

const loadUsers = async () => {
  tableLoading.value = true
  try {
    users.value = await getUsers()
  } finally {
    tableLoading.value = false
  }
}

const loadPageData = async () => {
  pageLoading.value = true
  try {
    const profile = await getCurrentUser()
    updateStoredCurrentUser(profile)
    await loadUsers()
  } catch (error) {
    ElMessage.error(getRequestErrorMessage(error, '获取数据失败'))
  } finally {
    pageLoading.value = false
  }
}

const resetForm = () => {
  form.id = null
  form.username = ''
  form.password = ''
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
  form.username = row.username
  form.password = ''
  dialogVisible.value = true
  await nextTick()
  formRef.value?.clearValidate()
}

const handleDialogClosed = () => {
  resetForm()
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
      await createUser({
        username: form.username.trim(),
        password: form.password.trim(),
      })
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
    ElMessage.error(getRequestErrorMessage(error, '保存用户失败'))
  } finally {
    submitting.value = false
  }
}

const handleDelete = async (row) => {
  try {
    const confirmed = await confirmDeleteAction(`确定删除用户 "${row.username}" 吗？`)
    if (!confirmed) {
      return
    }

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
    ElMessage.error(getRequestErrorMessage(error, '删除用户失败'))
  }
}

const logout = async () => {
  clearAuthSession()
  ElMessage.success('已退出登录')
  await router.push('/login')
}

onMounted(loadPageData)
</script>

<template>
  <div class="page">
    <div class="layout" v-loading="pageLoading">
      <el-card class="profile-card" shadow="never">
        <template #header>
          <div class="card-header">
            <div>
              <p class="eyebrow">MySQL + JWT</p>
              <h1>用户管理中心</h1>
            </div>
            <el-button type="danger" plain @click="logout">退出登录</el-button>
          </div>
        </template>

        <el-descriptions v-if="currentUser" :column="1" border>
          <el-descriptions-item label="当前用户">{{ currentUser.username }}</el-descriptions-item>
          <el-descriptions-item label="显示名称">{{ currentUser.displayName }}</el-descriptions-item>
          <el-descriptions-item label="登录状态">
            <el-tag type="success">已登录</el-tag>
          </el-descriptions-item>
        </el-descriptions>
      </el-card>

      <el-card class="table-card" shadow="never">
        <template #header>
          <div class="card-header table-header">
            <div>
              <h2>app_user 列表</h2>
              <p class="helper-text">支持新增、编辑、删除和查询远程 MySQL 中的用户。</p>
            </div>
            <div class="toolbar">
              <el-button @click="loadUsers">刷新</el-button>
              <el-button type="primary" @click="openCreateDialog">新增用户</el-button>
            </div>
          </div>
        </template>

        <el-table :data="users" border stripe v-loading="tableLoading">
          <el-table-column prop="id" label="ID" width="100" />
          <el-table-column prop="username" label="用户名" min-width="220" />
          <el-table-column label="操作" width="220" fixed="right">
            <template #default="scope">
              <div class="actions">
              <el-button link type="primary" @click="openEditDialog(scope.row)">编辑</el-button>
              <el-button link type="danger" @click="handleDelete(scope.row)">删除</el-button>
              </div>
            </template>
          </el-table-column>
          <template #empty>
            <el-empty class="table-empty" description="当前还没有用户数据，可以先新增一个账号。" :image-size="88" />
          </template>
        </el-table>
      </el-card>
    </div>

    <el-dialog v-model="dialogVisible" :title="dialogTitle" width="460px" @closed="handleDialogClosed">
      <el-form ref="formRef" :model="form" :rules="rules" label-position="top">
        <el-form-item label="用户名" prop="username">
          <el-input v-model="form.username" maxlength="50" placeholder="请输入用户名" />
        </el-form-item>
        <el-form-item label="密码" prop="password">
          <el-input v-model="form.password" type="password" show-password :placeholder="passwordPlaceholder" />
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button :disabled="submitting" @click="dialogVisible = false">取消</el-button>
          <el-button type="primary" :loading="submitting" @click="submitForm">{{ submitButtonText }}</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.page {
  min-height: 100vh;
  padding: 24px;
}

.layout {
  width: min(1100px, 100%);
  margin: 0 auto;
  display: grid;
  gap: 24px;
}

.profile-card,
.table-card {
  border-radius: 24px;
  background: rgba(255, 255, 255, 0.92);
  box-shadow: 0 24px 60px rgba(31, 45, 61, 0.14);
  backdrop-filter: blur(18px);
}

.card-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
}

.table-header {
  align-items: flex-start;
}

.eyebrow {
  margin: 0 0 8px;
  font-size: 13px;
  font-weight: 700;
  color: #409eff;
  text-transform: uppercase;
  letter-spacing: 0.08em;
}

h1,
h2 {
  margin: 0;
}

.helper-text {
  margin: 8px 0 0;
  color: #606266;
}

.toolbar,
.actions,
.dialog-footer {
  display: flex;
  align-items: center;
  gap: 12px;
}

.table-empty {
  padding: 28px 0;
}

@media (max-width: 768px) {
  .page {
    padding: 16px;
  }

  .card-header {
    flex-direction: column;
    align-items: flex-start;
  }

  .toolbar {
    width: 100%;
  }
}
</style>
