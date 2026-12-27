<template>
  <div class="page search-page">
    <div class="s-head">
      <button class="s-back" @click="goBack">‹</button>
      <div class="s-input">
        <span>🔍</span>
        <input ref="inputRef" v-model.trim="keyword" placeholder="搜索商品" @keyup.enter="doSearch()" />
      </div>
      <button class="s-go" @click="doSearch()">搜索</button>
    </div>

    <template v-if="!searched">
      <div class="block">
        <div class="block-title">热门搜索</div>
        <div class="words">
          <button v-for="w in hotWords" :key="w" class="word" @click="pickWord(w)">{{ w }}</button>
        </div>
      </div>
      <div v-if="history.length" class="block">
        <div class="block-title">搜索历史 <button class="clear" @click="clearHistory">清空</button></div>
        <div class="words">
          <button v-for="w in history" :key="w" class="word" @click="pickWord(w)">{{ w }}</button>
        </div>
      </div>
      <div class="search-deco">
        <img src="/img/p2-main.jpg" alt="" />
      </div>
    </template>

    <template v-else>
      <div class="sort-row">
        <button :class="{ on: sort === '' }" @click="changeSort('')">综合</button>
        <button :class="{ on: sort === 'price_asc' }" @click="changeSort('price_asc')">价格 ↑</button>
        <button :class="{ on: sort === 'price_desc' }" @click="changeSort('price_desc')">价格 ↓</button>
        <span class="count">找到 {{ total }} 件</span>
      </div>
      <div v-if="list.length" class="grid">
        <ProductCard v-for="p in list" :key="p.productId" :product="p" />
      </div>
      <EmptyState v-else-if="!loading" icon="🔍" text="没有找到相关商品，换个关键词试试" />
    </template>
  </div>
</template>

<script setup>
import { nextTick, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { api } from '../api'
import ProductCard from '../components/ProductCard.vue'
import EmptyState from '../components/EmptyState.vue'

const router = useRouter()
const route = useRoute()
const inputRef = ref(null)
const keyword = ref('')
const searched = ref(false)
const sort = ref('')
const list = ref([])
const total = ref(0)
const loading = ref(false)
const hotWords = ['连衣裙', '蓝牙耳机', '针织开衫', '冰丝防晒衣', '卫衣']
const HISTORY_KEY = 'xd_search_history'
const history = ref(JSON.parse(localStorage.getItem(HISTORY_KEY) || '[]'))

function goBack() { if (window.history.length > 1) router.back(); else router.replace('/') }
function saveHistory(k) {
  history.value = [k, ...history.value.filter((x) => x !== k)].slice(0, 8)
  localStorage.setItem(HISTORY_KEY, JSON.stringify(history.value))
}
function clearHistory() { history.value = []; localStorage.removeItem(HISTORY_KEY) }
function pickWord(w) { keyword.value = w; doSearch() }
async function doSearch() {
  if (!keyword.value) return
  searched.value = true
  saveHistory(keyword.value)
  await load()
}
async function load() {
  loading.value = true
  try {
    const res = await api.products({ keyword: keyword.value, sort: sort.value, page: 1, size: 20 })
    list.value = res.records
    total.value = res.total
  } catch (e) { list.value = []; total.value = 0 } finally { loading.value = false }
}
function changeSort(s) { sort.value = s; load() }

onMounted(() => {
  if (route.query.keyword) { keyword.value = String(route.query.keyword); doSearch() } else nextTick(() => inputRef.value && inputRef.value.focus())
})
</script>

<style scoped>
.search-page { background: #f5f6f8; }
.s-head { display: flex; align-items: center; gap: 6px; padding: 10px 10px 8px; background: #fff; position: sticky; top: 0; z-index: 30; }
.s-back { width: 30px; height: 36px; font-size: 26px; color: var(--text); line-height: 1; }
.s-input { flex: 1; height: 36px; border-radius: 18px; background: #f3f4f6; display: flex; align-items: center; padding: 0 12px; gap: 6px; }
.s-input span { font-size: 13px; }
.s-input input { flex: 1; border: none; background: transparent; height: 34px; }
.s-go { color: var(--red); font-weight: 600; padding: 0 4px; }
.block { padding: 16px 14px 4px; }
.block-title { display: flex; align-items: center; justify-content: space-between; font-size: 13px; color: var(--text-2); font-weight: 600; margin-bottom: 10px; }
.clear { font-size: 12px; color: var(--muted); font-weight: 400; }
.words { display: flex; flex-wrap: wrap; gap: 8px; }
.word { height: 30px; padding: 0 14px; border-radius: 15px; background: #fff; font-size: 12px; color: var(--text); box-shadow: 0 1px 3px rgba(0, 0, 0, 0.04); }
.search-deco { margin: 26px auto 0; width: 190px; opacity: 0.92; }
.search-deco img { width: 190px; height: 190px; object-fit: cover; border-radius: 22px; box-shadow: 0 10px 24px rgba(0, 0, 0, 0.1); }
.sort-row { display: flex; align-items: center; gap: 16px; padding: 10px 14px 4px; font-size: 12px; color: var(--text-2); }
.sort-row button.on { color: var(--red); font-weight: 700; }
.sort-row .count { margin-left: auto; color: var(--muted); }
.grid { display: grid; grid-template-columns: 1fr 1fr; gap: 10px; padding: 8px 12px 0; }
</style>
