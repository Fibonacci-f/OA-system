import { defineStore } from 'pinia'
import axios from 'axios'

/**
 * 权限状态：登录后从 /auth/info 加载当前管理员的角色与权限编码。
 */
export const usePermissionStore = defineStore('permission', {
  state: () => ({
    permissions: [] as string[],
    roles: [] as string[],
    adminInfo: {} as { id?: number; name?: string },
    loaded: false
  }),
  getters: {
    isSuperAdmin: (state) => state.roles.includes('super_admin')
  },
  actions: {
    hasPermission(code: string): boolean {
      if (this.roles.includes('super_admin')) return true
      return this.permissions.includes(code)
    },
    hasRole(code: string): boolean {
      return this.roles.includes(code)
    },
    async load() {
      const res = await axios.get('/api/v1/admin/auth/info')
      const d = res.data?.data || {}
      this.permissions = d.permissions || []
      this.roles = d.roles || []
      this.adminInfo = { id: d.id, name: d.name }
      this.loaded = true
    },
    clear() {
      this.permissions = []
      this.roles = []
      this.adminInfo = {}
      this.loaded = false
    }
  }
})
