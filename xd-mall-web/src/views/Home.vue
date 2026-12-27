<template>
  <div class="page with-tab home">
    <header class="home-head">
      <div class="brand-row">
        <div class="brand">
          <span class="logo">饷</span>
          <div><b>饷店</b><em>品牌特卖 · 正品保障</em></div>
        </div>
        <router-link to="/notifications" class="msg-btn">🔔</router-link>
      </div>
      <router-link to="/search" class="search-box">
        <span class="ico">🔍</span>
        <span class="ph">搜索 连衣裙 / 蓝牙耳机 / 针织开衫</span>
        <span class="sbtn">搜索</span>
      </router-link>
      <div class="cats">
        <button v-for="(c, i) in categories" :key="c.categoryId" class="cat" @click="goCat(c)">
          <span class="cat-ico" :style="{ background: catBg[i % catBg.length] }">{{ emoji(c.name) }}</span>
          <span class="cat-name">{{ c.name }}</span>
        </button>
      </div>
    </header>

    <div class="banner">
      <div class="slides" :style="{ transform: `translateX(-${current * 100}%)` }">
        <div class="slide s1">
          <div class="sleft">
            <small>ESTÉE LAUDER · 雅诗兰黛</small>
            <h2>大牌盛宴</h2>
            <p>秋冬新款低至 3 折</p>
            <span class="bbtn">立即抢购</span>
          </div>
          <img class="simg" src="/img/p1-main.jpg" alt="" />
        </div>
        <div class="slide s2">
          <div class="sleft">
            <small>NEW ARRIVAL · 每周上新</small>
            <h2>新品首发</h2>
            <p>连衣裙 / 针织开衫 / 蓝牙耳机</p>
            <span class="bbtn">先逛为快</span>
          </div>
          <img class="simg" src="/img/p3-main.jpg" alt="" />
        </div>
        <div class="slide s3">
          <div class="sleft">
            <small>正品保障 · 极速退款</small>
            <h2>售后无忧</h2>
            <p>15 天售后期 · 退款原路退回</p>
            <span class="bbtn">放心购</span>
          </div>
          <img class="simg" src="/img/p2-main.jpg" alt="" />
        </div>
      </div>
      <div class="dots">
        <i v-for="i in 3" :key="i" :class="{ on: current === i - 1 }" @click="current = i - 1"></i>
      </div>
    </div>

    <div class="section-title">新品首发 <router-link to="/discover" class="more">更多 ›</router-link></div>
    <div class="new-row">
      <router-link v-for="p in newList" :key="p.productId" :to="`/product/${p.productId}`" class="new-card">
        <img :src="p.mainImage" :alt="p.title" />
        <div class="new-title ellipsis">{{ p.title }}</div>
        <div class="price"><span class="rmb">¥</span><span class="int">{{ parts(p.price).int }}</span><span class="dec">{{ parts(p.price).dec }}</span></div>
      </router-link>
    </div>

    <div class="section-title">为你推荐 <small>猜你喜欢</small></div>
    <div class="grid">
      <ProductCard v-for="p in list" :key="p.productId" :product="p" />
    </div>
    <div class="load-more">
      <button :disabled="loading" @click="loadMore">{{ finished ? '— 没有更多了 —' : (loading ? '加载中…' : '加载更多') }}</button>
    </div>
  </div>
</template>

<script setup>
import { onMounted, onUnmounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { api } from '../api'
import ProductCard from '../components/ProductCard.vue'
import { useCartStore } from '../stores/cart'
import { priceParts } from '../utils/format'

const router = useRouter()
const cartStore = useCartStore()

const current = ref(0)
let timer = null

const catBg = ['#fff0ea', '#eaf2ff', '#f1edff', '#e8f7f0', '#fff6e0']
const emojiMap = { 女装: '👗', 连衣裙: '👗', 数码: '🎧', 蓝牙耳机: '🎧', 针织衫: '🧶', 针织开衫: '🧶' }
function emoji(name) { return emojiMap[name] || '🛍️' }

const categories = ref([
  { categoryId: 1, name: '女装' }, { categoryId: 2, name: '连衣裙' }, { categoryId: 3, name: '数码' },
  { categoryId: 4, name: '蓝牙耳机' }, { categoryId: 5, name: '针织衫' }
])
const newList = ref([])
const list = ref([])
const page = ref(1)
const size = 6
const total = ref(0)
const loading = ref(false)
const finished = ref(false)

const parts = priceParts

function goCat(c) { router.push({ path: '/discover', query: { categoryId: c.categoryId } }) }

async function loadCategories() {
  try { categories.value = await api.categories() } catch (e) { /* 使用默认分类 */ }
}
async function loadNew() {
  try { newList.value = (await api.newArrivals({ page: 1, size: 4 })).records } catch (e) { /* ignore */ }
}
async function loadRecommend(reset = false) {
  if (loading.value) return
  loading.value = true
  try {
    if (reset) { page.value = 1; finished.value = false; list.value = [] }
    const res = await api.products({ page: page.value, size })
    list.value = reset ? res.records : list.value.concat(res.records)
    total.value = res.total
    if (list.value.length >= res.total) finished.value = true
  } catch (e) { finished.value = true } finally { loading.value = false }
}
function loadMore() {
  if (finished.value || loading.value) return
  page.value += 1
  loadRecommend()
}

onMounted(() => {
  timer = setInterval(() => { current.value = (current.value + 1) % 3 }, 3500)
  loadCategories(); loadNew(); loadRecommend(true); cartStore.refresh()
})
onUnmounted(() => clearInterval(timer))
</script>

<style scoped>
.home-head { background: linear-gradient(180deg, #ff5b3c 0%, #f0382b 100%); padding: 14px 14px 4px; color: #fff; }
.brand-row { display: flex; align-items: center; justify-content: space-between; }
.brand { display: flex; align-items: center; gap: 9px; }
.brand .logo { width: 34px; height: 34px; border-radius: 10px; background: #fff; color: var(--red); font-weight: 800; font-size: 19px; display: flex; align-items: center; justify-content: center; }
.brand b { font-size: 18px; letter-spacing: 1px; display: block; line-height: 20px; }
.brand em { font-style: normal; font-size: 11px; opacity: 0.9; }
.msg-btn { width: 34px; height: 34px; border-radius: 50%; background: rgba(255, 255, 255, 0.18); display: flex; align-items: center; justify-content: center; font-size: 16px; }
.search-box { margin-top: 12px; height: 38px; background: #fff; border-radius: 19px; display: flex; align-items: center; padding: 0 4px 0 14px; }
.search-box .ico { font-size: 14px; margin-right: 6px; }
.search-box .ph { flex: 1; color: #a0a4ab; font-size: 13px; }
.search-box .sbtn { height: 30px; padding: 0 16px; border-radius: 15px; background: linear-gradient(90deg, #ff6a3d, #f0382b); color: #fff; font-size: 13px; display: flex; align-items: center; font-weight: 600; }
.cats { display: flex; justify-content: space-between; padding: 14px 4px 12px; }
.cat { display: flex; flex-direction: column; align-items: center; gap: 5px; width: 64px; }
.cat-ico { width: 46px; height: 46px; border-radius: 50%; display: flex; align-items: center; justify-content: center; font-size: 22px; }
.cat-name { font-size: 12px; }

.banner { margin: 12px 12px 0; position: relative; border-radius: 14px; overflow: hidden; height: 152px; }
.slides { display: flex; height: 100%; transition: transform 0.45s ease; }
.slide { min-width: 100%; height: 100%; display: flex; align-items: center; justify-content: space-between; padding: 0 8px 0 20px; color: #fff; }
.s1 { background: linear-gradient(120deg, #ff5f3d 0%, #ff9a52 100%); }
.s2 { background: linear-gradient(120deg, #6d5dfc 0%, #a78bfa 100%); }
.s3 { background: linear-gradient(120deg, #12a878 0%, #5fd3a5 100%); }
.sleft small { font-size: 11px; letter-spacing: 1px; opacity: 0.9; }
.sleft h2 { margin: 4px 0 2px; font-size: 26px; letter-spacing: 2px; }
.sleft p { margin: 0 0 10px; font-size: 12px; opacity: 0.95; }
.bbtn { display: inline-block; background: #fff; color: var(--red); font-size: 12px; font-weight: 700; padding: 5px 14px; border-radius: 14px; }
.s2 .bbtn { color: #6d5dfc; }
.s3 .bbtn { color: #12a878; }
.simg { width: 104px; height: 104px; border-radius: 12px; object-fit: cover; box-shadow: 0 6px 14px rgba(0, 0, 0, 0.15); }
.dots { position: absolute; bottom: 8px; left: 50%; transform: translateX(-50%); display: flex; gap: 5px; }
.dots i { width: 6px; height: 6px; border-radius: 3px; background: rgba(255, 255, 255, 0.5); }
.dots i.on { width: 14px; background: #fff; }

.more { font-size: 12px; color: var(--muted); }
.new-row { display: flex; gap: 10px; padding: 2px 12px 4px; overflow-x: auto; }
.new-card { flex: 0 0 104px; background: #fff; border-radius: 10px; overflow: hidden; padding-bottom: 8px; }
.new-card img { width: 104px; height: 104px; object-fit: cover; background: linear-gradient(135deg, #ffe6df, #ffd3c4); }
.new-title { font-size: 12px; padding: 6px 8px 2px; color: var(--text); }
.new-card .price { padding: 0 8px; }
.new-card .price .int { font-size: 15px; }

.grid { display: grid; grid-template-columns: 1fr 1fr; gap: 10px; padding: 2px 12px; }
.load-more { text-align: center; padding: 16px 0 6px; color: var(--muted); font-size: 12px; }
</style>
