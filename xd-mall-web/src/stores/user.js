import { defineStore } from 'pinia'

// 登录态：token + 用户信息保存在 localStorage，刷新页面不丢失
export const useUserStore = defineStore('user', {
  state: () => ({
    token: localStorage.getItem('xd_token') || '',
    userId: Number(localStorage.getItem('xd_uid')) || null,
    nickname: localStorage.getItem('xd_nick') || '',
    role: localStorage.getItem('xd_role') || '',
    phone: localStorage.getItem('xd_phone') || ''
  }),
  getters: {
    isLogin: (s) => !!s.token,
    isSeller: (s) => s.role === 'SELLER'
  },
  actions: {
    setLogin(vo, phone) {
      this.token = vo.token
      this.userId = vo.userId
      this.nickname = vo.nickname
      this.role = vo.role
      this.phone = phone || this.phone
      localStorage.setItem('xd_token', this.token)
      localStorage.setItem('xd_uid', this.userId)
      localStorage.setItem('xd_nick', this.nickname)
      localStorage.setItem('xd_role', this.role)
      localStorage.setItem('xd_phone', this.phone || '')
    },
    logout() {
      this.token = ''
      this.userId = null
      this.nickname = ''
      this.role = ''
      this.phone = ''
      ;['xd_token', 'xd_uid', 'xd_nick', 'xd_role', 'xd_phone'].forEach((k) => localStorage.removeItem(k))
    }
  }
})
