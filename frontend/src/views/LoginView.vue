<script setup>
import { computed, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { useRoute, useRouter } from 'vue-router'
import { login } from '../services/auth'
import { saveAuthSession } from '../utils/auth'

const router = useRouter()
const route = useRoute()
const formRef = ref()
const loading = ref(false)

const form = reactive({
  username: 'admin',
  password: '123456',
})

const rules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }],
}

const redirectPath = computed(() => (typeof route.query.redirect === 'string' ? route.query.redirect : '/welcome'))

const submitForm = async () => {
  if (!formRef.value) {
    return
  }

  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) {
    return
  }

  loading.value = true

  try {
    const data = await login(form)
    saveAuthSession({
      token: data.token,
      user: data.user,
      loginIp: data.loginIp,
      loginAt: data.loginAt,
    })
    ElMessage.success(data.message)
    await router.push(redirectPath.value)
  } catch (error) {
    const message = error.response?.data?.message || '登录失败，请稍后重试'
    ElMessage.error(message)
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="page">
    <div class="login-panel">
      <div class="login-header">
        <p class="eyebrow">SMART OPS PLATFORM</p>
        <h1>智能执行系统</h1>
        <p class="subtext">请输入账号密码进入统一管理台</p>
      </div>

      <el-alert class="tip-alert" type="info" :closable="false" show-icon>
        默认演示账号：admin / 123456
      </el-alert>

      <el-form ref="formRef" :model="form" :rules="rules" label-position="top" @keyup.enter="submitForm">
        <el-form-item label="用户名" prop="username">
          <el-input v-model="form.username" placeholder="请输入用户名" size="large" />
        </el-form-item>

        <el-form-item label="密码" prop="password">
          <el-input v-model="form.password" type="password" show-password placeholder="请输入密码" size="large" />
        </el-form-item>

        <el-button class="submit-button" type="primary" size="large" :loading="loading" @click="submitForm">
          进入系统
        </el-button>
      </el-form>
    </div>
  </div>
</template>

<style scoped>
.page {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 24px;
}

.login-panel {
  width: min(460px, 100%);
  padding: 36px;
  border-radius: 24px;
  background: rgba(255, 255, 255, 0.92);
  box-shadow: 0 24px 60px rgba(31, 45, 61, 0.14);
  backdrop-filter: blur(18px);
}

.login-header {
  margin-bottom: 24px;
}

.eyebrow {
  margin: 0 0 8px;
  font-size: 13px;
  font-weight: 700;
  color: #409eff;
  text-transform: uppercase;
  letter-spacing: 0.12em;
}

h1 {
  margin: 0;
  font-size: 34px;
}

.subtext {
  margin: 10px 0 0;
  color: #606266;
}

.tip-alert {
  margin-bottom: 20px;
}

.submit-button {
  width: 100%;
  margin-top: 8px;
}
</style>
