<template>
  <div class="page with-tab discover">
    <div class="top">
      <div class="top-row">
        <h1>一起逛</h1>
        <router-link to="/search" class="sicon">🔍</router-link>
      </div>
      <div class="chips">
        <button class="chip" :class="{ on: categoryId === null }" @click="changeCat(null)">全部</button>
        <button v-for="c in categories" :key="c.categoryId" class="chip" :class="{ on: categoryId === c.categoryId }" @click="changeCat(c.categoryId)">{{ c.name }}</button>
      </div>
    </div>

    <div class="sort-row">
      <button :class="{ on: sort === '' }" @click="changeSort('')">综合推荐</button>
      <button :class="{ on: sort === 'price_asc' }" @click="changeSort('price_asc')">价格 ↑</button>
      <button :class="{ on: sort === 'price_desc' }" @click="changeSort('price_desc')">价格 ↓</button>
      <span class="count">共 {{ total }} 件</span>
    </div>

    <div v-if="list.length" class="grid">
      <ProductCard v-for="p in list" :key="p.productId" :product="p" />
    </div>
    <EmptyState v-else-if="!loading" icon="📦" text="该分类下暂时没有商品" />

    <div v-if="list.length" class="load-more">
      <button :disabled="loading" @click="loadMore">{{ finished ? '— 没有更多了 —' : (loading ? '加载中…' : '加载更多') }}</button>
    </div>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import { api } from '../api'
import ProductCard from '../components/ProductCard.vue'
import EmptyState from '../components/EmptyState.vue'

const route = useRoute()
const categories = ref([])
const categoryId = ref(null)
const sort = ref('')
const list = ref([])
const page = ref(1)
const size = 6
const total = ref(0)
const loading = ref(false)
const finished = ref(false)

async function load(reset = false) {
  if (loading.value) return
  loading.value = true
  try {
    if (reset) { page.value = 1; list.value = []; finished.value = false }
    const res = await api.products({ categoryId: categoryId.value ?? undefined, sort: sort.value, page: page.value, size })
    list.value = reset ? res.records : list.value.concat(res.records)
    total.value = res.total
    if (list.value.length >= res.total) finished.value = true
  } catch (e) { finished.value = true } finally { loading.value = false }
}
function loadMore() {
  if (finished.value || loading.value) return
  page.value += 1
  load()
}
function changeCat(id) { categoryId.value = id; load(true) }
function changeSort(s) { sort.value = s; load(true) }

onMounted(async () => {
  try { categories.value = await api.categories() } catch (e) { /* ignore */ }
  const q = Number(route.query.categoryId)
  if (q) categoryId.value = q
  load(true)
})
</script>

<style scoped>
.top { position: sticky; top: 0; z-index: 30; background: #fff; padding: 12px 14px 8px; border-bottom: 1px solid var(--line); }
.top-row { display: flex; align-items: center; justify-content: space-between; }
.top-row h1 { margin: 0; font-size: 19px; }
.sicon { width: 32px; height: 32px; border-radius: 50%; background: #f4f5f7; display: flex; align-items: center; justify-content: center; }
.chips { display: flex; gap: 8px; margin-top: 10px; overflow-x: auto; padding-bottom: 2px; }
.chip { flex: 0 0 auto; height: 28px; padding: 0 13px; border-radius: 14px; background: #f3f4f6; color: var(--text-2); font-size: 12px; }
.chip.on { background: var(--red-soft); color: var(--red); font-weight: 600; }
.sort-row { display: flex; align-items: center; gap: 16px; padding: 10px 14px 4px; font-size: 12px; color: var(--text-2); }
.sort-row button.on { color: var(--red); font-weight: 700; }
.sort-row .count { margin-left: auto; color: var(--muted); }
.grid { display: grid; grid-template-columns: 1fr 1fr; gap: 10px; padding: 8px 12px 0; }
.load-more { text-align: center; padding: 16px 0 6px; color: var(--muted); font-size: 12px; }
</style>
