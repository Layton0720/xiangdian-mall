<template>
  <div class="page with-tab cart-page">
    <div class="cart-head">
      <h1>购物车<span v-if="totalCount">（{{ totalCount }}）</span></h1>
      <span class="small muted">满 0 元包邮</span>
    </div>

    <template v-if="items.length">
      <div v-for="it in items" :key="it.cartItemId" class="card flush cart-item">
        <button class="check" :class="{ on: it.selected }" @click="toggleSelect(it)"><i></i></button>
        <router-link :to="`/product/${it.productId}`" class="cimg-wrap"><img :src="it.mainImage" class="cimg" alt="" /></router-link>
        <div class="cinfo">
          <div class="ctitle ellipsis-2">{{ it.title }}</div>
          <div class="specs">{{ specsText(it.specs) }}</div>
          <div class="crow">
            <span class="price"><span class="rmb">¥</span><span class="int">{{ parts(it.price).int }}</span><span class="dec">{{ parts(it.price).dec }}</span></span>
            <div class="stepper">
              <button :disabled="it.quantity <= 1" @click="changeQty(it, -1)">−</button>
              <span>{{ it.quantity }}</span>
              <button :disabled="it.quantity >= it.availableStock" @click="changeQty(it, 1)">+</button>
            </div>
          </div>
          <div class="cstock small" :class="{ warn: it.availableStock <= 3 }">{{ it.availableStock > 0 ? `库存 ${it.availableStock} 件` : '已售罄' }}</div>
        </div>
        <button class="del" aria-label="删除" @click="removeItem(it)">🗑</button>
      </div>
    </template>
    <EmptyState v-else-if="!loading" icon="🛒" text="购物车还是空的，去挑点好东西吧" to="/" btnText="去逛逛" />

    <div v-if="items.length" class="cart-bar">
      <button class="check" :class="{ on: allChecked }" @click="toggleAll"><i></i></button>
      <span class="all-label" @click="toggleAll">全选</span>
      <div class="total">
        <span class="small muted">合计：</span>
        <span class="price"><span class="rmb">¥</span><span class="int">{{ parts(selectedAmount).int }}</span><span class="dec">{{ parts(selectedAmount).dec }}</span></span>
      </div>
      <button class="btn btn-primary settle" :disabled="!selectedIds.length" @click="goCheckout">去结算({{ selectedCount }})</button>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { api } from '../api'
import EmptyState from '../components/EmptyState.vue'
import { useCartStore } from '../stores/cart'
import { toast } from '../stores/ui'
import { priceParts, specsText } from '../utils/format'

const router = useRouter()
const cartStore = useCartStore()
const items = ref([])
const loading = ref(false)
const parts = priceParts

async function load() {
  loading.value = true
  try {
    const data = await api.cart()
    items.value = (data.items || []).map((it) => ({ ...it, selected: !!it.selected }))
    cartStore.count = items.value.reduce((s, it) => s + it.quantity, 0)
  } catch (e) {
    toast(e.message)
  } finally { loading.value = false }
}

const totalCount = computed(() => items.value.reduce((s, it) => s + it.quantity, 0))
const selectedItems = computed(() => items.value.filter((it) => it.selected))
const selectedIds = computed(() => selectedItems.value.map((it) => it.cartItemId))
const selectedCount = computed(() => selectedItems.value.reduce((s, it) => s + it.quantity, 0))
const selectedAmount = computed(() => selectedItems.value.reduce((s, it) => s + it.price * it.quantity, 0))
const allChecked = computed(() => items.value.length > 0 && items.value.every((it) => it.selected))

async function toggleSelect(it) {
  it.selected = !it.selected
  try { await api.updateCartItem(it.cartItemId, { selected: it.selected }) } catch (e) { /* 仅前端选中态，忽略 */ }
}
async function toggleAll() {
  const target = !allChecked.value
  for (const it of items.value) {
    if (it.selected !== target) {
      it.selected = target
      try { await api.updateCartItem(it.cartItemId, { selected: target }) } catch (e) { /* ignore */ }
    }
  }
}
async function changeQty(it, delta) {
  const next = it.quantity + delta
  if (next < 1) return
  if (next > it.availableStock) { toast(`库存仅剩 ${it.availableStock} 件`); return }
  try {
    await api.updateCartItem(it.cartItemId, { quantity: next })
    await load()
  } catch (e) { toast(e.message) }
}
async function removeItem(it) {
  try {
    await api.deleteCartItem(it.cartItemId)
    toast('已删除')
    await load()
  } catch (e) { toast(e.message) }
}
function goCheckout() {
  if (!selectedIds.value.length) { toast('请先选择要结算的商品'); return }
  router.push(`/checkout?ids=${selectedIds.value.join(',')}`)
}

onMounted(load)
</script>

<style scoped>
.cart-page { background: #f5f6f8; }
.cart-head { display: flex; align-items: baseline; justify-content: space-between; padding: 16px 14px 4px; }
.cart-head h1 { margin: 0; font-size: 19px; }
.cart-item { display: flex; align-items: center; gap: 9px; padding: 12px 12px 10px; position: relative; }
.check { width: 20px; height: 20px; border-radius: 50%; border: 1.5px solid #c9ced6; display: flex; align-items: center; justify-content: center; flex: 0 0 20px; background: #fff; }
.check.on { background: var(--red); border-color: var(--red); }
.check.on i { width: 8px; height: 5px; border-left: 2px solid #fff; border-bottom: 2px solid #fff; transform: rotate(-45deg) translate(1px, -1px); }
.cimg-wrap { flex: 0 0 84px; }
.cimg { width: 84px; height: 84px; border-radius: 10px; object-fit: cover; background: linear-gradient(135deg, #ffe6df, #ffd3c4); }
.cinfo { flex: 1; min-width: 0; }
.ctitle { font-size: 13px; line-height: 18px; }
.specs { font-size: 11px; color: var(--muted); margin-top: 2px; }
.crow { display: flex; align-items: center; justify-content: space-between; margin-top: 6px; }
.crow .price .int { font-size: 17px; }
.cstock { margin-top: 2px; color: var(--muted); }
.cstock.warn { color: var(--red); }
.del { position: absolute; right: 6px; top: 8px; font-size: 13px; opacity: 0.55; padding: 4px; }
.stepper { display: flex; align-items: center; border: 1px solid #e4e6ea; border-radius: 7px; overflow: hidden; }
.stepper button { width: 26px; height: 26px; background: #fafbfc; font-size: 16px; }
.stepper button[disabled] { color: #ccc; }
.stepper span { min-width: 30px; text-align: center; font-size: 13px; font-weight: 600; }
.cart-bar { position: fixed; bottom: 56px; left: 50%; transform: translateX(-50%); width: 100%; max-width: 430px; height: 56px; background: #fff; border-top: 1px solid var(--line); display: flex; align-items: center; padding: 0 12px; gap: 8px; z-index: 55; }
.all-label { font-size: 13px; color: var(--text-2); }
.total { flex: 1; text-align: right; }
.total .price .int { font-size: 20px; }
.settle { height: 38px; border-radius: 19px; padding: 0 18px; font-size: 14px; }
</style>
