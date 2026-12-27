<template>
  <div class="page with-tab notice-page">
    <div class="n-head">
      <div>
        <h1>消息通知</h1>
        <div class="small muted">未读 {{ unreadCount }} 条</div>
      </div>
      <div class="n-actions">
        <button class="n-btn" :class="{ on: unreadOnly }" @click="toggleUnread">只看未读</button>
        <button class="n-btn" @click="readAll">全部已读</button>
      </div>
    </div>

    <div v-if="list.length" class="n-list">
      <div v-for="n in list" :key="n.notificationId" class="card n-item" :class="{ unread: !n.read }" @click="markRead(n)">
        <div class="n-ico" :style="{ background: (iconOf(n.type).color || '#888') + '1a', color: iconOf(n.type).color }">{{ iconOf(n.type).icon }}</div>
        <div class="flex-1">
          <div class="n-top"><b>{{ n.title }}</b><span class="small muted">{{ formatTime(n.createdAt) }}</span></div>
          <div class="n-content">{{ n.content }}</div>
          <div class="n-foot"><span class="tag gray">{{ n.type }}</span><span v-if="!n.read" class="dot">未读</span><span v-else class="small muted">已读</span></div>
        </div>
      </div>
    </div>
    <EmptyState v-else-if="!loading" icon="🔔" text="暂时没有消息" />

    <div v-if="!finished && list.length" class="load-more"><button @click="loadMore" :disabled="loading">{{ loading ? '加载中…' : '加载更多' }}</button></div>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { api } from '../api'
import EmptyState from '../components/EmptyState.vue'
import { toast } from '../stores/ui'
import { NOTICE_TYPES, formatTime } from '../utils/format'

const list = ref([])
const page = ref(1)
const size = 10
const total = ref(0)
const unreadCount = ref(0)
const unreadOnly = ref(false)
const loading = ref(false)
const finished = ref(false)

function iconOf(type) { return NOTICE_TYPES[type] || { icon: '🔔', color: '#8a9099' } }

async function load(reset = false) {
  if (loading.value) return
  loading.value = true
  try {
    if (reset) { page.value = 1; list.value = []; finished.value = false }
    const res = await api.notifications({ unreadOnly: unreadOnly.value ? true : undefined, page: page.value, size })
    list.value = reset ? res.list : list.value.concat(res.list)
    total.value = res.total
    unreadCount.value = res.unreadCount
    if (list.value.length >= res.total) finished.value = true
  } catch (e) { toast(e.message) } finally { loading.value = false }
}
function loadMore() {
  if (finished.value) return
  page.value += 1
  load()
}
function toggleUnread() { unreadOnly.value = !unreadOnly.value; load(true) }
async function markRead(n) {
  if (n.read) return
  try {
    await api.readNotification(n.notificationId)
    n.read = true
    unreadCount.value = Math.max(0, unreadCount.value - 1)
  } catch (e) { toast(e.message) }
}
async function readAll() {
  const unread = list.value.filter((n) => !n.read)
  if (!unread.length) { toast('没有未读消息'); return }
  try {
    for (const n of unread) await api.readNotification(n.notificationId)
    toast('已全部标记为已读')
    load(true)
  } catch (e) { toast(e.message) }
}

onMounted(() => load(true))
</script>

<style scoped>
.notice-page { background: #f5f6f8; }
.n-head { display: flex; align-items: flex-end; justify-content: space-between; padding: 16px 14px 4px; }
.n-head h1 { margin: 0; font-size: 19px; }
.n-actions { display: flex; gap: 8px; }
.n-btn { height: 28px; padding: 0 12px; border-radius: 14px; background: #fff; font-size: 12px; color: var(--text-2); box-shadow: 0 1px 3px rgba(0, 0, 0, 0.05); }
.n-btn.on { background: var(--red-soft); color: var(--red); font-weight: 600; }
.n-item { display: flex; gap: 11px; align-items: flex-start; position: relative; }
.n-item.unread::before { content: ''; position: absolute; left: 5px; top: 16px; width: 6px; height: 6px; border-radius: 50%; background: var(--red); }
.n-ico { width: 40px; height: 40px; border-radius: 12px; display: flex; align-items: center; justify-content: center; font-size: 20px; flex: 0 0 40px; }
.n-top { display: flex; justify-content: space-between; align-items: baseline; }
.n-top b { font-size: 14px; }
.n-content { font-size: 13px; color: var(--text-2); margin: 3px 0 6px; }
.n-foot { display: flex; gap: 8px; align-items: center; }
.n-foot .tag { font-family: Menlo, Consolas, monospace; font-size: 10px; }
.dot { font-size: 11px; color: var(--red); }
.load-more { text-align: center; padding: 8px 0; color: var(--muted); font-size: 12px; }
</style>
