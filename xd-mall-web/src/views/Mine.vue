<template>
  <div class="page with-tab mine-page">
    <div class="mine-head">
      <div class="avatar">{{ user.isLogin ? user.nickname.slice(0, 1) : '客' }}</div>
      <div class="flex-1" v-if="user.isLogin">
        <div class="nick">{{ user.nickname }} <span class="role-tag">{{ roleText(user.role) }}</span></div>
        <div class="phone">{{ maskPhone(user.phone) }} · 用户ID {{ user.userId }}</div>
      </div>
      <div class="flex-1" v-else>
        <div class="nick">未登录</div>
        <div class="phone">登录后查看订单和购物车</div>
      </div>
      <router-link v-if="!user.isLogin" to="/login" class="login-btn">登录 / 注册</router-link>
      <button v-else class="logout-btn" @click="logout">退出</button>
    </div>

    <div class="card flush">
      <div class="card-head">
        <b>我的订单</b>
        <router-link to="/orders" class="small muted">全部订单 ›</router-link>
      </div>
      <div class="order-shortcuts">
        <router-link v-for="s in shortcuts" :key="s.status" :to="{ path: '/orders', query: { status: s.status } }" class="shortcut">
          <span class="sc-ico">{{ s.icon }}</span>
          <span>{{ s.label }}</span>
        </router-link>
      </div>
    </div>

    <div class="card flush menu">
      <router-link to="/address" class="menu-item"><span class="mi-ico">📍</span><span class="flex-1">收货地址</span><span class="muted">›</span></router-link>
      <router-link to="/notifications" class="menu-item">
        <span class="mi-ico">🔔</span><span class="flex-1">消息通知</span>
        <span v-if="unread > 0" class="red-badge">{{ unread }}</span><span class="muted">›</span>
      </router-link>
      <router-link v-if="user.isSeller" to="/seller" class="menu-item"><span class="mi-ico">🏪</span><span class="flex-1">卖家中心</span><span class="tag red">卖家</span><span class="muted">›</span></router-link>
      <button class="menu-item" @click="about"><span class="mi-ico">ℹ️</span><span class="flex-1" style="text-align: left">关于饷店</span><span class="muted small">v1.0.0 ›</span></button>
    </div>

    <div class="mine-tip small muted">“饷店”电商系统 · 软件体系结构课程实验</div>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { api } from '../api'
import { useUserStore } from '../stores/user'
import { useCartStore } from '../stores/cart'
import { toast } from '../stores/ui'
import { maskPhone, roleText } from '../utils/format'

const router = useRouter()
const user = useUserStore()
const cartStore = useCartStore()
const unread = ref(0)
const shortcuts = [
  { label: '待支付', status: 'WAIT_PAY', icon: '💳' },
  { label: '已支付', status: 'PAID', icon: '📦' },
  { label: '已完成', status: 'COMPLETED', icon: '✅' },
  { label: '已退款', status: 'REFUNDED', icon: '💸' }
]

function logout() {
  user.logout()
  cartStore.clear()
  unread.value = 0
  toast('已退出登录')
  router.replace('/')
}
function about() { toast('饷店 v1.0.0 · Vue 3 + Vite + Spring Boot') }

onMounted(async () => {
  cartStore.refresh()
  if (user.isLogin) {
    try {
      const res = await api.notifications({ page: 1, size: 1 })
      unread.value = res.unreadCount
    } catch (e) { /* ignore */ }
  }
})
</script>

<style scoped>
.mine-page { background: #f5f6f8; }
.mine-head { display: flex; align-items: center; gap: 12px; padding: 30px 18px 34px; background: linear-gradient(135deg, #ff5b3c, #f0382b); color: #fff; border-radius: 0 0 24px 24px; }
.avatar { width: 56px; height: 56px; border-radius: 50%; background: rgba(255, 255, 255, 0.25); border: 2px solid rgba(255, 255, 255, 0.6); display: flex; align-items: center; justify-content: center; font-size: 24px; font-weight: 700; }
.nick { font-size: 18px; font-weight: 700; display: flex; align-items: center; gap: 6px; }
.role-tag { font-size: 11px; font-weight: 400; background: rgba(255, 255, 255, 0.25); padding: 1px 7px; border-radius: 8px; }
.phone { font-size: 12px; opacity: 0.9; margin-top: 2px; }
.login-btn { background: #fff; color: var(--red); font-size: 13px; font-weight: 700; padding: 7px 14px; border-radius: 16px; }
.logout-btn { border: 1px solid rgba(255, 255, 255, 0.7); color: #fff; font-size: 12px; padding: 5px 12px; border-radius: 14px; }
.card-head { display: flex; justify-content: space-between; align-items: center; padding: 13px 14px 4px; }
.order-shortcuts { display: flex; padding: 10px 0 14px; }
.shortcut { flex: 1; display: flex; flex-direction: column; align-items: center; gap: 4px; font-size: 12px; color: var(--text-2); }
.sc-ico { font-size: 21px; }
.menu { margin-top: 10px; }
.menu-item { display: flex; align-items: center; gap: 10px; padding: 14px; border-bottom: 1px solid var(--line); font-size: 14px; width: 100%; }
.menu-item:last-child { border-bottom: none; }
.mi-ico { font-size: 17px; width: 22px; text-align: center; }
.red-badge { min-width: 18px; height: 18px; border-radius: 9px; background: var(--red); color: #fff; font-size: 11px; line-height: 18px; text-align: center; padding: 0 5px; }
.mine-tip { text-align: center; margin-top: 26px; }
</style>
