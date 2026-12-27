<template>
  <div class="page orders-page">
    <NavBar title="我的订单" />
    <div class="tabs">
      <button v-for="t in tabs" :key="t.value" class="tab" :class="{ on: active === t.value }" @click="changeTab(t.value)">{{ t.label }}</button>
    </div>

    <div v-if="list.length" class="order-list">
      <router-link v-for="o in list" :key="o.orderId" :to="`/order/${o.orderId}`" class="card order-card">
        <div class="o-top">
          <span class="small muted">订单号 {{ o.orderNo }}</span>
          <span class="status-text" :style="{ color: statusOf(o.status).color }">{{ statusOf(o.status).text }}</span>
        </div>
        <div class="o-mid">
          <span class="o-amt">实付 <b>{{ money(o.payAmount) }}</b></span>
          <span class="small muted">{{ formatTime(o.createdAt) }}</span>
        </div>
        <div class="o-bottom">
          <span class="small muted">{{ statusOf(o.status).desc }}</span>
          <span class="btn btn-sm" :class="o.status === 'WAIT_PAY' ? 'btn-primary' : 'btn-ghost'" @click.prevent.stop="goDetailOrPay(o)">{{ o.status === 'WAIT_PAY' ? '去支付' : '查看详情' }}</span>
        </div>
      </router-link>
    </div>
    <EmptyState v-else-if="!loading" icon="🧾" text="还没有相关订单" to="/" btnText="去逛逛" />

    <div v-if="finished && list.length" class="load-more">— 没有更多了 —</div>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { api } from '../api'
import NavBar from '../components/NavBar.vue'
import EmptyState from '../components/EmptyState.vue'
import { useUserStore } from '../stores/user'
import { toast } from '../stores/ui'
import { ORDER_STATUS, formatTime, money } from '../utils/format'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const tabs = [
  { label: '全部', value: '' },
  { label: '待支付', value: 'WAIT_PAY' },
  { label: '已支付', value: 'PAID' },
  { label: '已完成', value: 'COMPLETED' },
  { label: '已取消', value: 'CANCELLED' },
  { label: '已退款', value: 'REFUNDED' }
]
const active = ref(String(route.query.status || ''))
const list = ref([])
const page = ref(1)
const size = 10
const loading = ref(false)
const finished = ref(false)

function statusOf(s) { return ORDER_STATUS[s] || { text: s, color: '#999', desc: '' } }

async function load(reset = false) {
  if (loading.value) return
  loading.value = true
  try {
    if (reset) { page.value = 1; list.value = []; finished.value = false }
    const res = await api.orders({ buyerId: userStore.userId, status: active.value || undefined, page: page.value, size })
    list.value = reset ? res.records : list.value.concat(res.records)
    if (list.value.length >= res.total) finished.value = true
  } catch (e) { toast(e.message) } finally { loading.value = false }
}
function changeTab(v) { active.value = v; load(true) }
function goDetailOrPay(o) {
  if (o.status === 'WAIT_PAY') router.push(`/pay/${o.orderId}`)
  else router.push(`/order/${o.orderId}`)
}

onMounted(() => load(true))
</script>

<style scoped>
.orders-page { background: #f5f6f8; }
.tabs { display: flex; gap: 4px; padding: 8px 8px 2px; overflow-x: auto; position: sticky; top: 46px; background: #f5f6f8; z-index: 30; }
.tab { flex: 0 0 auto; height: 30px; padding: 0 12px; border-radius: 15px; font-size: 13px; color: var(--text-2); }
.tab.on { background: var(--red-soft); color: var(--red); font-weight: 700; }
.order-list { padding-top: 4px; }
.order-card { display: block; }
.o-top { display: flex; justify-content: space-between; align-items: center; }
.o-mid { display: flex; justify-content: space-between; align-items: baseline; margin: 10px 0 6px; }
.o-amt { font-size: 13px; color: var(--text-2); }
.o-amt b { color: var(--text); font-size: 16px; }
.o-bottom { display: flex; justify-content: space-between; align-items: center; border-top: 1px dashed var(--line); padding-top: 9px; }
.o-bottom .small { flex: 1; padding-right: 8px; }
.load-more { text-align: center; color: var(--muted); font-size: 12px; padding: 12px 0; }
</style>
