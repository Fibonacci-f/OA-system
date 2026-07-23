<template>
  <div class="dashboard oa-bg">
    <div class="dashboard-header">
      <span class="header-text">🏠 后台管理</span>
    </div>

    <div class="dashboard-content">
      <!-- 欢迎卡片 -->
      <el-row :gutter="20">
        <el-col :span="24">
          <el-card class="welcome-card">
            <div class="welcome">
              <div class="welcome-icon">
                <el-icon><User /></el-icon>
              </div>
              <div>
                <div class="welcome-title">欢迎您，{{ store.adminInfo.name || '管理员' }}！</div>
                <div class="welcome-sub">
                  当前角色：
                  <el-tag
                    v-for="r in roleNames"
                    :key="r.code"
                    :type="r.code === 'super_admin' ? 'danger' : 'info'"
                    size="small"
                    class="role-tag"
                  >{{ r.name }}</el-tag>
                </div>
              </div>
            </div>
          </el-card>
        </el-col>
      </el-row>

      <!-- 统计卡片 -->
      <el-row :gutter="20" class="stats-row">
        <el-col :xs="24" :sm="8" v-for="s in stats" :key="s.label">
          <el-card class="stat-card" :body-style="{ padding: '0' }">
            <div class="stat-body" :style="{ background: s.gradient }">
              <div class="stat-decor" />
              <div class="stat-icon-wrap">
                <el-icon><component :is="s.icon" /></el-icon>
              </div>
              <div class="stat-info">
                <div class="stat-num">{{ s.value }}</div>
                <div class="stat-label">{{ s.label }}</div>
              </div>
            </div>
          </el-card>
        </el-col>
      </el-row>

      <!-- 快速导航 -->
      <el-row :gutter="20" class="nav-row">
        <el-col :span="24">
          <el-card class="nav-card">
            <template #header>
              <div class="card-header">
                <el-icon class="header-icon"><Compass /></el-icon>
                <span>⚡ 快速导航</span>
              </div>
            </template>
            <div class="quick-nav">
              <div
                v-for="nav in visibleNavs"
                :key="nav.index"
                class="nav-item"
                @click="$router.push(nav.index)"
                :style="{ '--nav-color': nav.color }"
              >
                <div class="nav-icon">
                  <el-icon><component :is="nav.icon" /></el-icon>
                </div>
                <div class="nav-title">{{ nav.title }}</div>
                <div class="nav-desc">{{ nav.desc }}</div>
              </div>
              <span v-if="visibleNavs.length === 0" class="tip">暂无可用快捷入口</span>
            </div>
          </el-card>
        </el-col>
      </el-row>

      <!-- 系统信息 -->
      <el-row :gutter="20" class="info-row">
        <el-col :span="24">
          <el-card>
            <template #header>
              <div class="card-header">
                <el-icon class="header-icon"><Monitor /></el-icon>
                <span>ℹ️ 系统信息</span>
              </div>
            </template>
            <div class="system-info">
              <p><strong>系统版本：</strong>OA办公系统 v2.0</p>
              <p><strong>当前时间：</strong>{{ currentTime }}</p>
              <p><strong>系统状态：</strong><el-tag type="success">运行正常</el-tag></p>
            </div>
          </el-card>
        </el-col>
      </el-row>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, onUnmounted } from 'vue'
import axios from 'axios'
import {
  User,
  UserFilled,
  OfficeBuilding,
  Briefcase,
  Calendar,
  Collection,
  Bell,
  Money,
  Key,
  Histogram,
  Compass,
  Monitor
} from '@element-plus/icons-vue'
import { usePermissionStore } from '../../stores/permission'

const store = usePermissionStore()
const currentTime = ref('')
let timer: NodeJS.Timeout

const roleMap: Record<string, string> = {
  super_admin: '超级管理员',
  hr_admin: '人事管理员',
  attendance_admin: '考勤管理员',
  copywriter_admin: '文案管理员',
  finance_admin: '财务管理员'
}
const roleNames = computed(() => store.roles.map(code => ({ code, name: roleMap[code] || code })))

const stats = ref([
  {
    label: '员工数量',
    value: '-',
    icon: UserFilled,
    gradient: 'linear-gradient(135deg, #4a7be0 0%, #6a4af0 100%)'
  },
  {
    label: '部门数量',
    value: '-',
    icon: OfficeBuilding,
    gradient: 'linear-gradient(135deg, #0ba360 0%, #3cba92 100%)'
  },
  {
    label: '当日签到人次',
    value: '-',
    icon: Histogram,
    gradient: 'linear-gradient(135deg, #f0983a 0%, #e66e22 100%)'
  }
])

const loadStats = async () => {
  try {
    const res = await axios.get('/api/v1/admin/dashboard/stats')
    const data = res.data?.data || {}
    stats.value[0].value = String(data.empCount ?? 0)
    stats.value[1].value = String(data.deptCount ?? 0)
    stats.value[2].value = String(data.todaySignInCount ?? 0)
  } catch (e) {
    console.error('加载统计数据失败', e)
  }
}

const allNavs = [
  {
    index: '/admin-home/emp-list',
    title: '员工管理',
    desc: '查看与管理企业员工',
    perm: 'menu:emp',
    icon: User,
    color: '#4a7be0'
  },
  {
    index: '/admin-home/dept-manage',
    title: '部门管理',
    desc: '维护组织架构',
    perm: 'menu:dept',
    icon: OfficeBuilding,
    color: '#0ba360'
  },
  {
    index: '/admin-home/duty-manage',
    title: '职务管理',
    desc: '配置岗位职称',
    perm: 'menu:duty',
    icon: Briefcase,
    color: '#e6a23c'
  },
  {
    index: '/admin-home/sign-list',
    title: '考勤管理',
    desc: '签到记录与统计',
    perm: 'menu:attendance',
    icon: Calendar,
    color: '#909399'
  },
  {
    index: '/admin-home/kb-manage',
    title: '知识库管理',
    desc: 'AI 客服知识条目',
    perm: 'menu:kb',
    icon: Collection,
    color: '#4a7be0'
  },
  {
    index: '/admin-home/notification',
    title: '通知管理',
    desc: '发布系统公告',
    perm: 'menu:notification',
    icon: Bell,
    color: '#0ba360'
  },
  {
    index: '/admin-home/reimburse',
    title: '报销管理',
    desc: '审批员工报销',
    perm: 'menu:reimburse',
    icon: Money,
    color: '#e6a23c'
  },
  {
    index: '/admin-home/role-manage',
    title: '角色管理',
    desc: '角色与权限配置',
    perm: 'menu:system:role',
    icon: Key,
    color: '#f56c6c'
  },
  {
    index: '/admin-home/admin-manage',
    title: '管理员管理',
    desc: '管理员账号维护',
    perm: 'menu:system:admin',
    icon: UserFilled,
    color: '#f56c6c'
  }
]
const visibleNavs = computed(() => allNavs.filter(n => store.hasPermission(n.perm)))

const updateTime = () => {
  currentTime.value = new Date().toLocaleString('zh-CN')
}

onMounted(() => {
  updateTime()
  timer = setInterval(updateTime, 1000)
  loadStats()
})
onUnmounted(() => {
  if (timer) clearInterval(timer)
})
</script>

<style scoped>
.dashboard { padding: 20px; }

.dashboard-header {
  margin-bottom: 20px;
  padding: 18px 26px;
  border-radius: 16px;
  background: linear-gradient(120deg, #4a7be0 0%, #6a4af0 100%);
  box-shadow: 0 10px 30px rgba(74, 123, 224, 0.35);
}
.header-text {
  font-size: 25px;
  font-weight: bold;
  color: #fff;
  letter-spacing: 1px;
}

.dashboard :deep(.el-card) {
  border-radius: 16px;
  border: none;
  box-shadow: 0 6px 20px rgba(31, 35, 80, 0.06);
}
.dashboard :deep(.el-card__header) {
  border-bottom: 1px solid #f2f3f8;
  padding: 16px 22px;
  font-weight: 600;
  color: #303133;
}

.card-header {
  display: flex;
  align-items: center;
  gap: 8px;
}
.card-header .header-icon {
  color: #4a7be0;
  font-size: 18px;
}

/* 欢迎卡片 */
.welcome { display: flex; align-items: center; gap: 16px; }
.welcome-icon {
  font-size: 48px;
  color: #fff;
  width: 72px;
  height: 72px;
  border-radius: 18px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(120deg, #4a7be0 0%, #6a4af0 100%);
  box-shadow: 0 8px 20px rgba(74, 123, 224, 0.35);
  flex-shrink: 0;
}
.welcome-title { font-size: 20px; font-weight: bold; }
.welcome-sub { margin-top: 6px; color: #606266; }
.role-tag { margin-left: 4px; }

/* 统计卡片 */
.stats-row { margin-top: 20px; }
.stat-card { overflow: hidden; }
.stat-body {
  display: flex;
  align-items: center;
  padding: 24px;
  color: #fff;
  position: relative;
  overflow: hidden;
  min-height: 110px;
}
.stat-decor {
  position: absolute;
  right: -20px;
  bottom: -20px;
  width: 110px;
  height: 110px;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.12);
}
.stat-icon-wrap {
  width: 56px;
  height: 56px;
  border-radius: 14px;
  background: rgba(255, 255, 255, 0.22);
  backdrop-filter: blur(4px);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 28px;
  margin-right: 16px;
  flex-shrink: 0;
}
.stat-info { position: relative; z-index: 1; }
.stat-num {
  font-size: 32px;
  font-weight: 700;
  line-height: 1;
  margin-bottom: 6px;
}
.stat-label {
  font-size: 14px;
  opacity: 0.92;
}

/* 快速导航 */
.nav-row { margin-top: 20px; }
.nav-card :deep(.el-card__body) { padding: 22px; }
.quick-nav {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(170px, 1fr));
  gap: 16px;
}
.nav-item {
  position: relative;
  background: #fff;
  border-radius: 16px;
  padding: 20px;
  cursor: pointer;
  border: 1px solid #f0f0f5;
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  overflow: hidden;
  transition: all 0.25s ease;
}
.nav-item::before {
  content: '';
  position: absolute;
  inset: 0;
  background: linear-gradient(120deg, rgba(74, 123, 224, 0.04), rgba(106, 74, 240, 0.04));
  opacity: 0;
  transition: opacity 0.25s ease;
}
.nav-item:hover {
  transform: translateY(-4px);
  box-shadow: 0 12px 30px rgba(31, 35, 80, 0.12);
  border-color: transparent;
}
.nav-item:hover::before { opacity: 1; }
.nav-icon {
  width: 48px;
  height: 48px;
  border-radius: 14px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 24px;
  color: #fff;
  background: var(--nav-color);
  margin-bottom: 14px;
  transition: transform 0.25s ease;
  flex-shrink: 0;
}
.nav-item:hover .nav-icon { transform: scale(1.08); }
.nav-title {
  font-size: 16px;
  font-weight: 700;
  color: #303133;
  position: relative;
  z-index: 1;
}
.nav-desc {
  font-size: 12px;
  color: #909399;
  margin-top: 5px;
  line-height: 1.4;
  position: relative;
  z-index: 1;
}
.tip { color: #909399; }

/* 系统信息 */
.info-row { margin-top: 20px; }
.system-info p { margin: 10px 0; color: #606266; }
.system-info :deep(.el-tag--success) {
  background: rgba(103, 194, 58, 0.12);
  border-color: transparent;
  color: #67c23a;
}
</style>
