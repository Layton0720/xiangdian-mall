<template>
  <header class="navbar">
    <button class="nav-back" aria-label="返回" @click="goBack">
      <svg viewBox="0 0 24 24" width="22" height="22"><path d="M15 4l-8 8 8 8" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"/></svg>
    </button>
    <h1 class="nav-title">{{ title }}</h1>
    <div class="nav-right"><slot name="right" /></div>
  </header>
</template>

<script setup>
import { useRouter } from 'vue-router'
defineProps({ title: { type: String, default: '' } })
const router = useRouter()
function goBack() {
  if (window.history.length > 1) router.back()
  else router.replace('/')
}
</script>
