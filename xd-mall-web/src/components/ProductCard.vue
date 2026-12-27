<template>
  <router-link :to="`/product/${product.productId}`" class="pcard">
    <div class="pimg-wrap">
      <img :src="product.mainImage" :alt="product.title" class="pimg" loading="lazy" @error="onErr" />
    </div>
    <div class="pinfo">
      <div class="ptitle ellipsis-2">{{ product.title }}</div>
      <div class="pbottom">
        <span class="price"><span class="rmb">¥</span><span class="int">{{ parts.int }}</span><span class="dec">{{ parts.dec }}</span></span>
        <span class="tag red">正品</span>
      </div>
    </div>
  </router-link>
</template>

<script setup>
import { computed, ref } from 'vue'
import { priceParts } from '../utils/format'

const props = defineProps({ product: { type: Object, required: true } })
const parts = computed(() => priceParts(props.product.price))
const failed = ref(false)
function onErr(e) { failed.value = true; e.target.style.display = 'none' }
</script>

<style scoped>
.pcard { display: block; background: #fff; border-radius: 12px; overflow: hidden; box-shadow: 0 2px 8px rgba(20, 30, 50, 0.04); }
.pimg-wrap { width: 100%; aspect-ratio: 1 / 1; background: linear-gradient(135deg, #ffe6df 0%, #ffd3c4 100%); position: relative; }
.pimg { width: 100%; height: 100%; object-fit: cover; }
.pinfo { padding: 8px 9px 10px; }
.ptitle { font-size: 13px; line-height: 18px; height: 36px; color: var(--text); }
.pbottom { display: flex; align-items: baseline; justify-content: space-between; margin-top: 6px; }
.price .int { font-size: 18px; }
</style>
