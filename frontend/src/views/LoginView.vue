<script setup>
import { computed, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { Lock, User } from '@element-plus/icons-vue'
import { useRoute, useRouter } from 'vue-router'
import { login } from '../services/auth'
import { getRequestErrorMessage } from '../utils/feedback'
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
const submitButtonText = computed(() => (loading.value ? '登录中...' : '进入系统'))

const submitForm = async () => {
  if (loading.value) {
    return
  }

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
    ElMessage.error(getRequestErrorMessage(error, '登录失败，请稍后重试'))
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="page">
    <div class="login-card">
      <aside class="brand-side">
        <div class="brand-side-logo">
          <el-icon><Cpu /></el-icon>
          <span>SMART OPS</span>
        </div>
        <div class="brand-side-body">
          <h2>智能执行系统</h2>
          <p>一体化的统一管理台，集登录鉴权、组织权限、报表洞察于一体。</p>
          <ul class="brand-features">
            <li><el-icon><CircleCheckFilled /></el-icon>细粒度的组织与权限管理</li>
            <li><el-icon><CircleCheckFilled /></el-icon>实时仪表盘与操作审计</li>
            <li><el-icon><CircleCheckFilled /></el-icon>灵活的系统设置与报表查询</li>
          </ul>
        </div>
        <p class="brand-side-foot">© 2026 Smart Ops Platform</p>
      </aside>

      <div class="login-panel">
        <div class="login-header">
          <p class="eyebrow">WELCOME BACK</p>
          <h1>登录到管理台</h1>
          <p class="subtext">请输入账号密码进入统一管理台</p>
        </div>

        <el-alert class="tip-alert" type="info" :closable="false" show-icon>
          默认演示账号：admin / 123456
        </el-alert>

        <el-form ref="formRef" :model="form" :rules="rules" label-position="top" @keyup.enter="submitForm">
          <el-form-item label="用户名" prop="username">
            <el-input v-model="form.username" :disabled="loading" placeholder="请输入用户名" size="large" :prefix-icon="User" />
          </el-form-item>

          <el-form-item label="密码" prop="password">
            <el-input
              v-model="form.password"
              :disabled="loading"
              type="password"
              show-password
              placeholder="请输入密码"
              size="large"
              :prefix-icon="Lock"
            />
          </el-form-item>

          <el-button class="submit-button" type="primary" size="large" :loading="loading" @click="submitForm">
            {{ submitButtonText }}
          </el-button>
        </el-form>
      </div>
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

.login-card {
  display: grid;
  grid-template-columns: 1.05fr 1fr;
  width: min(940px, 100%);
  border-radius: 28px;
  overflow: hidden;
  background: var(--surface-solid);
  box-shadow: 0 30px 80px rgba(31, 45, 61, 0.2);
  animation: view-fade-in 0.5s ease both;
}

/* 左侧品牌区 */
.brand-side {
  position: relative;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  padding: 42px 40px;
  color: #fff;
  background: linear-gradient(150deg, #1c2c50 0%, #2f3f86 55%, #4f5bd6 100%);
  overflow: hidden;
}

.brand-side::before,
.brand-side::after {
  content: '';
  position: absolute;
  border-radius: 50%;
  background: radial-gradient(circle, rgba(255, 255, 255, 0.16), transparent 70%);
  pointer-events: none;
}

.brand-side::before {
  width: 280px;
  height: 280px;
  top: -90px;
  right: -80px;
}

.brand-side::after {
  width: 200px;
  height: 200px;
  bottom: -70px;
  left: -50px;
}

.brand-side-logo {
  display: flex;
  align-items: center;
  gap: 10px;
  font-weight: 700;
  letter-spacing: 0.16em;
  font-size: 15px;
}

.brand-side-logo .el-icon {
  font-size: 24px;
}

.brand-side-body h2 {
  margin: 0 0 16px;
  font-size: 30px;
  line-height: 1.3;
}

.brand-side-body p {
  margin: 0 0 26px;
  color: rgba(255, 255, 255, 0.78);
  line-height: 1.8;
}

.brand-features {
  list-style: none;
  margin: 0;
  padding: 0;
  display: grid;
  gap: 14px;
}

.brand-features li {
  display: flex;
  align-items: center;
  gap: 10px;
  color: rgba(255, 255, 255, 0.92);
}

.brand-features .el-icon {
  font-size: 18px;
  color: #8cffcf;
}

.brand-side-foot {
  margin: 0;
  font-size: 12px;
  color: rgba(255, 255, 255, 0.55);
}

/* 右侧表单区 */
.login-panel {
  padding: 46px 44px;
}

.login-header {
  margin-bottom: 24px;
}

.eyebrow {
  margin: 0 0 8px;
  font-size: 13px;
  font-weight: 700;
  color: var(--brand-strong);
  text-transform: uppercase;
  letter-spacing: 0.12em;
}

h1 {
  margin: 0;
  font-size: 30px;
}

.subtext {
  margin: 10px 0 0;
  color: var(--text-soft);
}

.tip-alert {
  margin-bottom: 20px;
  border-radius: var(--radius-sm);
}

.submit-button {
  width: 100%;
  margin-top: 8px;
  height: 46px;
  font-size: 16px;
}

@media (max-width: 860px) {
  .login-card {
    grid-template-columns: 1fr;
    width: min(460px, 100%);
  }

  .brand-side {
    display: none;
  }

  .login-panel {
    padding: 38px 30px;
  }
}
</style>
