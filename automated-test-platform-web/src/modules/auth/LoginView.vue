<!--
  登录页

  @Author ByDWL
-->
<script lang="ts" setup>
import {ROUTE_PATHS, ROUTE_QUERY_KEYS} from '@/constants/route'

const router = useRouter()
const route = useRoute()
const authStore = useAuthStore()

const form = reactive<LoginPayload>({username: '', password: ''})
const loading = ref(false)

const rules: Record<keyof LoginPayload, Rule[]> = {
  username: [{required: true, message: '请输入用户名', trigger: 'blur'}],
  password: [{required: true, message: '请输入密码', trigger: 'blur'}],
}

async function handleSubmit(): Promise<void> {
  // 回车与表单提交共用此入口，进行中的请求直接忽略，避免重复登录
  if (loading.value) {
    return
  }
  loading.value = true
  try {
    await authStore.login(form)
    message.success(`欢迎回来，${authStore.displayName}`)
    const redirectQuery = route.query[ROUTE_QUERY_KEYS.REDIRECT]
    const redirect = typeof redirectQuery === 'string' ? redirectQuery : ROUTE_PATHS.DASHBOARD
    await router.replace(redirect)
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="login-page">
    <div class="login-brand">
      <div class="login-brand__inner">
        <div class="brand-logo">D</div>
        <h1 class="brand-title">DeltaTest</h1>
        <p class="brand-slogan">从代码变更到质量报告的自动化测试闭环</p>
        <ul class="brand-points">
          <li>AI 自动分析代码变更影响范围</li>
          <li>按业务链路智能编排测试用例</li>
          <li>Playwright 分布式执行与 AI 根因分析</li>
          <li>质量趋势与缺陷流转全程可追溯</li>
        </ul>
      </div>
      <div class="login-brand__footer">自动化测试平台 · Vue 3 前端</div>
    </div>

    <div class="login-panel">
      <div class="login-card">
        <h2 class="login-title">登录控制台</h2>
        <p class="login-subtitle">请使用平台账号登录</p>
        <a-form :model="form" :rules="rules" layout="vertical" @finish="handleSubmit">
          <a-form-item label="用户名" name="username">
            <a-input v-model:value="form.username" allow-clear placeholder="请输入用户名" size="large">
              <template #prefix>
                <UserOutlined class="input-icon"/>
              </template>
            </a-input>
          </a-form-item>
          <a-form-item label="密码" name="password">
            <a-input-password v-model:value="form.password" placeholder="请输入密码" size="large">
              <template #prefix>
                <LockOutlined class="input-icon"/>
              </template>
            </a-input-password>
          </a-form-item>
          <a-button :loading="loading" block html-type="submit" size="large" type="primary"> 登录</a-button>
        </a-form>
        <p class="login-tip">账号由系统管理员在「系统设置 - 用户管理」中创建</p>
      </div>
      <div class="login-copyright">© 2026 DeltaTest · 自动化测试平台</div>
    </div>
  </div>
</template>

<style scoped>
.login-page {
  display: flex;
  min-height: 100vh;
  background: #f5f7fb;
}

.login-brand {
  position: relative;
  display: flex;
  flex: 1.1;
  flex-direction: column;
  justify-content: space-between;
  padding: 64px 72px;
  color: #fff;
  background: radial-gradient(circle at 20% 20%, rgba(147, 197, 253, 0.35), transparent 42%),
  radial-gradient(circle at 80% 75%, rgba(124, 58, 237, 0.4), transparent 46%),
  linear-gradient(135deg, #0f172a, #1e3a8a 60%, #312e81);
}

.login-brand__inner {
  max-width: 460px;
}

.brand-logo {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 52px;
  height: 52px;
  margin-bottom: 24px;
  font-size: 26px;
  font-weight: 700;
  background: linear-gradient(135deg, #60a5fa, #a78bfa);
  border-radius: 14px;
}

.brand-title {
  margin: 0 0 12px;
  font-size: 40px;
  font-weight: 700;
  letter-spacing: 0.5px;
}

.brand-slogan {
  margin: 0 0 40px;
  font-size: 16px;
  color: rgba(255, 255, 255, 0.75);
}

.brand-points {
  padding: 0;
  margin: 0;
  list-style: none;
}

.brand-points li {
  position: relative;
  padding-left: 22px;
  margin-bottom: 14px;
  font-size: 14px;
  color: rgba(255, 255, 255, 0.88);
}

.brand-points li::before {
  position: absolute;
  top: 6px;
  left: 0;
  width: 8px;
  height: 8px;
  content: '';
  background: #60a5fa;
  border-radius: 50%;
}

.login-brand__footer {
  font-size: 12px;
  color: rgba(255, 255, 255, 0.45);
}

.login-panel {
  display: flex;
  flex: 1;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 32px;
}

.login-card {
  width: 100%;
  max-width: 380px;
  padding: 36px 32px 28px;
  background: #fff;
  border-radius: 16px;
  box-shadow: 0 18px 48px rgba(15, 23, 42, 0.1);
}

.login-title {
  margin: 0;
  font-size: 24px;
  font-weight: 700;
  color: #0f172a;
}

.login-subtitle {
  margin: 6px 0 28px;
  font-size: 13px;
  color: rgba(0, 0, 0, 0.45);
}

.input-icon {
  color: rgba(0, 0, 0, 0.35);
}

.login-tip {
  margin: 18px 0 0;
  font-size: 12px;
  color: rgba(0, 0, 0, 0.4);
  text-align: center;
}

.login-copyright {
  margin-top: 28px;
  font-size: 12px;
  color: rgba(0, 0, 0, 0.35);
}

@media (max-width: 900px) {
  .login-brand {
    display: none;
  }
}
</style>
