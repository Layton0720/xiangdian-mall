<template>
  <nav class="tabbar">
    <router-link v-for="t in tabs" :key="t.path" :to="t.path" class="tab-item" :class="{ active: isActive(t.path) }">
      <span class="tab-ico">
        <svg viewBox="0 0 24 24" width="23" height="23" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">
          <path v-if="t.icon === 'home'" d="M3 10.5 12 3l9 7.5V21h-6v-6h-6v6H3z" />
          <template v-else-if="t.icon === 'discover'">
            <circle cx="12" cy="12" r="9" />
            <path d="M15.5 8.5l-2 5-5 2 2-5z" />
          </template>
          <template v-else-if="t.icon === 'cart'">
            <path d="M3 4h2l2.4 11h11.2L21 7H6.2" />
            <circle cx="9" cy="19" r="1.4" /><circle cx="17" cy="19" r="1.4" />
          </template>
          <template v-else-if="t.icon === 'bell'">
            <path d="M6 16V11a6 6 0 0 1 12 0v5l1.5 2h-15z" />
            <path d="M10 20a2 2 0 0 0 4 0" />
          </template>
          <template v-else>
            <circle cx="12" cy="8" r="4" />
            <path d="M4 21c1.5-4 4.5-6 8-6s6.5 2 8 6" />
          </template>
        </svg>
        <span v-if="t.icon === 'cart' && cartStore.count > 0" class="badge">{{ cartStore.count > 99 ? '99+' : cartStore.count }}</span>
      </span>
      <span class="tab-label">{{ t.label }}</span>
    </router-link>
  </nav>
</template>

<script setup>
import { useRoute } from 'vue-router'
import { useCartStore } from '../stores/cart'

const tabs = [
  { path: '/', label: '首页', icon: 'home' },
  { path: '/discover', label: '一起逛', icon: 'discover' },
  { path: '/cart', label: '购物车', icon: 'cart' },
  { path: '/notifications', label: '消息', icon: 'bell' },
  { path: '/mine', label: '我的', icon: 'user' }
]
const route = useRoute()
const cartStore = useCartStore()
function isActive(path) { return route.path === path }
</script>

<style scoped>
.tabbar {
  position: fixed; bottom: 0; left: 50%; transform: translateX(-50%);
  width: 100%; max-width: 430px; height: 56px;
  background: #fff; border-top: 1px solid #f0f1f3;
  display: flex; z-index: 60;
  padding-bottom: env(safe-area-inset-bottom);
}
.tab-item { flex: 1; display: flex; flex-direction: column; align-items: center; justify-content: center; color: #8a9099; gap: 2px; }
.tab-item.active { color: var(--red); }
.tab-ico { position: relative; display: flex; }
.tab-label { font-size: 10px; }
.badge { position: absolute; top: -5px; right: -12px; min-width: 16px; height: 16px; padding: 0 4px; border-radius: 8px; background: var(--red); color: #fff; font-size: 10px; line-height: 16px; text-align: center; }
</style>
