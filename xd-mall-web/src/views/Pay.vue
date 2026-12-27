<template>
  <div class="page pay-page">
    <NavBar title="收银台" />

    <template v-if="order">
      <div class="pay-head">
        <div class="pay-label">待支付金额</div>
        <div class="pay-amount"><span class="rmb">¥</span><span class="int">{{ pp.int }}</span><span class="dec">{{ pp.dec }}</span></div>
        <div class="pay-no">订单号：{{ order.orderNo }}</div>
        <div v-if="order.status === 'WAIT_PAY'" class="countdown">支付剩余时间 <b>{{ countdownText }}</b></div>
        <div v-else class="countdown">订单状态：{{ statusText }}</div>
      </div>

      <div v-if="order.status === 'WAIT_PAY'" class="card pay-card">
        <div class="pay-way">
          <span class="wx">💬</span>
          <div class="flex-1"><b>微信支付</b><div class="small muted">演示环境：模拟微信统一下单与支付回调</div></div>
          <span class="tag green">推荐</span>
        </div>

        <template v-if="!prepay">
          <button class="btn btn-primary btn-block" :disabled="loading" @click="doPrepay">{{ loading ? '正在创建支付单…' : `确认支付 ${money(order.payAmount)}` }}</button>
        </template>

        <template v-else>
          <div class="prepay-box">
            <div class="prepay-title">预支付参数（POST /payments/wechat/prepay）</div>
            <div class="kv"><span>prepayId</span><b>{{ prepay.prepayId }}</b></div>
            <div class="kv"><span>package</span><b>{{ prepay['package'] }}</b></div>
            <div class="kv"><span>timeStamp</span><b>{{ prepay.timeStamp }}</b></div>
            <div class="kv"><span>nonceStr</span><b>{{ prepay.nonceStr }}</b></div>
            <div class="kv"><span>signType</span><b>{{ prepay.signType }}</b></div>
            <div class="kv"><span>paySign</span><b class="sig">{{ prepay.paySign }}</b></div>
          </div>
          <div class="sign-tip small muted">支付回调验签：X-Wx-Sign = MD5(回调原文 + "&amp;key=密钥") 大写，验签失败返回 40100</div>
          <button class="btn btn-primary btn-block" :disabled="paying" @click="mockPay">{{ paying ? '支付回调处理中…' : '模拟支付成功（发送回调）' }}</button>
        </template>
      </div>

      <div v-if="order.status === 'WAIT_PAY' && expired" class="card expire-card">
        <div class="small">订单已超过支付截止时间，可演示“超时取消订单”：释放锁定库存 / 关闭支付单 / 恢复购物车 / 推送通知</div>
        <button class="btn btn-ghost red btn-sm" style="margin-top: 8px" @click="doTimeoutCancel">超时取消订单</button>
      </div>

      <div class="pay-links">
        <router-link :to="`/order/${orderId}`">查看订单详情</router-link>
        <router-link to="/">回首页</router-link>
      </div>
    </template>

    <EmptyState v-else-if="!loading" icon="🧾" text="订单不存在" to="/orders" btnText="我的订单" />
  </div>
</template>

<script setup>
import { computed, onMounted, onUnmounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import md5 from 'blueimp-md5'
import { api } from '../api'
import NavBar from '../components/NavBar.vue'
import EmptyState from '../components/EmptyState.vue'
import { toast } from '../stores/ui'
import { ORDER_STATUS, fenToYuan, money, priceParts } from '../utils/format'

const route = useRoute()
const router = useRouter()
const orderId = route.params.orderId
const order = ref(null)
const prepay = ref(null)
const loading = ref(false)
const paying = ref(false)
const now = ref(Date.now())
let timer = null

const NOTIFY_KEY = 'xd_mall_wechat_notify_key_2026'
const pp = computed(() => priceParts(order.value ? order.value.payAmount : 0))
const statusText = computed(() => (order.value ? (ORDER_STATUS[order.value.status] || {}).text || order.value.status : ''))
const remainMs = computed(() => {
  if (!order.value || !order.value.payDeadline) return 0
  return new Date(order.value.payDeadline).getTime() - now.value
})
const expired = computed(() => remainMs.value <= 0)
const countdownText = computed(() => {
  if (remainMs.value <= 0) return '00:00（已超时）'
  const s = Math.floor(remainMs.value / 1000)
  return `${String(Math.floor(s / 60)).padStart(2, '0')}:${String(s % 60).padStart(2, '0')}`
})

async function load() {
  loading.value = true
  try {
    order.value = await api.orderDetail(orderId)
  } catch (e) {
    toast(e.message)
  } finally { loading.value = false }
}

async function doPrepay() {
  loading.value = true
  try {
    prepay.value = await api.prepay(Number(orderId))
    toast('预支付创建成功，请完成支付')
  } catch (e) {
    toast(e.message)
    if (e.code === 42204) load()
  } finally { loading.value = false }
}

function pad(n) { return String(n).padStart(2, '0') }
function nowText(d) {
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}T${pad(d.getHours())}:${pad(d.getMinutes())}:${pad(d.getSeconds())}`
}

async function mockPay() {
  paying.value = true
  try {
    const body = {
      outTradeNo: order.value.orderNo,
      transactionId: '42000025' + Date.now(),
      tradeState: 'SUCCESS',
      amount: order.value.payAmount,
      callbackTime: nowText(new Date())
    }
    const raw = JSON.stringify(body)
    const sign = md5(raw + '&key=' + NOTIFY_KEY).toUpperCase()
    const res = await api.notifyPay(raw, sign)
    if (res && res.code === 'SUCCESS') {
      toast('支付成功')
      router.replace(`/order/${orderId}`)
    } else {
      toast((res && res.message) || '支付回调失败')
    }
  } catch (e) {
    toast(e.message)
  } finally { paying.value = false }
}

async function doTimeoutCancel() {
  try {
    await api.timeoutCancel(Number(orderId))
    toast('订单已取消，库存已释放')
    await load()
  } catch (e) {
    toast(e.message)
  }
}

onMounted(() => {
  timer = setInterval(() => { now.value = Date.now() }, 1000)
  load()
})
onUnmounted(() => clearInterval(timer))
</script>

<style scoped>
.pay-page { background: #f5f6f8; }
.pay-head { background: linear-gradient(180deg, #ff5b3c, #f0382b); color: #fff; text-align: center; padding: 26px 16px 22px; }
.pay-label { font-size: 13px; opacity: 0.92; }
.pay-amount { margin: 6px 0 4px; font-weight: 700; font-family: "DIN Alternate", "Helvetica Neue", Arial, sans-serif; }
.pay-amount .rmb { font-size: 18px; }
.pay-amount .int { font-size: 44px; }
.pay-amount .dec { font-size: 18px; }
.pay-no { font-size: 12px; opacity: 0.9; }
.countdown { margin-top: 8px; font-size: 12px; background: rgba(0, 0, 0, 0.14); display: inline-block; padding: 3px 12px; border-radius: 12px; }
.pay-way { display: flex; align-items: center; gap: 10px; padding-bottom: 12px; border-bottom: 1px solid var(--line); margin-bottom: 12px; }
.wx { width: 36px; height: 36px; border-radius: 10px; background: #e8f7ef; display: flex; align-items: center; justify-content: center; font-size: 19px; }
.prepay-box { background: #fafbfc; border: 1px dashed #e1e4e8; border-radius: 10px; padding: 10px 12px; margin-bottom: 8px; }
.prepay-title { font-size: 12px; color: var(--text-2); font-weight: 600; margin-bottom: 6px; }
.kv { display: flex; font-size: 12px; padding: 2px 0; gap: 8px; }
.kv span { width: 74px; color: var(--muted); flex: 0 0 74px; }
.kv b { font-weight: 500; word-break: break-all; font-family: Menlo, Consolas, monospace; font-size: 11px; }
.kv b.sig { color: var(--red); }
.sign-tip { margin: 4px 0 12px; line-height: 17px; }
.expire-card { font-size: 13px; }
.pay-links { display: flex; justify-content: center; gap: 30px; margin-top: 18px; font-size: 13px; color: var(--text-2); }
</style>
