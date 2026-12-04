import { defineStore } from 'pinia'
import { fetchMe as apiFetchMe, login as apiLogin, logout as apiLogout } from '../api/auth'

export const useAuthStore = defineStore('auth', {
  state: () => ({
    user: null,
    loaded: false
  }),
  getters: {
    isLoggedIn: (state) => !!state.user,
    roles: (state) => state.user?.roles ?? [],
    isAdmin: (state) => (state.user?.roles ?? []).includes('ADMIN')
  },
  actions: {
    async fetchMe() {
      try {
        const res = await apiFetchMe()
        this.user = res.data
      } catch {
        this.user = null
      } finally {
        this.loaded = true
      }
    },
    async login(email, password) {
      const res = await apiLogin({ email, password })
      this.user = res.data
      this.loaded = true
      return res.data
    },
    async logout() {
      try {
        await apiLogout()
      } finally {
        this.user = null
      }
    },
    setProfile(profile) {
      if (this.user) {
        this.user = { ...this.user, profile }
      }
    }
  }
})
