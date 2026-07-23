<template>
  <div class="emp-home">
    <el-container>
      <!-- 头部 -->
      <el-header>
        <div class="header-content">
          <div class="brand">
            <div class="brand-logo"><el-icon><OfficeBuilding /></el-icon></div>
            <h2>星辰 OA 办公系统</h2>
          </div>
          <div class="user-info">
            <el-badge :value="notiStore.unreadCount" :max="99" :hidden="notiStore.unreadCount === 0" class="bell-badge">
              <el-button text class="bell-btn" @click="goNotification">
                <el-icon :size="20"><Bell /></el-icon>
              </el-button>
            </el-badge>
            <el-dropdown trigger="click" @command="handleUserCommand" popper-class="user-dropdown-popper">
              <div class="user-dropdown-trigger">
                <el-avatar :size="36"><el-icon><User /></el-icon></el-avatar>
                <div class="user-meta">
                  <span class="user-name">{{ userInfo.name || '员工' }}</span>
                  <span class="user-status"><i class="status-dot" />在线</span>
                </div>
                <el-icon class="dropdown-arrow"><ArrowDown /></el-icon>
              </div>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item command="update-pwd">
                    <el-icon><Lock /></el-icon>
                    <span>修改密码</span>
                  </el-dropdown-item>
                  <el-dropdown-item divided command="logout">
                    <el-icon><SwitchButton /></el-icon>
                    <span>退出登录</span>
                  </el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
          </div>
        </div>
      </el-header>
      
      <el-container>
        <!-- 侧边栏 -->
        <el-aside width="200px">
          <el-menu
            :default-active="$route.path"
            router
            background-color="transparent"
            text-color="#c7cdf0"
            active-text-color="#ffffff"
          >
            <el-menu-item index="/emp-home/info">
              <el-icon><User /></el-icon>
              <span>个人信息</span>
            </el-menu-item>
            <el-menu-item index="/emp-home/sign-in">
              <el-icon><Clock /></el-icon>
              <span>员工签到</span>
            </el-menu-item>
            <el-menu-item index="/emp-home/sign-message">
              <el-icon><Document /></el-icon>
              <span>签到记录</span>
            </el-menu-item>
            <el-menu-item index="/emp-home/reimburse">
              <el-icon><Money /></el-icon>
              <span>报销申请</span>
            </el-menu-item>
            <el-menu-item index="/emp-home/leave">
              <el-icon><Calendar /></el-icon>
              <span>请假申请</span>
            </el-menu-item>
            <el-menu-item index="/emp-home/notification">
              <el-icon><Bell /></el-icon>
              <span>通知公告</span>
              <el-badge v-if="notiStore.unreadCount > 0" :value="notiStore.unreadCount" :max="99" class="nav-badge" />
            </el-menu-item>
            <el-menu-item index="/emp-home/ai-chat">
              <el-icon><Service /></el-icon>
              <span>AI 客服</span>
            </el-menu-item>
          </el-menu>
        </el-aside>
        
        <!-- 主内容区 -->
        <el-main>
          <router-view />
        </el-main>
      </el-container>
    </el-container>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, onUnmounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { User, Clock, Document, Lock, Service, Money, Calendar, Bell, ArrowDown, SwitchButton } from '@element-plus/icons-vue'
import axios from 'axios'
import { useNotificationStore } from '../../stores/notification'

const router = useRouter()
const notiStore = useNotificationStore()
const userInfo = ref<any>({})
const empName = ref<string>('')

let notiTimer: any = null
const goNotification = () => router.push('/emp-home/notification')

onMounted(async () => {
  try {
    const response = await axios.get('/api/v1/employee/profile')
    if (response.data && response.data.data) {
      userInfo.value = response.data.data
    }
  } catch (error) {
    console.error('获取员工信息失败:', error)
  }
  // 轮询未读通知，实现顶部角标实时更新
  notiStore.refresh()
  notiTimer = setInterval(() => notiStore.refresh(), 20000)
})

onUnmounted(() => {
  if (notiTimer) clearInterval(notiTimer)
})

const handleUserCommand = (command: string) => {
  if (command === 'logout') {
    logout()
  } else if (command === 'update-pwd') {
    router.push('/emp-home/update-pwd')
  }
}

const logout = async () => {
  try {
    await ElMessageBox.confirm(
      '确定要退出登录吗？',
      '退出确认',
      {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning',
      }
    )
    
    // 用户确认后执行logout
    try {
      const response = await axios.post('/api/v1/employee/logout')
      ElMessage.success('退出登录成功')
    } catch (error) {
      console.error('退出登录失败:', error)
      ElMessage.warning('退出登录失败，但将跳转到登录页')
    } finally {
      // 无论API调用是否成功，都清除本地状态并跳转
      userInfo.value = {}
      router.push('/emp-login')
    }
  } catch {
    // 用户取消了退出操作
    ElMessage.info('已取消退出')
  }
}

const getEmpName = async () => {
  try {
    const response = await axios.get('/api/v1/employee/profile')
    if (response.data && response.data.data && response.data.data.name) {
      empName.value = response.data.data.name
    }
  } catch (error) {
    console.error('获取员工信息失败:', error)
  }
}
</script>

<style scoped>
.emp-home {
  height: 100vh;
  background-color: #0f1226;
  overflow: hidden;
}

.emp-home .el-container {
  height: 100vh;
}

.emp-home .el-container:nth-child(2) {
  height: calc(100vh - 60px);
}

.el-header {
  background: linear-gradient(120deg, #3d6fd6 0%, #5a3ce0 100%);
  color: #fff;
  line-height: 60px;
  height: 60px !important;
  box-shadow: 0 4px 20px rgba(58, 95, 185, 0.45);
  position: relative;
  z-index: 10;
}

.brand {
  display: flex;
  align-items: center;
  gap: 12px;
}

.brand-logo {
  width: 36px;
  height: 36px;
  border-radius: 10px;
  background: rgba(255, 255, 255, 0.18);
  display: flex;
  align-items: center;
  justify-content: center;
}

.brand h2 {
  margin: 0;
  font-size: 18px;
  font-weight: 700;
  letter-spacing: 1px;
  color: #fff;
}

.header-content {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.user-info {
  display: flex;
  align-items: center;
  gap: 15px;
}

.user-info .el-button {
  background-color: rgba(255, 255, 255, 0.18);
  border-color: rgba(255, 255, 255, 0.5);
  color: #fff;
}

.user-info .el-button:hover {
  background-color: rgba(255, 255, 255, 0.3);
  border-color: #fff;
  color: #fff;
}

.el-aside {
  background: linear-gradient(180deg, #2b2f63 0%, #1c2047 100%);
  width: 210px !important;
  height: 100%;
}

.el-menu {
  background: transparent;
  border-right: none;
  height: 100%;
  padding-top: 8px;
}

.el-menu :deep(.el-menu-item) {
  color: #c7cdf0;
  border-radius: 10px;
  margin: 6px 12px;
  height: 48px;
  line-height: 48px;
  transition: all 0.2s;
}

.el-menu :deep(.el-menu-item:hover) {
  background: rgba(255, 255, 255, 0.08);
  color: #fff;
}

.el-menu :deep(.el-menu-item.is-active) {
  background: var(--oa-gradient);
  color: #fff;
  box-shadow: 0 6px 16px rgba(91, 141, 239, 0.4);
}

.el-main {
  background-color: var(--oa-bg);
  padding: 20px;
  height: 100%;
  overflow-y: auto;
}

.nav-badge {
  margin-left: 8px;
  position: relative;
  top: -6px;
}
.bell-badge {
  margin-right: 6px;
}
/* 铃铛角标下移，避免被 header 顶部裁切 */
.bell-badge :deep(.el-badge__content.is-fixed) {
  transform: translate(100%, -8%);
}
.bell-btn {
  color: #fff;
}
.bell-btn:hover {
  color: #fff;
  background-color: rgba(255, 255, 255, 0.15);
}

/* 顶部用户下拉 */
.user-dropdown-trigger {
  display: flex;
  align-items: center;
  gap: 10px;
  cursor: pointer;
  padding: 6px 10px;
  border-radius: 10px;
  transition: background 0.2s;
  color: #fff;
}
.user-dropdown-trigger:hover {
  background: rgba(255, 255, 255, 0.12);
}
.user-dropdown-trigger .el-avatar {
  background: rgba(255, 255, 255, 0.25);
  color: #fff;
  flex-shrink: 0;
}
.user-meta {
  display: flex;
  flex-direction: column;
  line-height: 1.2;
  align-items: flex-start;
}
.user-name {
  font-size: 14px;
  font-weight: 600;
}
.user-status {
  font-size: 12px;
  color: rgba(255, 255, 255, 0.85);
  display: flex;
  align-items: center;
  gap: 5px;
}
.status-dot {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: #67c23a;
}
.dropdown-arrow {
  font-size: 12px;
  color: rgba(255, 255, 255, 0.8);
  margin-left: 2px;
}
</style> 