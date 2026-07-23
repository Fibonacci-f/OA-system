<template>
  <div class="admin-home">
    <el-container>
      <!-- 头部 -->
      <el-header>
        <div class="header-content">
          <div class="brand">
            <div class="brand-logo"><el-icon><Setting /></el-icon></div>
            <h2>星辰 OA 管理系统</h2>
          </div>
          <div class="user-info">
            <el-tag
              v-for="r in roleNames"
              :key="r.code"
              :type="r.code === 'super_admin' ? 'danger' : 'info'"
              size="small"
              class="role-tag"
            >{{ r.name }}</el-tag>
            <el-dropdown trigger="click" @command="handleUserCommand" popper-class="user-dropdown-popper">
              <div class="user-dropdown-trigger">
                <el-avatar :size="36"><el-icon><User /></el-icon></el-avatar>
                <div class="user-meta">
                  <span class="user-name">{{ store.adminInfo.name || '管理员' }}</span>
                  <span class="user-status"><i class="status-dot" />在线</span>
                </div>
                <el-icon class="dropdown-arrow"><ArrowDown /></el-icon>
              </div>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item command="logout">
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
        <!-- 侧边栏：根据权限动态渲染 -->
        <el-aside width="200px">
          <el-menu
            v-if="store.loaded"
            :default-active="$route.path"
            router
            background-color="#304156"
            text-color="#bfcbd9"
            active-text-color="#409EFF"
          >
            <template v-for="menu in visibleMenus" :key="menu.index">
              <!-- 无子菜单 -->
              <el-menu-item v-if="!menu.children || menu.children.length === 0" :index="menu.index">
                <el-icon><component :is="menu.icon" /></el-icon>
                <span>{{ menu.title }}</span>
              </el-menu-item>

              <!-- 有子菜单 -->
              <el-sub-menu v-else :index="menu.index">
                <template #title>
                  <el-icon><component :is="menu.icon" /></el-icon>
                  <span>{{ menu.title }}</span>
                </template>
                <el-menu-item
                  v-for="child in menu.children"
                  :key="child.index"
                  :index="child.index"
                >
                  {{ child.title }}
                </el-menu-item>
              </el-sub-menu>
            </template>
          </el-menu>
          <div v-else class="menu-loading">菜单加载中...</div>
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
import { computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { User, ArrowDown, SwitchButton, Setting } from '@element-plus/icons-vue'
import axios from 'axios'
import { usePermissionStore } from '../../stores/permission'

const router = useRouter()
const store = usePermissionStore()

const roleMap: Record<string, string> = {
  super_admin: '超级管理员',
  hr_admin: '人事管理员',
  attendance_admin: '考勤管理员',
  copywriter_admin: '文案管理员',
  finance_admin: '财务管理员'
}
const roleNames = computed(() => store.roles.map(code => ({ code, name: roleMap[code] || code })))

// 全部菜单定义（perm 为该菜单所需权限编码）
const allMenus = [
  { index: '/admin-home/dashboard', title: '数据面板', icon: 'Odometer', perm: 'menu:dashboard' },
  { index: '/admin-home/emp-list', title: '员工管理', icon: 'User', perm: 'menu:emp' },
  { index: '/admin-home/dept-manage', title: '部门管理', icon: 'OfficeBuilding', perm: 'menu:dept' },
  { index: '/admin-home/duty-manage', title: '职务管理', icon: 'Briefcase', perm: 'menu:duty' },
  {
    index: '/admin-home/attendance', title: '考勤管理', icon: 'Clock', perm: 'menu:attendance',
    children: [
      { index: '/admin-home/sign-list', title: '考勤记录', perm: 'menu:attendance' },
      { index: '/admin-home/signed-list', title: '已签到列表', perm: 'menu:attendance:signed' },
      { index: '/admin-home/unsigned-list', title: '未签到列表', perm: 'menu:attendance:unsigned' },
      { index: '/admin-home/sign-statistics', title: '考勤统计', perm: 'menu:attendance:stats' }
    ]
  },
  { index: '/admin-home/kb-manage', title: '知识库管理', icon: 'ChatDotRound', perm: 'menu:kb' },
  { index: '/admin-home/notification', title: '通知管理', icon: 'Bell', perm: 'menu:notification' },
  { index: '/admin-home/reimburse', title: '报销管理', icon: 'Money', perm: 'menu:reimburse' },
  { index: '/admin-home/leave', title: '请假管理', icon: 'Calendar', perm: 'menu:leave' },
  {
    index: '/admin-home/system', title: '系统设置', icon: 'Setting', perm: 'menu:system',
    children: [
      { index: '/admin-home/role-manage', title: '角色管理', perm: 'menu:system:role' },
      { index: '/admin-home/admin-manage', title: '管理员管理', perm: 'menu:system:admin' }
    ]
  }
]

const visibleMenus = computed(() => {
  return allMenus
    .map(menu => {
      if (menu.children) {
        const children = menu.children.filter(c => store.hasPermission(c.perm))
        // 父菜单可见条件：自身有权限 或 存在可见子菜单
        if (store.hasPermission(menu.perm) || children.length > 0) {
          return { ...menu, children }
        }
        return null
      }
      return (store.hasPermission(menu.perm) || menu.perm === 'menu:dashboard') ? menu : null
    })
    .filter(Boolean) as typeof allMenus
})

onMounted(async () => {
  // 刷新后直接进入管理页时，确保权限已加载
  if (!store.loaded) {
    try {
      await store.load()
    } catch (error) {
      console.error('加载权限失败', error)
      router.push('/admin-login')
    }
  }
})

const handleUserCommand = (command: string) => {
  if (command === 'logout') {
    logout()
  }
}

const logout = async () => {
  try {
    await ElMessageBox.confirm('确定要退出登录吗？', '退出确认', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })
    try {
      await axios.post('/api/v1/admin/auth/logout')
    } catch (e) { /* 忽略 */ }
    store.clear()
    ElMessage.success('退出登录成功')
    router.push('/admin-login')
  } catch {
    ElMessage.info('已取消退出')
  }
}
</script>

<style scoped>
.admin-home {
  height: 100vh;
  background-color: #f5f5f5;
  overflow: hidden;
}
.admin-home .el-container { height: 100vh; }
.admin-home .el-container:nth-child(2) { height: calc(100vh - 60px); }

.el-header {
  background: linear-gradient(120deg, #3d6fd6 0%, #5a3ce0 100%);
  color: #fff;
  line-height: 60px;
  height: 60px !important;
  box-shadow: 0 4px 20px rgba(58, 95, 185, 0.45);
  position: relative;
  z-index: 10;
}
.header-content {
  display: flex;
  justify-content: space-between;
  align-items: center;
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
.user-info {
  display: flex;
  align-items: center;
  gap: 12px;
}
.role-tag { margin-left: 4px; }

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

.el-aside {
  background: linear-gradient(180deg, #2b2f63 0%, #1c2047 100%);
  width: 210px !important;
  height: 100%;
}
.el-menu { border-right: none; height: 100%; }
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
  background: linear-gradient(120deg, #4a7be0 0%, #6a4af0 100%);
  color: #fff;
  box-shadow: 0 6px 16px rgba(74, 123, 224, 0.4);
}
.el-menu :deep(.el-sub-menu__title) {
  color: #c7cdf0;
  border-radius: 10px;
  margin: 6px 12px;
}
.el-menu :deep(.el-sub-menu__title:hover) {
  background: rgba(255, 255, 255, 0.08);
  color: #fff;
}
.el-menu :deep(.el-sub-menu .el-menu-item) {
  margin: 4px 12px;
}
.menu-loading {
  color: #bfcbd9;
  text-align: center;
  padding-top: 20px;
  font-size: 14px;
}

.el-main {
  background: linear-gradient(135deg, #f0f4ff 0%, #f8f0ff 40%, #eef7ff 100%);
  padding: 20px;
  height: 100%;
  overflow-y: auto;
}
</style>
