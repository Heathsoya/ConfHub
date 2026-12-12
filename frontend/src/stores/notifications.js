import { defineStore } from 'pinia'
import { getUnreadCount } from '../api/notification'

export const useNotificationStore = defineStore('notifications', {
  state: () => ({
    unreadCount: 0
  }),
  actions: {
    async refresh() {
      try {
        const res = await getUnreadCount()
        this.unreadCount = res.data?.unreadCount ?? 0
      } catch {
        this.unreadCount = 0
      }
    },
    clear() {
      this.unreadCount = 0
    }
  }
})
