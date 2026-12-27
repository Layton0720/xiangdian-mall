<template>
  <div class="page seller-page">
    <NavBar title="卖家中心">
      <template #right><router-link to="/seller/publish" class="pub-link">＋ 发布商品</router-link></template>
    </NavBar>

    <div class="seller-head">
      <div class="sh-name">🏪 {{ user.nickname }} 的店铺</div>
      <div class="sh-stats">
        <div><b>{{ stats.onShelf }}</b><span>在售商品</span></div>
        <div><b>{{ stats.pendingAudit }}</b><span>待审核</span></div>
        <div><b>{{ stats.afterSaleTodo }}</b><span>待处理售后</span></div>
      </div>
    </div>

    <div class="main-tabs">
      <button :class="{ on: tab === 'product' }" @click="tab = 'product'">商品管理</button>
      <button :class="{ on: tab === 'afterSale' }" @click="tab = 'afterSale'">售后管理</button>
    </div>

    <!-- 商品管理 -->
    <template v-if="tab === 'product'">
      <div class="chips">
        <button v-for="f in productFilters" :key="f.value" class="chip" :class="{ on: pFilter === f.value }" @click="pFilter = f.value">{{ f.label }}</button>
      </div>
      <div v-if="filteredProducts.length">
        <div v-for="p in filteredProducts" :key="p.productId" class="card prod-item">
          <img :src="p.mainImage" class="p-img" alt="" />
          <div class="flex-1">
            <div class="p-title ellipsis-2">{{ p.title }}</div>
            <div class="small muted">¥{{ fenToYuan(p.price) }} · 库存 {{ p.totalStock }}</div>
            <div class="tags">
              <span class="tag" :class="pStatusCls(p.status)">{{ PRODUCT_STATUS[p.status] || p.status }}</span>
              <span class="tag gray">审核：{{ AUDIT_STATUS[p.auditStatus] || p.auditStatus }}</span>
            </div>
            <div v-if="p.status === 'PENDING_AUDIT'" class="p-actions">
              <button class="btn btn-sm btn-ghost" @click="openReject(p)">驳回</button>
              <button class="btn btn-sm btn-primary" @click="approve(p)">审核通过（模拟审核回调）</button>
            </div>
          </div>
        </div>
      </div>
      <EmptyState v-else-if="!loading" icon="📦" text="暂无商品" />
    </template>

    <!-- 售后管理 -->
    <template v-else>
      <div class="chips">
        <button v-for="f in afterSaleFilters" :key="f.value" class="chip" :class="{ on: aFilter === f.value }" @click="aFilter = f.value">{{ f.label }}</button>
      </div>
      <div v-if="filteredAfterSales.length">
        <div v-for="a in filteredAfterSales" :key="a.afterSaleId" class="card as-item" @click="openAfterSale(a)">
          <div class="as-top">
            <span class="small muted">售后单 #{{ a.afterSaleId }} · 订单 {{ a.orderNo }}</span>
            <span class="tag" :style="{ background: asColor(a.status) + '1a', color: asColor(a.status) }">{{ AFTER_SALE_STATUS[a.status]?.text || a.status }}</span>
          </div>
          <div class="as-reason">{{ AFTER_SALE_TYPE[a.type] || a.type }}：{{ a.reason }}</div>
          <div class="as-foot small muted">申请时间 {{ formatTime(a.applyTime) }} <span class="handle">处理 ›</span></div>
        </div>
      </div>
      <EmptyState v-else-if="!loading" icon="📮" text="暂无售后单" />
    </template>

    <!-- 审核驳回弹窗 -->
    <div v-if="rejectTarget" class="dialog-mask" @click.self="rejectTarget = null">
      <div class="dialog">
        <div class="sheet-head"><span>驳回商品「{{ rejectTarget.title }}」</span><button class="sheet-close" @click="rejectTarget = null">×</button></div>
        <label class="form-label">驳回原因</label>
        <textarea v-model.trim="rejectReason" class="field" rows="3"></textarea>
        <div class="dialog-btns">
          <button class="btn btn-ghost" @click="rejectTarget = null">取消</button>
          <button class="btn btn-primary" @click="doReject">确认驳回</button>
        </div>
      </div>
    </div>

    <!-- 售后详情弹窗 -->
    <div v-if="asDetail" class="dialog-mask" @click.self="asDetail = null">
      <div class="dialog as-dialog">
        <div class="sheet-head"><span>售后单 #{{ asDetail.afterSaleId }}</span><button class="sheet-close" @click="asDetail = null">×</button></div>
        <div class="kv"><span>订单</span><b>{{ asDetail.order?.orderNo }}（{{ ORDER_STATUS[asDetail.order?.status]?.text || asDetail.order?.status }}）</b></div>
        <div class="kv"><span>售后类型</span><b>{{ AFTER_SALE_TYPE[asDetail.type] || asDetail.type }}</b></div>
        <div class="kv"><span>申请原因</span><b>{{ asDetail.reason }}</b></div>
        <div class="kv"><span>当前状态</span><b :style="{ color: asColor(asDetail.status) }">{{ AFTER_SALE_STATUS[asDetail.status]?.text || asDetail.status }}</b></div>
        <div class="kv" v-if="asDetail.item"><span>商品</span><b>{{ asDetail.item.title }} × {{ asDetail.item.quantity }}（¥{{ fenToYuan(asDetail.item.amount) }}）</b></div>
        <div class="kv" v-if="asDetail.deadline"><span>售后截止</span><b>{{ formatTime(asDetail.deadline) }}</b></div>

        <template v-if="asDetail.status === 'APPLYING'">
          <div class="return-box">
            <div class="small muted" style="margin-bottom: 4px">同意退货后，买家按以下地址寄回商品：</div>
            <input v-model.trim="ret.receiver" class="field" placeholder="收货人" />
            <input v-model.trim="ret.phone" class="field" placeholder="联系电话" />
            <input v-model.trim="ret.detail" class="field" placeholder="退货地址" />
          </div>
          <button class="btn btn-primary btn-block" @click="doAgree">同意退货</button>
        </template>
        <template v-else-if="asDetail.status === 'WAIT_SELLER_RECEIVE'">
          <div class="dialog-btns">
            <button class="btn btn-ghost" @click="doRefund('REJECT')">验货不通过</button>
            <button class="btn btn-primary" @click="doRefund('PASS')">确认收货并退款</button>
          </div>
        </template>
        <div v-else class="small muted" style="margin-top: 10px">该售后单已处理完成，无需操作。</div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { api } from '../api'
import NavBar from '../components/NavBar.vue'
import EmptyState from '../components/EmptyState.vue'
import { useUserStore } from '../stores/user'
import { toast } from '../stores/ui'
import {
  AFTER_SALE_STATUS, AFTER_SALE_TYPE, AUDIT_STATUS, ORDER_STATUS, PRODUCT_STATUS,
  fenToYuan, formatTime
} from '../utils/format'

const user = useUserStore()
const tab = ref('product')
const loading = ref(false)
const products = ref([])
const afterSales = ref([])
const pFilter = ref('')
const aFilter = ref('')
const rejectTarget = ref(null)
const rejectReason = ref('商品信息不符合平台规范')
const asDetail = ref(null)
const ret = reactive({ receiver: user.nickname || '李老板', phone: user.phone || '13900000002', detail: '广东省广州市白云区机场路66号' })

const productFilters = [
  { label: '全部', value: '' }, { label: '在售', value: 'ON_SHELF' }, { label: '待审核', value: 'PENDING_AUDIT' },
  { label: '草稿', value: 'DRAFT' }, { label: '已下架', value: 'OFF_SHELF' }
]
const afterSaleFilters = [
  { label: '全部', value: '' }, { label: '待处理', value: 'APPLYING' }, { label: '待收货', value: 'WAIT_SELLER_RECEIVE' },
  { label: '已退款', value: 'REFUNDED' }, { label: '已驳回', value: 'REJECTED' }
]

const filteredProducts = computed(() => products.value.filter((p) => !pFilter.value || p.status === pFilter.value))
const filteredAfterSales = computed(() => afterSales.value.filter((a) => !aFilter.value || a.status === aFilter.value))
const stats = computed(() => ({
  onShelf: products.value.filter((p) => p.status === 'ON_SHELF').length,
  pendingAudit: products.value.filter((p) => p.status === 'PENDING_AUDIT').length,
  afterSaleTodo: afterSales.value.filter((a) => ['APPLYING', 'WAIT_SELLER_RECEIVE'].includes(a.status)).length
}))

function pStatusCls(s) {
  return { ON_SHELF: 'green', PENDING_AUDIT: 'orange', DRAFT: 'gray', OFF_SHELF: 'gray' }[s] || 'gray'
}
function asColor(s) { return (AFTER_SALE_STATUS[s] || {}).color || '#888' }

async function loadProducts() {
  try { products.value = (await api.sellerProducts({ page: 1, size: 50 })).records } catch (e) { toast(e.message) }
}
async function loadAfterSales() {
  try { afterSales.value = (await api.sellerAfterSales({ page: 1, size: 50 })).records } catch (e) { toast(e.message) }
}
async function reload() {
  loading.value = true
  await Promise.all([loadProducts(), loadAfterSales()])
  loading.value = false
}

function openReject(p) { rejectTarget.value = p; rejectReason.value = '商品信息不符合平台规范' }
async function doReject() {
  if (!rejectReason.value) { toast('请填写驳回原因'); return }
  try {
    await api.auditProduct(rejectTarget.value.productId, { auditStatus: 'REJECTED', reason: rejectReason.value })
    toast('已驳回，商品退回草稿')
    rejectTarget.value = null
    await reload()
  } catch (e) { toast(e.message) }
}
async function approve(p) {
  try {
    await api.auditProduct(p.productId, { auditStatus: 'APPROVED' })
    toast(`《${p.title}》审核通过，已上架`)
    await reload()
  } catch (e) { toast(e.message) }
}

async function openAfterSale(a) {
  try { asDetail.value = await api.sellerAfterSaleDetail(a.afterSaleId) } catch (e) { toast(e.message) }
}
async function doAgree() {
  if (!ret.receiver || !ret.phone || !ret.detail) { toast('请填写完整的退货地址'); return }
  try {
    await api.agreeReturn(asDetail.value.afterSaleId, { returnAddress: { receiver: ret.receiver, phone: ret.phone, detail: ret.detail } })
    toast('已同意退货，已通知买家寄回')
    asDetail.value = null
    await reload()
  } catch (e) { toast(e.message) }
}
async function doRefund(inspectResult) {
  try {
    const amount = asDetail.value.item ? asDetail.value.item.amount : undefined
    await api.confirmRefund(asDetail.value.afterSaleId, { inspectResult, refundAmount: inspectResult === 'PASS' ? amount : undefined })
    toast(inspectResult === 'PASS' ? '已确认收货并退款，库存已回增' : '已驳回售后申请')
    asDetail.value = null
    await reload()
  } catch (e) { toast(e.message) }
}

onMounted(reload)
</script>

<style scoped>
.seller-page { background: #f5f6f8; padding-bottom: 30px; }
.pub-link { color: var(--red); font-weight: 600; }
.seller-head { background: linear-gradient(135deg, #ff5b3c, #f0382b); color: #fff; padding: 18px 18px 20px; }
.sh-name { font-size: 16px; font-weight: 700; }
.sh-stats { display: flex; margin-top: 14px; text-align: center; }
.sh-stats div { flex: 1; }
.sh-stats b { font-size: 21px; display: block; }
.sh-stats span { font-size: 11px; opacity: 0.9; }
.main-tabs { display: flex; background: #fff; border-bottom: 1px solid var(--line); }
.main-tabs button { flex: 1; height: 42px; font-size: 14px; color: var(--text-2); position: relative; }
.main-tabs button.on { color: var(--red); font-weight: 700; }
.main-tabs button.on::after { content: ''; position: absolute; left: 50%; bottom: 4px; width: 24px; height: 3px; border-radius: 2px; background: var(--red); transform: translateX(-50%); }
.chips { display: flex; gap: 8px; padding: 10px 12px 2px; overflow-x: auto; }
.chip { flex: 0 0 auto; height: 26px; padding: 0 12px; border-radius: 13px; background: #fff; font-size: 12px; color: var(--text-2); }
.chip.on { background: var(--red-soft); color: var(--red); font-weight: 600; }
.prod-item { display: flex; gap: 10px; }
.p-img { width: 74px; height: 74px; border-radius: 8px; object-fit: cover; background: #ffe6df; flex: 0 0 74px; }
.p-title { font-size: 13px; }
.tags { display: flex; gap: 5px; margin-top: 4px; }
.p-actions { display: flex; gap: 8px; margin-top: 8px; }
.as-item { cursor: pointer; }
.as-top { display: flex; justify-content: space-between; align-items: center; }
.as-reason { font-size: 13px; margin: 6px 0 4px; }
.as-foot { display: flex; justify-content: space-between; }
.handle { color: var(--red); }
.dialog-btns { display: flex; gap: 10px; margin-top: 12px; }
.dialog-btns .btn { flex: 1; height: 38px; }
.as-dialog .kv { display: flex; justify-content: space-between; gap: 12px; font-size: 13px; padding: 5px 0; }
.as-dialog .kv span { color: var(--muted); flex: 0 0 auto; }
.as-dialog .kv b { font-weight: 500; text-align: right; word-break: break-all; }
.return-box { margin-top: 8px; padding-top: 8px; border-top: 1px dashed var(--line); display: flex; flex-direction: column; gap: 6px; }
</style>
