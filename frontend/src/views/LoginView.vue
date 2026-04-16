<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { useRoute, useRouter } from 'vue-router'
import { exchangeWeChatTicket, getWeChatAuthorizeUrl, getWeChatLoginStatus, login } from '../services/auth'
import { getRequestErrorMessage } from '../utils/feedback'
import { saveAuthSession } from '../utils/auth'

const router = useRouter()
const route = useRoute()
const formRef = ref()
const loading = ref(false)
const wechatLoading = ref(false)
const wechatEnabled = ref(false)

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
const wechatBrowser = computed(() => /micromessenger/i.test(window.navigator.userAgent))
const wechatButtonText = computed(() => {
  if (wechatLoading.value) {
    return '微信授权跳转中...'
  }
  return wechatBrowser.value ? '微信公众号授权登录' : '请在微信内打开后使用'
})
const shouldShowWechatLogin = computed(() => wechatEnabled.value)

const finishLogin = async (data, successMessage = data.message) => {
  saveAuthSession({
    token: data.token,
    user: data.user,
    loginIp: data.loginIp,
    loginAt: data.loginAt,
  })
  ElMessage.success(successMessage)
  await router.push(redirectPath.value)
}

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
    await finishLogin(data)
  } catch (error) {
    ElMessage.error(getRequestErrorMessage(error, '登录失败，请稍后重试'))
  } finally {
    loading.value = false
  }
}

const loadWeChatStatus = async () => {
  try {
    const data = await getWeChatLoginStatus()
    wechatEnabled.value = Boolean(data.enabled)
  } catch {
    wechatEnabled.value = false
  }
}

const startWeChatLogin = async () => {
  if (wechatLoading.value || !wechatEnabled.value || !wechatBrowser.value) {
    return
  }

  wechatLoading.value = true
  try {
    const data = await getWeChatAuthorizeUrl(redirectPath.value)
    window.location.href = data.authorizeUrl
  } catch (error) {
    ElMessage.error(getRequestErrorMessage(error, '拉起微信授权失败'))
    wechatLoading.value = false
  }
}

const consumeWeChatCallback = async () => {
  const ticket = typeof route.query.wechatTicket === 'string' ? route.query.wechatTicket : ''
  const wechatError = typeof route.query.wechatError === 'string' ? route.query.wechatError : ''

  if (wechatError) {
    ElMessage.error(wechatError)
    await router.replace({
      path: '/login',
      query: typeof route.query.redirect === 'string' ? { redirect: route.query.redirect } : undefined,
    })
    return
  }

  if (!ticket) {
    return
  }

  wechatLoading.value = true
  try {
    const data = await exchangeWeChatTicket(ticket)
    await finishLogin(data, '微信授权登录成功')
  } catch (error) {
    ElMessage.error(getRequestErrorMessage(error, '微信授权登录失败'))
    await router.replace({
      path: '/login',
      query: typeof route.query.redirect === 'string' ? { redirect: route.query.redirect } : undefined,
    })
  } finally {
    wechatLoading.value = false
  }
}

onMounted(async () => {
  await loadWeChatStatus()
  await consumeWeChatCallback()
})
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
          <el-input v-model="form.username" :disabled="loading" placeholder="请输入用户名" size="large" />
        </el-form-item>

        <el-form-item label="密码" prop="password">
          <el-input
            v-model="form.password"
            :disabled="loading"
            type="password"
            show-password
            placeholder="请输入密码"
            size="large"
          />
        </el-form-item>

        <el-button class="submit-button" type="primary" size="large" :loading="loading" @click="submitForm">
          {{ submitButtonText }}
        </el-button>
      </el-form>

      <div v-if="shouldShowWechatLogin" class="wechat-section">
        <div class="divider">
          <span>或</span>
        </div>

        <el-alert
          v-if="!wechatBrowser"
          class="wechat-alert"
          type="warning"
          :closable="false"
          show-icon
          title="当前不是微信内置浏览器，公众号授权登录需要把当前链接发到微信里打开。"
        />

        <el-button
          class="wechat-button"
          size="large"
          :loading="wechatLoading"
          :disabled="!wechatBrowser"
          @click="startWeChatLogin"
        >
          {{ wechatButtonText }}
        </el-button>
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

.wechat-section {
  margin-top: 24px;
}

.divider {
  position: relative;
  margin: 24px 0 18px;
  text-align: center;
}

.divider::before {
  content: '';
  position: absolute;
  inset: 50% 0 auto;
  border-top: 1px solid rgba(31, 45, 61, 0.12);
}

.divider span {
  position: relative;
  padding: 0 14px;
  background: rgba(255, 255, 255, 0.92);
  color: #909399;
}

.wechat-alert {
  margin-bottom: 14px;
}

.wechat-button {
  width: 100%;
  color: #165d37;
  border-color: rgba(22, 93, 55, 0.15);
  background: linear-gradient(135deg, rgba(95, 196, 117, 0.18), rgba(255, 255, 255, 0.94));
}
</style>
