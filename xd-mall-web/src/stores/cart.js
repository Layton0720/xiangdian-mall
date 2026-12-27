import { defineStore } from 'pinia'
import { api } from '../api'
import { useUserStore } from './user'

// 购物车角标数量
export const useCartStore = defineStore('cart', {
  state: () => ({ count: 0 }),
  actions: {
    async refresh() {
      const user = useUserStore()
      if (!user.isLogin) { this.count = 0; return }
      try {
        const data = await api.cart()
        this.count = (data.items || []).reduce((sum, it) => sum + it.quantity, 0)
      } catch (e) {
        this.count = 0
      }
    },
    clear() { this.count = 0 }
  }
})
