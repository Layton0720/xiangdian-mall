<template>
  <div class="app-shell">
    <router-view v-slot="{ Component }">
      <component :is="Component" :key="$route.fullPath" />
    </router-view>
    <TabBar v-if="$route.meta.tab" />
    <transition name="toast-fade">
      <div v-if="ui.toast.show" class="toast">{{ ui.toast.text }}</div>
    </transition>
  </div>
</template>

<script setup>
import TabBar from './components/TabBar.vue'
import { ui } from './stores/ui'
</script>
