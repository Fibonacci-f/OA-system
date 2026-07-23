import { createRouter, createWebHistory } from 'vue-router'
import { ElMessage } from 'element-plus'
import { usePermissionStore } from '../stores/permission'

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes: [
    {
      path: '/',
      redirect: '/emp-login'
    },
    {
      path: '/emp-login',
      name: 'EmpLogin',
      component: () => import('../components/emp/EmpLogin.vue')
    },
    {
      path: '/emp-home',
      name: 'EmpHome',
      component: () => import('../components/emp/EmpHome.vue'),
      children: [
        { path: 'info', name: 'EmpInfo', component: () => import('../components/emp/EmpInfo.vue') },
        { path: 'sign-in', name: 'EmpSignIn', component: () => import('../components/emp/EmpSignIn.vue') },
        { path: 'sign-message', name: 'EmpSignMessage', component: () => import('../components/emp/EmpSignMessage.vue') },
        { path: 'update-pwd', name: 'EmpUpdatePwd', component: () => import('../components/emp/EmpUpdatePwd.vue') },
        { path: 'reimburse', name: 'EmpReimburse', component: () => import('../components/emp/EmpReimburse.vue') },
        { path: 'leave', name: 'EmpLeave', component: () => import('../components/emp/EmpLeave.vue') },
        { path: 'notification', name: 'EmpNotification', component: () => import('../components/emp/EmpNotification.vue') },
        { path: 'ai-chat', name: 'EmpAiChat', component: () => import('../components/emp/EmpAiChat.vue') }
      ]
    },
    {
      path: '/admin-login',
      name: 'AdminLogin',
      component: () => import('../components/admin/AdminLogin.vue')
    },
    {
      path: '/admin-home',
      name: 'AdminHome',
      component: () => import('../components/admin/AdminHome.vue'),
      children: [
        { path: 'dashboard', name: 'Dashboard', component: () => import('../components/admin/Dashboard.vue') },
        { path: 'emp-list', name: 'EmpList', component: () => import('../components/admin/EmpList.vue'), meta: { permission: 'menu:emp' } },
        { path: 'dept-manage', name: 'DeptManage', component: () => import('../components/admin/DeptManage.vue'), meta: { permission: 'menu:dept' } },
        { path: 'duty-manage', name: 'DutyManage', component: () => import('../components/admin/DutyManage.vue'), meta: { permission: 'menu:duty' } },
        { path: 'sign-list', name: 'SignList', component: () => import('../components/admin/SignList.vue'), meta: { permission: 'menu:attendance' } },
        { path: 'sign-statistics', name: 'SignStatistics', component: () => import('../components/admin/SignStatistics.vue'), meta: { permission: 'menu:attendance:stats' } },
        { path: 'kb-manage', name: 'KbManage', component: () => import('../components/admin/KbManage.vue'), meta: { permission: 'menu:kb' } },
        { path: 'signed-list', name: 'SignedList', component: () => import('../components/admin/SignedList.vue'), meta: { permission: 'menu:attendance:signed' } },
        { path: 'unsigned-list', name: 'UnsignedList', component: () => import('../components/admin/UnsignedList.vue'), meta: { permission: 'menu:attendance:unsigned' } },
        { path: 'notification', name: 'NotificationManage', component: () => import('../components/admin/NotificationManage.vue'), meta: { permission: 'menu:notification' } },
        { path: 'reimburse', name: 'ReimbursementManage', component: () => import('../components/admin/ReimbursementManage.vue'), meta: { permission: 'menu:reimburse' } },
        { path: 'leave', name: 'LeaveManage', component: () => import('../components/admin/LeaveManage.vue'), meta: { permission: 'menu:leave' } },
        { path: 'role-manage', name: 'RoleManage', component: () => import('../components/admin/RoleManage.vue'), meta: { permission: 'menu:system:role' } },
        { path: 'admin-manage', name: 'AdminManage', component: () => import('../components/admin/AdminManage.vue'), meta: { permission: 'menu:system:admin' } }
      ]
    }
  ]
})

// 路由守卫：保证权限已加载，并按 meta.permission 校验页面权限
router.beforeEach(async (to, from, next) => {
  if (to.path.startsWith('/admin-home')) {
    const store = usePermissionStore()
    if (!store.loaded) {
      try {
        await store.load()
      } catch (e) {
        return next('/admin-login')
      }
    }
    const required = to.meta?.permission as string | undefined
    if (required && !store.hasPermission(required)) {
      ElMessage.error('您没有权限访问该页面')
      return next('/admin-home/dashboard')
    }
  }
  next()
})

export default router
