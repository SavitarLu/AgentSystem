<script setup>
import { computed, nextTick, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { useRouter } from 'vue-router'
import { createUser, deleteUser, getUsers, updateUser } from '../services/auth'
import { confirmDeleteAction } from '../utils/confirm'
import { getRequestErrorMessage } from '../utils/feedback'
import { clearAuthSession, getSessionUser } from '../utils/auth'

const router = useRouter()
const loading = ref(false)
const refreshing = ref(false)
const submitting = ref(false)
const deletingId = ref(null)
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
  wechatOpenId: '',
})

const filteredUsers = computed(() => {
  const value = keyword.value.trim().toLowerCase()
  if (!value) {
    return users.value
  }
  return users.value.filter((item) => {
    const username = item.username.toLowerCase()
    const wechatOpenId = String(item.wechatOpenId || '').toLowerCase()
    return username.includes(value) || wechatOpenId.includes(value)
  })
})
const emptyDescription = computed(() => {
  if (keyword.value.trim()) {
    return '没有找到匹配的用户名或微信 OpenID，试试更短的关键字。'
  }
  return '当前还没有用户数据，可以先新增一个账号，或给已有账号绑定微信 OpenID。'
})

const isCreateMode = computed(() => dialogMode.value === 'create')
const submitButtonText = computed(() => {
  if (submitting.value) {
    return isCreateMode.value ? '创建中...' : '保存中...'
  }
  return isCreateMode.value ? '创建用户' : '保存修改'
})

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

const loadUsers = async (options = {}) => {
  const { refreshIndicator = false } = options
  loading.value = true
  if (refreshIndicator) {
    refreshing.value = true
  }
  try {
    users.value = await getUsers()
  } catch (error) {
    ElMessage.error(getRequestErrorMessage(error, '加载用户列表失败'))
  } finally {
    loading.value = false
    refreshing.value = false
  }
}

const openCreateDialog = async () => {
  dialogMode.value = 'create'
  form.id = null
  form.username = ''
  form.password = ''
  form.wechatOpenId = ''
  dialogVisible.value = true
  await nextTick()
  formRef.value?.clearValidate()
}

const openEditDialog = async (row) => {
  dialogMode.value = 'edit'
  form.id = row.id
  form.username = row.username
  form.password = ''
  form.wechatOpenId = row.wechatOpenId || ''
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
      await createUser({
        username: form.username.trim(),
        password: form.password.trim(),
        wechatOpenId: form.wechatOpenId.trim() || null,
      })
      ElMessage.success('用户创建成功')
    } else {
      const previousUsername = users.value.find((item) => item.id === form.id)?.username
      const payload = {
        username: form.username.trim(),
        wechatOpenId: form.wechatOpenId.trim() || null,
      }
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
    if (deletingId.value) {
      return
    }

    const confirmed = await confirmDeleteAction(`确定删除用户 "${row.username}" 吗？`)
    if (!confirmed) {
      return
    }

    deletingId.value = row.id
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
  } finally {
    deletingId.value = null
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
          <p class="helper-text">维护登录账号，支持新增、编辑、删除、检索与绑定微信公众号 OpenID。</p>
        </div>
        <div class="toolbar">
          <el-input v-model="keyword" :disabled="loading || submitting" placeholder="搜索用户名或微信 OpenID" clearable style="width: 260px" />
          <el-button :loading="refreshing" @click="loadUsers({ refreshIndicator: true })">刷新</el-button>
          <el-button type="primary" :disabled="submitting || deletingId !== null" @click="openCreateDialog">新增用户</el-button>
        </div>
      </div>
    </template>

    <el-table :data="filteredUsers" border stripe v-loading="loading">
      <el-table-column prop="id" label="ID" width="100" />
      <el-table-column prop="username" label="用户名" min-width="260" />
      <el-table-column label="微信 OpenID" min-width="260">
        <template #default="scope">
          <span v-if="scope.row.wechatOpenId">{{ scope.row.wechatOpenId }}</span>
          <span v-else class="muted-text">未绑定</span>
        </template>
      </el-table-column>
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
        <el-empty class="table-empty" :description="emptyDescription" :image-size="88" />
      </template>
    </el-table>

    <el-drawer
      v-model="dialogVisible"
      class="form-drawer"
      :title="isCreateMode ? '新增用户' : '编辑用户'"
      direction="rtl"
      size="min(460px, 92vw)"
      append-to-body
      :close-on-click-modal="false"
      :close-on-press-escape="!submitting"
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-position="top">
        <el-form-item label="用户名" prop="username">
          <el-input v-model="form.username" :disabled="submitting" maxlength="50" placeholder="请输入用户名" />
        </el-form-item>
        <el-form-item label="密码" prop="password">
          <el-input
            v-model="form.password"
            :disabled="submitting"
            type="password"
            show-password
            :placeholder="isCreateMode ? '请输入密码' : '留空表示不修改密码'"
          />
        </el-form-item>
        <el-form-item label="微信 OpenID">
          <el-input
            v-model="form.wechatOpenId"
            :disabled="submitting"
            maxlength="128"
            placeholder="可选，填入后可用公众号网页授权直接登录"
          />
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

.muted-text {
  color: #909399;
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

@media (max-width: 960px) {
  .header-row,
  .toolbar {
    flex-direction: column;
    align-items: flex-start;
  }
}
</style>
