<template>
  <div class="empty">
    <div class="ico">{{ icon }}</div>
    <div class="txt">{{ text }}</div>
    <router-link v-if="to" :to="to" class="btn btn-primary">{{ btnText }}</router-link>
  </div>
</template>

<script setup>
defineProps({
  icon: { type: String, default: '🛍️' },
  text: { type: String, default: '暂无数据' },
  to: { type: String, default: '' },
  btnText: { type: String, default: '去逛逛' }
})
</script>
