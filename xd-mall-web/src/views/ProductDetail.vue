<template>
  <div class="page with-bar pd" v-if="detail">
    <div class="gallery">
      <img :src="images[imgIdx]" class="gimg" :alt="detail.title" @error="onErr" />
      <button class="gback" @click="goBack">‹</button>
      <div v-if="images.length > 1" class="gdots"><i v-for="(u, i) in images" :key="i" :class="{ on: i === imgIdx }" @click="imgIdx = i"></i></div>
    </div>

    <div class="card price-card">
      <div class="row1">
        <span class="price"><span class="rmb">¥</span><span class="int">{{ pp.int }}</span><span class="dec">{{ pp.dec }}</span></span>
        <span class="tag red">正品保障</span>
        <span class="tag orange">极速退款</span>
      </div>
      <h2 class="dtitle">{{ detail.title }}</h2>
      <div class="sub muted small">库存 {{ detail.totalStock }} 件 · 支持 15 天售后 · 下单后 30 分钟内支付</div>
    </div>

    <button class="card sku-entry" @click="openSku('cart')">
      <span class="muted">已选</span>
      <b class="flex-1 ellipsis">{{ selectedText || '请选择 颜色 尺码' }}</b>
      <span class="muted">共 {{ detail.skus.length }} 个规格</span>
      <span class="arrow">›</span>
    </button>

    <div class="card detail-card">
      <div class="dcap">— 商品详情 —</div>
      <p class="ddesc">{{ detail.detail }}</p>
      <img v-for="(u, i) in detail.detailImages" :key="i" :src="u" class="dimg" :alt="`详情图${i + 1}`" />
      <ul class="params">
        <li><span>商品编号</span><b>XD-{{ String(detail.productId).padStart(4, '0') }}</b></li>
        <li><span>所属分类</span><b>{{ categoryName }}</b></li>
        <li><span>规格数量</span><b>{{ detail.skus.length }} 个</b></li>
        <li><span>服务</span><b>正品保障 · 极速退款 · 15 天售后</b></li>
      </ul>
    </div>

    <div class="buybar">
      <router-link to="/" class="bb-item">
        <svg viewBox="0 0 24 24" width="21" height="21" fill="none" stroke="currentColor" stroke-width="1.8"><path d="M3 10.5 12 3l9 7.5V21h-6v-6h-6v6H3z" /></svg>
        <small>首页</small>
      </router-link>
      <router-link to="/cart" class="bb-item">
        <span class="bb-ico">
          <svg viewBox="0 0 24 24" width="21" height="21" fill="none" stroke="currentColor" stroke-width="1.8"><path d="M3 4h2l2.4 11h11.2L21 7H6.2" /><circle cx="9" cy="19" r="1.4" /><circle cx="17" cy="19" r="1.4" /></svg>
          <i v-if="cartStore.count" class="bb-badge">{{ cartStore.count }}</i>
        </span>
        <small>购物车</small>
      </router-link>
      <button class="bb-btn orange" @click="openSku('cart')">加入购物车</button>
      <button class="bb-btn red" @click="openSku('buy')">立即购买</button>
    </div>

    <div v-if="sheetShow" class="sheet-mask" @click.self="sheetShow = false">
      <div class="sheet">
        <div class="sku-head">
          <img :src="detail.mainImage" class="sku-thumb" alt="" />
          <div class="flex-1">
            <div class="price"><span class="rmb">¥</span><span class="int">{{ curPP.int }}</span><span class="dec">{{ curPP.dec }}</span></div>
            <div class="small" :style="{ color: stockColor }">{{ stockText }}</div>
            <div class="small muted">已选：{{ selectedText || '请选择规格' }}</div>
          </div>
          <button class="sheet-close" @click="sheetShow = false">×</button>
        </div>

        <div v-for="g in groups" :key="g.name" class="sku-group">
          <div class="sku-label">{{ g.name }}</div>
          <div class="sku-opts">
            <button v-for="opt in g.options" :key="opt" class="sku-opt"
              :class="{ on: selected[g.key] === opt, disabled: optState(g.key, opt) === 'disabled', soldout: optState(g.key, opt) === 'soldout' }"
              @click="choose(g.key, opt)">
              {{ opt }}<small v-if="optState(g.key, opt) === 'soldout'">缺货</small>
            </button>
          </div>
        </div>

        <div class="qty-row">
          <span>购买数量</span>
          <div class="stepper">
            <button :disabled="qty <= 1" @click="qty--">−</button>
            <span>{{ qty }}</span>
            <button :disabled="qty >= maxQty" @click="qty++">+</button>
          </div>
        </div>
        <button class="btn btn-primary btn-block" :disabled="!curSku || curSku.availableStock <= 0 || submitting" @click="confirmSku">
          {{ !curSku ? '请选择规格' : (curSku.availableStock <= 0 ? '该规格已售罄' : (action === 'buy' ? '立即购买' : '加入购物车')) }}
        </button>
      </div>
    </div>
  </div>
  <div v-else class="page">
    <NavBar title="商品详情" />
    <EmptyState icon="🛍️" text="商品不存在或已下架" to="/" btnText="回到首页" />
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { api } from '../api'
import NavBar from '../components/NavBar.vue'
import EmptyState from '../components/EmptyState.vue'
import { useCartStore } from '../stores/cart'
import { toast } from '../stores/ui'
import { priceParts, specsText } from '../utils/format'

const route = useRoute()
const router = useRouter()
const cartStore = useCartStore()

const detail = ref(null)
const imgIdx = ref(0)
const categoryName = ref('女装 / 女装')
const sheetShow = ref(false)
const action = ref('cart')
const qty = ref(1)
const submitting = ref(false)
const selected = reactive({ color: '', size: '' })

const images = computed(() => {
  if (!detail.value) return []
  const arr = detail.value.mainImages && detail.value.mainImages.length ? detail.value.mainImages : [detail.value.mainImage]
  return arr
})
const pp = computed(() => priceParts(detail.value ? detail.value.price : 0))

const groups = computed(() => {
  if (!detail.value) return []
  const colors = [...new Set(detail.value.skus.map((s) => s.color))]
  const sizes = [...new Set(detail.value.skus.map((s) => s.size))]
  return [
    { key: 'color', name: '颜色', options: colors },
    { key: 'size', name: '尺码', options: sizes }
  ]
})

const curSku = computed(() => {
  if (!detail.value || !selected.color || !selected.size) return null
  return detail.value.skus.find((s) => s.color === selected.color && s.size === selected.size) || null
})
const curPP = computed(() => priceParts(curSku.value ? curSku.value.price : detail.value.price))
const selectedText = computed(() => {
  const parts = []
  if (selected.color) parts.push(`颜色 ${selected.color}`)
  if (selected.size) parts.push(`尺码 ${selected.size}`)
  return parts.join(' · ')
})
const stockText = computed(() => {
  if (!curSku.value) return '请选择颜色和尺码'
  return curSku.value.availableStock > 0 ? `库存 ${curSku.value.availableStock} 件` : '该规格已售罄'
})
const stockColor = computed(() => (!curSku.value || curSku.value.availableStock > 0 ? '#22a06b' : '#f0382b'))
const maxQty = computed(() => {
  if (!curSku.value) return 1
  return Math.max(1, curSku.value.availableStock)
})

// 某个选项是否可选：没有对应 SKU 则 disabled；有 SKU 但都无库存则 soldout（置灰但可点，提示售罄）
function optState(key, opt) {
  if (!detail.value) return 'disabled'
  const other = key === 'color' ? 'size' : 'color'
  const otherVal = selected[other]
  const hits = detail.value.skus.filter((s) => s[key] === opt && (!otherVal || s[other] === otherVal))
  if (hits.length === 0) return 'disabled'
  return hits.every((s) => s.availableStock <= 0) ? 'soldout' : 'normal'
}
function choose(key, opt) {
  if (optState(key, opt) === 'disabled') return
  selected[key] = opt
  qty.value = 1
}

function openSku(act) {
  action.value = act
  if (!selected.color || !selected.size) {
    const first = detail.value.skus.find((s) => s.availableStock > 0) || detail.value.skus[0]
    selected.color = first.color
    selected.size = first.size
  }
  sheetShow.value = true
}

async function confirmSku() {
  if (!curSku.value) { toast('请选择规格'); return }
  if (curSku.value.availableStock <= 0) { toast('该规格已售罄'); return }
  submitting.value = true
  try {
    const vo = await api.addCartItem({ skuId: curSku.value.skuId, quantity: qty.value })
    cartStore.refresh()
    sheetShow.value = false
    if (action.value === 'buy') {
      router.push(`/checkout?ids=${vo.cartItemId}`)
    } else {
      toast('已加入购物车')
    }
  } catch (e) {
    toast(e.message)
  } finally { submitting.value = false }
}

function onErr(e) { e.target.style.visibility = 'hidden' }
function goBack() { if (window.history.length > 1) router.back(); else router.replace('/') }

onMounted(async () => {
  try {
    detail.value = await api.productDetail(route.params.id)
    cartStore.refresh()
  } catch (e) {
    detail.value = null
    toast(e.message)
  }
})
</script>

<style scoped>
.pd { background: #f5f6f8; }
.gallery { position: relative; height: 390px; background: linear-gradient(135deg, #ffe6df, #ffd3c4); }
.gimg { width: 100%; height: 100%; object-fit: cover; }
.gback { position: absolute; left: 10px; top: 10px; width: 34px; height: 34px; border-radius: 50%; background: rgba(0, 0, 0, 0.35); color: #fff; font-size: 24px; line-height: 30px; }
.gdots { position: absolute; bottom: 12px; left: 50%; transform: translateX(-50%); display: flex; gap: 6px; }
.gdots i { width: 6px; height: 6px; border-radius: 3px; background: rgba(255, 255, 255, 0.55); }
.gdots i.on { width: 16px; background: #fff; }
.price-card { margin-top: -14px; position: relative; }
.row1 { display: flex; align-items: center; gap: 6px; }
.row1 .price .int { font-size: 26px; }
.dtitle { margin: 8px 0 4px; font-size: 16px; line-height: 22px; }
.sku-entry { display: flex; align-items: center; gap: 8px; width: calc(100% - 24px); text-align: left; font-size: 13px; }
.sku-entry .arrow { font-size: 18px; color: var(--muted); }
.detail-card { padding-bottom: 18px; }
.dcap { text-align: center; color: var(--muted); font-size: 12px; margin-bottom: 10px; }
.ddesc { margin: 0 0 10px; color: var(--text-2); font-size: 13px; }
.dimg { width: 100%; border-radius: 10px; margin-bottom: 10px; background: #f6f1ee; min-height: 120px; }
.params { margin-top: 12px; border-top: 1px dashed var(--line); padding-top: 8px; }
.params li { display: flex; justify-content: space-between; font-size: 12px; padding: 5px 0; }
.params span { color: var(--muted); }
.params b { font-weight: 500; color: var(--text-2); }
.buybar { position: fixed; bottom: 0; left: 50%; transform: translateX(-50%); width: 100%; max-width: 430px; height: 64px; background: #fff; border-top: 1px solid var(--line); display: flex; align-items: center; padding: 0 10px; gap: 8px; z-index: 50; }
.bb-item { width: 46px; display: flex; flex-direction: column; align-items: center; color: var(--text-2); font-size: 10px; gap: 1px; }
.bb-ico { position: relative; display: flex; }
.bb-badge { position: absolute; top: -6px; right: -10px; min-width: 15px; height: 15px; border-radius: 8px; background: var(--red); color: #fff; font-size: 10px; line-height: 15px; text-align: center; padding: 0 3px; font-style: normal; }
.bb-btn { flex: 1; height: 40px; border-radius: 20px; color: #fff; font-weight: 700; font-size: 14px; }
.bb-btn.orange { background: linear-gradient(90deg, #ffa14d, #ff7a3d); }
.bb-btn.red { background: linear-gradient(90deg, #ff5b3d, var(--red)); }
.sku-head { display: flex; gap: 10px; align-items: flex-start; }
.sku-thumb { width: 78px; height: 78px; border-radius: 10px; object-fit: cover; background: #ffe6df; }
.sku-head .price .int { font-size: 22px; }
.sku-group { margin-top: 14px; }
.sku-label { font-size: 13px; font-weight: 600; margin-bottom: 8px; }
.sku-opts { display: flex; flex-wrap: wrap; gap: 8px; }
.sku-opt { min-width: 70px; height: 34px; padding: 0 14px; border-radius: 17px; background: #f4f5f7; color: var(--text); font-size: 13px; }
.sku-opt.on { background: var(--red-soft); color: var(--red); box-shadow: inset 0 0 0 1px var(--red); font-weight: 600; }
.sku-opt.soldout { color: #b6b9be; text-decoration: line-through; }
.sku-opt small { font-size: 10px; color: #c3c6cb; margin-left: 4px; text-decoration: none; }
.sku-opt.disabled { opacity: 0.35; }
.qty-row { display: flex; align-items: center; justify-content: space-between; margin: 18px 0 16px; font-size: 13px; }
.stepper { display: flex; align-items: center; border: 1px solid #e4e6ea; border-radius: 8px; overflow: hidden; }
.stepper button { width: 34px; height: 32px; font-size: 18px; color: var(--text); background: #fafbfc; }
.stepper button[disabled] { color: #ccc; }
.stepper span { min-width: 40px; text-align: center; font-weight: 600; }
</style>
