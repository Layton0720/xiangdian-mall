<template>
  <div class="page order-detail with-bar" v-if="order">
    <NavBar title="订单详情" />

    <div class="status-head" :style="{ background: headBg }">
      <div class="st-name">{{ st.text }}</div>
      <div class="st-desc">{{ st.desc }}</div>
    </div>

    <div class="card addr-card" v-if="order.address">
      <span class="pin">📍</span>
      <div>
        <div class="addr1"><b>{{ order.address.receiver }}</b> {{ order.address.phone }}</div>
        <div class="addr2">{{ order.address.detail }}</div>
      </div>
    </div>

    <div class="card flush">
      <div v-for="it in order.items" :key="it.itemId" class="item">
        <img :src="it.mainImage" class="i-img" alt="" />
        <div class="flex-1">
          <div class="i-title ellipsis-2">{{ it.title }}</div>
          <div class="small muted">{{ specsText(it.specs) }}</div>
          <div class="i-row"><span>{{ money(it.price) }} × {{ it.quantity }}</span><b>{{ money(it.amount) }}</b></div>
        </div>
        <button v-if="order.status === 'COMPLETED' && !hasActiveAfterSale" class="btn btn-sm btn-ghost red i-btn" @click="goApply(it)">申请售后</button>
      </div>
      <div class="amt-row"><span>商品总额</span><span>{{ money(order.totalAmount) }}</span></div>
      <div class="amt-row"><span>实付金额</span><span class="price"><span class="rmb">¥</span><span class="int">{{ parts(order.payAmount).int }}</span><span class="dec">{{ parts(order.payAmount).dec }}</span></span></div>
    </div>

    <div class="card" v-if="order.afterSale">
      <div class="blk-title">售后信息</div>
      <div class="kv"><span>售后单号</span><b>#{{ order.afterSale.afterSaleId }}</b></div>
      <div class="kv"><span>售后类型</span><b>{{ AFTER_SALE_TYPE[order.afterSale.type] || order.afterSale.type }}</b></div>
      <div class="kv"><span>申请原因</span><b>{{ order.afterSale.reason }}</b></div>
      <div class="kv"><span>处理状态</span><b :style="{ color: asStatus.color }">{{ asStatus.text }}</b></div>
      <div v-if="order.afterSale.status === 'WAIT_BUYER_SHIP'" class="as-tip">
        <div class="small muted">卖家已同意退货，请填写退货物流单号：</div>
        <button class="btn btn-primary btn-sm" style="margin-top: 8px" @click="shipDialog = true">填写退货物流</button>
      </div>
      <div v-if="order.afterSale.status === 'WAIT_SELLER_RECEIVE'" class="small muted" style="margin-top: 6px">已寄回商品，等待卖家确认收货后原路退款。</div>
    </div>

    <div class="card" v-if="order.payment">
      <div class="blk-title">支付信息</div>
      <div class="kv"><span>支付方式</span><b>{{ order.payment.channel === 'WECHAT' ? '微信支付' : order.payment.channel }}</b></div>
      <div class="kv"><span>支付状态</span><b>{{ PAY_STATUS[order.payment.status] || order.payment.status }}</b></div>
      <div class="kv"><span>微信交易号</span><b class="mono">{{ order.payment.transactionId || '—' }}</b></div>
      <div class="kv"><span>支付时间</span><b>{{ formatTime(order.payment.paidAt) || '—' }}</b></div>
    </div>

    <div class="card">
      <div class="blk-title">订单信息</div>
      <div class="kv"><span>订单编号</span><b class="mono">{{ order.orderNo }}</b></div>
      <div class="kv"><span>下单时间</span><b>{{ formatTime(order.createdAt) }}</b></div>
      <div class="kv"><span>支付截止</span><b>{{ formatTime(order.payDeadline) }}</b></div>
    </div>

    <div class="action-bar">
      <template v-if="order.status === 'WAIT_PAY'">
        <button class="btn btn-ghost" @click="cancelTimeout">取消订单</button>
        <button class="btn btn-primary" @click="router.push(`/pay/${order.orderId}`)">去支付 {{ money(order.payAmount) }}</button>
      </template>
      <template v-else-if="order.status === 'PAID'">
        <div class="tip flex-1 small muted">买家已付款，收到货后请确认收货</div>
        <button class="btn btn-primary" @click="confirmReceipt">确认收货</button>
      </template>
      <template v-else>
        <div class="tip flex-1 small muted">{{ st.desc }}</div>
        <router-link to="/orders" class="btn btn-ghost">返回订单列表</router-link>
      </template>
    </div>

    <!-- 填写退货物流 -->
    <div v-if="shipDialog" class="sheet-mask" @click.self="shipDialog = false">
      <div class="sheet">
        <div class="sheet-head"><span>填写退货物流</span><button class="sheet-close" @click="shipDialog = false">×</button></div>
        <div class="form-item">
          <label class="form-label">物流公司</label>
          <input v-model.trim="ship.logisticsCompany" class="field" placeholder="如：顺丰速运" />
        </div>
        <div class="form-item">
          <label class="form-label">物流单号</label>
          <input v-model.trim="ship.trackingNo" class="field" placeholder="请输入退货物流单号" />
        </div>
        <button class="btn btn-primary btn-block" :disabled="submitting" @click="submitShipment">提交物流信息</button>
      </div>
    </div>
  </div>
  <div v-else class="page">
    <NavBar title="订单详情" />
    <EmptyState v-if="!loading" icon="🧾" text="订单不存在" to="/orders" btnText="我的订单" />
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { api } from '../api'
import NavBar from '../components/NavBar.vue'
import EmptyState from '../components/EmptyState.vue'
import { toast } from '../stores/ui'
import { AFTER_SALE_STATUS, AFTER_SALE_TYPE, ORDER_STATUS, formatTime, money, priceParts, specsText } from '../utils/format'

const route = useRoute()
const router = useRouter()
const orderId = route.params.orderId
const order = ref(null)
const loading = ref(false)
const submitting = ref(false)
const shipDialog = ref(false)
const ship = reactive({ logisticsCompany: '顺丰速运', trackingNo: '' })
const parts = priceParts

const PAY_STATUS = { INIT: '待支付', SUCCESS: '已支付', CLOSED: '已关闭', REFUNDED: '已退款' }

const st = computed(() => ORDER_STATUS[order.value?.status] || { text: order.value?.status, desc: '', color: '#999' })
const headBg = computed(() => `linear-gradient(135deg, ${st.value.color}, ${st.value.color}cc)`)
const asStatus = computed(() => AFTER_SALE_STATUS[order.value?.afterSale?.status] || { text: order.value?.afterSale?.status || '', color: '#999' })
const hasActiveAfterSale = computed(() => {
  const s = order.value?.afterSale?.status
  return !!s && s !== 'REJECTED'
})

async function load() {
  loading.value = true
  try {
    order.value = await api.orderDetail(orderId)
  } catch (e) {
    toast(e.message)
  } finally { loading.value = false }
}

async function confirmReceipt() {
  try {
    order.value = await api.confirmOrder(orderId)
    toast('已确认收货，交易完成')
  } catch (e) { toast(e.message) }
}
async function cancelTimeout() {
  try {
    await api.timeoutCancel(Number(orderId))
    toast('订单已取消，库存已释放')
    await load()
  } catch (e) { toast(e.message) }
}
function goApply(it) {
  router.push({ path: '/after-sale/apply', query: { orderId: order.value.orderId, orderItemId: it.itemId } })
}
async function submitShipment() {
  if (!ship.logisticsCompany || !ship.trackingNo) { toast('请填写物流公司和单号'); return }
  submitting.value = true
  try {
    await api.returnShipment(order.value.afterSale.afterSaleId, { logisticsCompany: ship.logisticsCompany, trackingNo: ship.trackingNo })
    toast('退货物流已提交')
    shipDialog.value = false
    await load()
  } catch (e) { toast(e.message) } finally { submitting.value = false }
}

onMounted(load)
</script>

<style scoped>
.order-detail { background: #f5f6f8; }
.status-head { padding: 22px 18px 20px; color: #fff; }
.st-name { font-size: 21px; font-weight: 700; }
.st-desc { font-size: 12px; opacity: 0.92; margin-top: 4px; }
.addr-card { display: flex; gap: 8px; align-items: flex-start; }
.pin { font-size: 18px; }
.addr1 { font-size: 14px; }
.addr2 { font-size: 12px; color: var(--text-2); margin-top: 2px; }
.item { display: flex; gap: 10px; padding: 12px 14px; border-bottom: 1px solid var(--line); align-items: flex-start; }
.i-img { width: 64px; height: 64px; border-radius: 8px; object-fit: cover; background: #ffe6df; flex: 0 0 64px; }
.i-title { font-size: 13px; }
.i-row { display: flex; justify-content: space-between; font-size: 12px; margin-top: 4px; color: var(--text-2); }
.i-row b { color: var(--text); }
.i-btn { flex: 0 0 auto; }
.amt-row { display: flex; justify-content: space-between; align-items: baseline; padding: 9px 14px; font-size: 13px; color: var(--text-2); }
.amt-row + .amt-row { border-top: 1px dashed var(--line); }
.blk-title { font-weight: 600; font-size: 14px; margin-bottom: 6px; }
.kv { display: flex; justify-content: space-between; gap: 10px; padding: 5px 0; font-size: 13px; }
.kv span { color: var(--muted); flex: 0 0 auto; }
.kv b { font-weight: 500; text-align: right; word-break: break-all; }
.mono { font-family: Menlo, Consolas, monospace; font-size: 12px; }
.as-tip { margin-top: 8px; padding-top: 8px; border-top: 1px dashed var(--line); }
.action-bar { position: fixed; bottom: 0; left: 50%; transform: translateX(-50%); width: 100%; max-width: 430px; height: 62px; background: #fff; border-top: 1px solid var(--line); display: flex; align-items: center; justify-content: flex-end; gap: 10px; padding: 0 12px; z-index: 50; }
.action-bar .btn { height: 38px; }
.action-bar .tip { padding-right: 4px; }
</style>
