import { defineStore } from 'pinia'
import axios from 'axios'

/**
 * 通知公告未读状态：用于顶部铃铛角标的实时刷新（站内信）。
 */
export const useNotificationStore = defineStore('notification', {
  state: () => ({
    unreadCount: 0 as number
  }),
  actions: {
    async refresh() {
      try {
        const res = await axios.get('/api/v1/employee/notification/unread-count')
        if (res.data?.code === 200) {
          this.unreadCount = res.data.data || 0
        }
      } catch {
        /* 忽略：未登录或网络异常时不打扰用户 */
      }
    }
  }
})
