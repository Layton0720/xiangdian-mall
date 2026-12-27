<template>
  <div class="page with-bar checkout">
    <NavBar title="确认订单" />

    <div v-if="!addresses.length && loaded" class="card addr-empty">
      <div class="flex-1">还没有收货地址，请先添加</div>
      <router-link to="/address" class="btn btn-primary btn-sm">去新增地址</router-link>
    </div>

    <button v-else class="card addr" @click="showAddr = true">
      <span class="pin">📍</span>
      <div class="flex-1 addr-main">
        <div class="addr-line1"><b>{{ currentAddress?.receiver }}</b><span>{{ currentAddress?.phone }}</span><span v-if="currentAddress?.isDefault === 1" class="tag red">默认</span></div>
        <div class="addr-line2">{{ currentAddress?.province }}{{ currentAddress?.city }}{{ currentAddress?.district }}{{ currentAddress?.detail }}</div>
      </div>
      <span class="arrow">›</span>
    </button>

    <div v-if="previewError" class="card err-card">⚠️ {{ previewError }}</div>

    <div v-if="preview" class="card flush goods">
      <div class="g-head">
        <span>商品清单</span>
        <span class="small muted">共 {{ totalQty }} 件</span>
      </div>
      <div v-for="it in preview.items" :key="it.skuId" class="g-item">
        <div class="flex-1">
          <div class="g-title">{{ it.title }}</div>
          <div class="small muted">{{ specsText(it.specs) }}</div>
        </div>
        <div class="g-right">
          <div>{{ money(it.price) }} × {{ it.quantity }}</div>
          <div class="g-amt">{{ money(it.amount) }}</div>
        </div>
      </div>
    </div>

    <div class="card">
      <div class="row"><span class="muted">配送方式</span><span>快递配送 · 包邮</span></div>
      <div class="divider"></div>
      <div class="row"><span class="muted">订单备注</span><input v-model.trim="remark" class="remark" maxlength="50" placeholder="选填，可填写对商品的特殊要求" /></div>
    </div>

    <div v-if="preview" class="card">
      <div class="row"><span class="muted">商品金额</span><span>{{ money(preview.totalAmount) }}</span></div>
      <div class="row"><span class="muted">运费</span><span>¥0.00</span></div>
      <div class="divider"></div>
      <div class="row"><b>应付金额</b><span class="price"><span class="rmb">¥</span><span class="int">{{ parts(preview.payAmount).int }}</span><span class="dec">{{ parts(preview.payAmount).dec }}</span></span></div>
    </div>

    <div class="card tip-card small muted">提交订单后请在 30 分钟内完成支付，超时订单将自动取消并释放库存。重复提交同一请求（相同 Idempotency-Key）只会生成一笔订单。</div>

    <div class="submit-bar">
      <div class="total">应付：<span class="price"><span class="rmb">¥</span><span class="int">{{ parts(preview ? preview.payAmount : 0).int }}</span><span class="dec">{{ parts(preview ? preview.payAmount : 0).dec }}</span></span></div>
      <button class="btn btn-primary submit-btn" :disabled="submitting || !preview" @click="submit">{{ submitting ? '提交中…' : '提交订单' }}</button>
    </div>

    <!-- 选择地址 -->
    <div v-if="showAddr" class="sheet-mask" @click.self="showAddr = false">
      <div class="sheet">
        <div class="sheet-head"><span>选择收货地址</span><button class="sheet-close" @click="showAddr = false">×</button></div>
        <div v-for="a in addresses" :key="a.addressId" class="addr-opt" :class="{ on: a.addressId === addressId }" @click="pickAddress(a)">
          <div class="flex-1">
            <div class="addr-line1"><b>{{ a.receiver }}</b><span>{{ a.phone }}</span><span v-if="a.isDefault === 1" class="tag red">默认</span></div>
            <div class="addr-line2">{{ a.province }}{{ a.city }}{{ a.district }}{{ a.detail }}</div>
          </div>
          <span class="radio" :class="{ on: a.addressId === addressId }"></span>
        </div>
        <router-link to="/address" class="btn btn-ghost btn-block" style="margin-top: 10px">+ 新增收货地址</router-link>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { api } from '../api'
import NavBar from '../components/NavBar.vue'
import { useUserStore } from '../stores/user'
import { useCartStore } from '../stores/cart'
import { toast } from '../stores/ui'
import { money, priceParts, specsText } from '../utils/format'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const cartStore = useCartStore()

const cartItemIds = computed(() => String(route.query.ids || '').split(',').map(Number).filter(Boolean))
const addresses = ref([])
const addressId = ref(null)
const showAddr = ref(false)
const preview = ref(null)
const previewError = ref('')
const remark = ref('')
const submitting = ref(false)
const loaded = ref(false)
const parts = priceParts

const currentAddress = computed(() => addresses.value.find((a) => a.addressId === addressId.value) || null)
const totalQty = computed(() => (preview.value ? preview.value.items.reduce((s, it) => s + it.quantity, 0) : 0))

async function loadPreview() {
  previewError.value = ''
  preview.value = null
  if (!addressId.value || !cartItemIds.value.length) return
  try {
    preview.value = await api.orderPreview({ buyerId: userStore.userId, addressId: addressId.value, cartItemIds: cartItemIds.value })
  } catch (e) {
    previewError.value = e.message
  }
}
async function pickAddress(a) {
  addressId.value = a.addressId
  showAddr.value = false
  await loadPreview()
}
async function submit() {
  if (!currentAddress.value) { toast('请选择收货地址'); return }
  if (!preview.value) { toast(previewError.value || '结算信息未加载'); return }
  submitting.value = true
  try {
    // 幂等键：同一次结算的重复点击 / 超时重发携带同一个 Idempotency-Key
    const idemKey = `web-${userStore.userId}-${Date.now()}-${Math.random().toString(16).slice(2, 8)}`
    const vo = await api.createOrder({ buyerId: userStore.userId, addressId: addressId.value, cartItemIds: cartItemIds.value, remark: remark.value }, idemKey)
    cartStore.refresh()
    toast(`下单成功，订单号 ${vo.orderNo}`)
    router.replace(`/pay/${vo.orderId}`)
  } catch (e) {
    toast(e.message)
  } finally { submitting.value = false }
}

onMounted(async () => {
  try {
    addresses.value = await api.addresses()
    const def = addresses.value.find((a) => a.isDefault === 1) || addresses.value[0]
    if (def) addressId.value = def.addressId
    await loadPreview()
  } catch (e) {
    toast(e.message)
  } finally { loaded.value = true }
})
</script>

<style scoped>
.checkout { background: #f5f6f8; }
.addr { display: flex; align-items: center; gap: 10px; width: calc(100% - 24px); text-align: left; }
.pin { font-size: 20px; }
.addr-line1 { display: flex; align-items: center; gap: 8px; font-size: 14px; }
.addr-line2 { font-size: 12px; color: var(--text-2); margin-top: 3px; }
.arrow { font-size: 20px; color: var(--muted); }
.addr-empty { display: flex; align-items: center; justify-content: space-between; }
.err-card { background: #fff5f3; color: var(--red); font-size: 13px; }
.g-head { display: flex; justify-content: space-between; padding: 12px 14px 6px; font-weight: 600; font-size: 14px; }
.g-item { display: flex; gap: 10px; padding: 10px 14px; border-top: 1px solid var(--line); align-items: center; }
.g-title { font-size: 13px; }
.g-right { text-align: right; font-size: 12px; color: var(--text-2); }
.g-amt { color: var(--red); font-weight: 700; margin-top: 2px; }
.row { display: flex; align-items: center; justify-content: space-between; padding: 6px 0; font-size: 13px; }
.remark { border: none; text-align: right; flex: 1; margin-left: 12px; background: transparent; }
.tip-card { font-size: 12px; line-height: 19px; }
.submit-bar { position: fixed; bottom: 0; left: 50%; transform: translateX(-50%); width: 100%; max-width: 430px; height: 62px; background: #fff; border-top: 1px solid var(--line); display: flex; align-items: center; justify-content: space-between; padding: 0 12px 0 16px; z-index: 50; }
.total { font-size: 13px; }
.submit-btn { height: 40px; border-radius: 20px; padding: 0 26px; font-size: 15px; }
.addr-opt { display: flex; align-items: center; gap: 8px; padding: 10px 4px; border-bottom: 1px solid var(--line); }
.addr-opt.on .addr-line1 b { color: var(--red); }
.radio { width: 18px; height: 18px; border-radius: 50%; border: 1.5px solid #c9ced6; flex: 0 0 18px; }
.radio.on { border: 5px solid var(--red); }
</style>
