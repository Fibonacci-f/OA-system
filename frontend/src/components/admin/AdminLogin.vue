<template>
  <div class="login-container">
    <!-- 背景装饰花纹 -->
    <div class="bg-blob blob-1"></div>
    <div class="bg-blob blob-2"></div>
    <div class="bg-blob blob-3"></div>
    <div class="bg-grid"></div>

    <div class="login-card">
      <!-- 左侧品牌展示区 -->
      <div class="brand-side">
        <div class="brand-circle">
          <el-icon size="56" color="#fff"><Setting /></el-icon>
        </div>
        <div class="brand-text">
          <p class="welcome-back">👋 欢迎回到</p>
          <h2 class="brand-name">星辰 OA</h2>
          <p class="brand-slogan">管理后台 · 智能办公协作中枢</p>
        </div>
        <div class="brand-badges">
          <span class="badge">✨ 高效</span>
          <span class="badge">🚀 便捷</span>
          <span class="badge">🛡️ 安全</span>
        </div>
      </div>

      <!-- 右侧登录表单区 -->
      <div class="form-side">
        <div class="form-header">
          <div class="lock-icon">
            <el-icon size="28" color="#fff"><Lock /></el-icon>
          </div>
          <h3 class="form-title">管理员登录</h3>
          <p class="form-subtitle">请输入账号密码以进入系统</p>
        </div>

        <el-form
          ref="loginFormRef"
          :model="loginForm"
          :rules="rules"
          class="login-form"
        >
          <el-form-item prop="username">
            <el-input
              v-model="loginForm.username"
              type="text"
              placeholder="请输入管理员账号"
              size="large"
            >
              <template #prefix>
                <el-icon><User /></el-icon>
              </template>
            </el-input>
          </el-form-item>

          <el-form-item prop="password">
            <el-input
              v-model="loginForm.password"
              type="password"
              placeholder="请输入密码"
              size="large"
              show-password
            >
              <template #prefix>
                <el-icon><Key /></el-icon>
              </template>
            </el-input>
          </el-form-item>

          <el-form-item>
            <el-button
              type="primary"
              size="large"
              @click="handleLogin"
              :loading="loading"
              class="login-btn"
            >
              登 录
            </el-button>
          </el-form-item>
        </el-form>

        <div class="login-links">
          <el-link @click="showRegisterDialog" type="primary" :underline="false">📝 注册管理员</el-link>
          <el-divider direction="vertical" />
          <el-link @click="goToEmpLogin" type="primary" :underline="false">👥 员工登录</el-link>
        </div>
      </div>
    </div>

    <!-- 注册对话框 -->
    <el-dialog
      v-model="registerDialogVisible"
      title="注册管理员"
      width="400px"
      @close="resetRegisterForm"
    >
      <el-form
        ref="registerFormRef"
        :model="registerForm"
        :rules="rules"
        label-width="100px"
      >
        <el-form-item label="姓名" prop="username">
          <el-input
            v-model="registerForm.username"
            type="text"
            placeholder="请输入姓名"
          />
        </el-form-item>
        <el-form-item label="密码" prop="password">
          <el-input
            v-model="registerForm.password"
            type="password"
            placeholder="请输入密码"
          />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleRegister" :loading="registerLoading">注册</el-button>
          <el-button @click="resetRegisterForm">重置</el-button>
        </el-form-item>
      </el-form>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, type FormInstance } from 'element-plus'
import { User, Key, Lock, Setting } from '@element-plus/icons-vue'
import axios from 'axios'
import { usePermissionStore } from '../../stores/permission'

const router = useRouter()
const loginFormRef = ref<FormInstance>()
const registerFormRef = ref<FormInstance>()
const loading = ref(false)
const registerLoading = ref(false)
const registerDialogVisible = ref(false)

const loginForm = reactive({
  username: '',
  password: ''
})

const registerForm = reactive({
  username: '',
  password: ''
})

const rules = {
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' },
    { min: 2, max: 10, message: '长度在 2 到 10 个字符', trigger: 'blur' }
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 2, max: 10, message: '长度在 2 到 10 个字符', trigger: 'blur' }
  ]
}

const handleLogin = async () => {
  if (!loginFormRef.value) return
  
  await loginFormRef.value.validate(async (valid) => {
    if (valid) {
      loading.value = true
      try {
        const response = await axios.post('/api/v1/admin/auth/login', {
          name: loginForm.username,
          pwd: loginForm.password
        }, {
          headers: {
            'Content-Type': 'application/json'
          }
        })
        
        if (response.data === 'true' || response.data === true) {
          ElMessage.success('登录成功')
          // 登录成功后加载当前管理员的角色与权限
          try {
            await usePermissionStore().load()
          } catch (e) {
            console.error('加载权限失败', e)
          }
          router.push('/admin-home/dashboard')
        } else {
          ElMessage.error('登录失败，请检查用户名和密码')
        }
      } catch (error) {
        console.error('登录错误:', error)
        ElMessage.error('登录失败，请检查网络连接')
      } finally {
        loading.value = false
      }
    }
  })
}

const showRegisterDialog = () => {
  registerDialogVisible.value = true
}

const handleRegister = async () => {
  if (!registerFormRef.value) return
  
  await registerFormRef.value.validate(async (valid) => {
    if (valid) {
      registerLoading.value = true
      try {
        const response = await axios.post('/api/v1/admin/auth/register', {
          name: registerForm.username,
          pwd: registerForm.password
        }, {
          headers: {
            'Content-Type': 'application/json'
          }
        })
        
        if (response.data === 'true' || response.data === true) {
          ElMessage.success('注册成功')
          registerDialogVisible.value = false
          resetRegisterForm()
        } else {
          ElMessage.error('注册失败，用户名重复')
        }
      } catch (error) {
        console.error('注册错误:', error)
        ElMessage.error('注册失败，请检查网络连接')
      } finally {
        registerLoading.value = false
      }
    }
  })
}

const resetRegisterForm = () => {
  registerForm.username = ''
  registerForm.password = ''
  if (registerFormRef.value) {
    registerFormRef.value.resetFields()
  }
}

const goToEmpLogin = () => {
  router.push('/emp-login')
}
</script>

<style scoped>
.login-container {
  position: relative;
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  overflow: hidden;
  /* 柔和蓝紫粉渐变底色 */
  background: linear-gradient(135deg, #f0f4ff 0%, #f8f0ff 40%, #eef7ff 100%);
}

/* 背景装饰：模糊渐变圆 */
.bg-blob {
  position: absolute;
  border-radius: 50%;
  filter: blur(70px);
  opacity: 0.55;
  pointer-events: none;
}

.blob-1 {
  width: 420px;
  height: 420px;
  background: radial-gradient(circle, rgba(91, 141, 239, 0.45), transparent 70%);
  top: -120px;
  left: -80px;
}

.blob-2 {
  width: 360px;
  height: 360px;
  background: radial-gradient(circle, rgba(124, 92, 255, 0.4), transparent 70%);
  bottom: -80px;
  right: -60px;
}

.blob-3 {
  width: 260px;
  height: 260px;
  background: radial-gradient(circle, rgba(255, 154, 205, 0.35), transparent 70%);
  top: 50%;
  left: 55%;
  transform: translate(-50%, -50%);
}

/* 背景细腻网格花纹 */
.bg-grid {
  position: absolute;
  inset: 0;
  background-image:
    radial-gradient(rgba(91, 141, 239, 0.12) 1px, transparent 1px),
    radial-gradient(rgba(124, 92, 255, 0.1) 1px, transparent 1px);
  background-size: 40px 40px;
  background-position: 0 0, 20px 20px;
  pointer-events: none;
}

/* 登录卡片：左右分栏 */
.login-card {
  position: relative;
  z-index: 1;
  display: flex;
  width: 900px;
  min-height: 540px;
  background: #fff;
  border-radius: 28px;
  box-shadow: 0 30px 70px rgba(43, 47, 99, 0.18);
  overflow: hidden;
  animation: fadeInUp 0.6s ease-out;
}

@keyframes fadeInUp {
  from {
    opacity: 0;
    transform: translateY(20px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

/* 左侧品牌区 */
.brand-side {
  width: 42%;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 50px 40px;
  background: var(--oa-gradient);
  color: #fff;
  text-align: center;
  position: relative;
}

.brand-side::before {
  content: '';
  position: absolute;
  top: -60px;
  right: -60px;
  width: 180px;
  height: 180px;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.08);
}

.brand-side::after {
  content: '';
  position: absolute;
  bottom: -40px;
  left: -40px;
  width: 140px;
  height: 140px;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.08);
}

.brand-circle {
  width: 120px;
  height: 120px;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.2);
  backdrop-filter: blur(8px);
  display: flex;
  align-items: center;
  justify-content: center;
  margin-bottom: 28px;
  border: 2px solid rgba(255, 255, 255, 0.35);
  box-shadow: 0 12px 30px rgba(0, 0, 0, 0.15);
}

.brand-text {
  position: relative;
  z-index: 1;
}

.welcome-back {
  font-size: 16px;
  opacity: 0.9;
  margin: 0 0 8px;
}

.brand-name {
  font-size: 36px;
  font-weight: 800;
  margin: 0 0 10px;
  letter-spacing: 2px;
}

.brand-slogan {
  font-size: 14px;
  opacity: 0.85;
  margin: 0;
}

.brand-badges {
  display: flex;
  gap: 10px;
  margin-top: 32px;
  position: relative;
  z-index: 1;
}

.badge {
  padding: 6px 12px;
  border-radius: 20px;
  background: rgba(255, 255, 255, 0.2);
  font-size: 12px;
  backdrop-filter: blur(4px);
  border: 1px solid rgba(255, 255, 255, 0.25);
}

/* 右侧表单区 */
.form-side {
  flex: 1;
  display: flex;
  flex-direction: column;
  justify-content: center;
  padding: 50px 60px;
}

.form-header {
  text-align: center;
  margin-bottom: 32px;
}

.lock-icon {
  width: 56px;
  height: 56px;
  border-radius: 16px;
  background: var(--oa-gradient);
  display: inline-flex;
  align-items: center;
  justify-content: center;
  margin-bottom: 14px;
  box-shadow: 0 8px 20px rgba(91, 141, 239, 0.35);
}

.form-title {
  margin: 0 0 6px;
  font-size: 26px;
  font-weight: 700;
  color: #303133;
}

.form-subtitle {
  margin: 0;
  font-size: 14px;
  color: #909399;
}

.login-form :deep(.el-input__wrapper) {
  border-radius: 12px;
  box-shadow: 0 2px 8px rgba(31, 35, 80, 0.06);
  padding: 2px 14px;
}

.login-form :deep(.el-input__inner) {
  height: 44px;
}

.login-form :deep(.el-input__prefix-inner) {
  color: var(--oa-primary);
  margin-right: 8px;
}

.login-btn {
  width: 100%;
  height: 48px;
  font-size: 16px;
  font-weight: 700;
  letter-spacing: 2px;
  border-radius: 12px;
  background: var(--oa-gradient);
  border: none;
  box-shadow: 0 10px 24px rgba(91, 141, 239, 0.4);
  transition: transform 0.2s, box-shadow 0.2s;
}

.login-btn:hover {
  transform: translateY(-2px);
  box-shadow: 0 14px 30px rgba(91, 141, 239, 0.5);
}

.login-links {
  text-align: center;
  margin-top: 20px;
}

.login-links :deep(.el-link__inner) {
  font-size: 14px;
}

/* 响应式 */
@media (max-width: 960px) {
  .login-card {
    width: 92%;
    flex-direction: column;
    min-height: auto;
  }

  .brand-side {
    width: 100%;
    padding: 36px 24px;
  }

  .form-side {
    padding: 36px 28px;
  }
}
</style>
