<template>
  <div class="page with-bar apply-page">
    <NavBar title="申请售后" />

    <div v-if="item" class="card goods">
      <img :src="item.mainImage" class="g-img" alt="" />
      <div class="flex-1">
        <div class="ellipsis-2" style="font-size: 13px">{{ item.title }}</div>
        <div class="small muted">{{ specsText(item.specs) }}</div>
        <div class="small" style="margin-top: 4px">{{ money(item.price) }} × {{ item.quantity }}</div>
      </div>
    </div>

    <div class="card">
      <label class="form-label">售后类型</label>
      <div class="type-row">
        <button class="type-item" :class="{ on: form.type === 'RETURN_REFUND' }" @click="form.type = 'RETURN_REFUND'">
          <b>退货退款</b><small>卖家同意后寄回商品</small>
        </button>
        <button class="type-item" :class="{ on: form.type === 'REFUND_ONLY' }" @click="form.type = 'REFUND_ONLY'">
          <b>仅退款</b><small>无需寄回商品</small>
        </button>
      </div>
    </div>

    <div class="card">
      <label class="form-label">申请原因</label>
      <textarea v-model.trim="form.reason" class="field" rows="4" maxlength="200" placeholder="请描述申请售后的问题，例如：尺码不合适 / 商品与描述不符"></textarea>
      <div class="quick-reasons">
        <button v-for="r in quickReasons" :key="r" class="chip" @click="form.reason = r">{{ r }}</button>
      </div>
    </div>

    <div class="card">
      <label class="form-label">凭证图片（选填，最多 3 张）</label>
      <div class="evi-row">
        <div v-for="(u, i) in form.evidenceImages" :key="u" class="evi">
          <img :src="u" alt="" @error="onEviErr" />
          <button class="evi-del" @click="form.evidenceImages.splice(i, 1)">×</button>
        </div>
        <label v-if="form.evidenceImages.length < 3" class="evi add">
          <span>＋</span>
          <input type="file" accept="image/*" hidden @change="onFile" />
        </label>
      </div>
      <div class="small muted" style="margin-top: 6px">上传调用 POST /files/images，返回地址后随申请一并提交</div>
    </div>

    <div class="card rules small muted">
      售后须知：订单完成后 15 天内可申请售后；退货退款需卖家同意后寄回商品并填写物流单号；确认收货后款项原路退回；超过期限的申请会被系统直接驳回（错误码 42201）。
    </div>

    <div v-if="rejectMsg" class="card reject-card">
      <b>❌ 申请被驳回</b>
      <div style="margin-top: 4px">{{ rejectMsg }}</div>
      <router-link :to="`/order/${orderId}`" class="btn btn-ghost btn-sm" style="margin-top: 10px">返回订单详情</router-link>
    </div>

    <div class="submit-bar">
      <button class="btn btn-primary btn-block" :disabled="submitting" @click="submit">{{ submitting ? '提交中…' : '提交申请' }}</button>
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { api } from '../api'
import NavBar from '../components/NavBar.vue'
import { toast } from '../stores/ui'
import { money, specsText } from '../utils/format'

const route = useRoute()
const router = useRouter()
const orderId = Number(route.query.orderId)
const orderItemId = Number(route.query.orderItemId)
const item = ref(null)
const submitting = ref(false)
const rejectMsg = ref('')
const form = reactive({ type: 'RETURN_REFUND', reason: '', evidenceImages: [] })
const quickReasons = ['尺码不合适', '商品与描述不符', '质量问题', '不想要了']

function onEviErr(e) { e.target.style.opacity = 0.2 }
async function onFile(e) {
  const file = e.target.files[0]
  e.target.value = ''
  if (!file) return
  try {
    const res = await api.uploadImage(file, 'AFTER_SALE')
    form.evidenceImages.push(res.url)
    toast('图片已上传')
  } catch (err) { toast(err.message) }
}

async function submit() {
  if (!form.reason) { toast('请填写申请原因'); return }
  submitting.value = true
  rejectMsg.value = ''
  try {
    await api.applyAfterSale({ orderId, orderItemId, type: form.type, reason: form.reason, evidenceImages: form.evidenceImages })
    toast('售后申请已提交，等待卖家处理')
    router.replace(`/order/${orderId}`)
  } catch (e) {
    if (e.code === 42201) {
      rejectMsg.value = (e.data && e.data.rejectReason) || e.message
    } else {
      toast(e.message)
    }
  } finally { submitting.value = false }
}

onMounted(async () => {
  try {
    const detail = await api.orderDetail(orderId)
    item.value = (detail.items || []).find((it) => it.itemId === orderItemId) || null
  } catch (e) { toast(e.message) }
})
</script>

<style scoped>
.apply-page { background: #f5f6f8; }
.goods { display: flex; gap: 10px; align-items: center; }
.g-img { width: 60px; height: 60px; border-radius: 8px; object-fit: cover; background: #ffe6df; }
.type-row { display: flex; gap: 10px; }
.type-item { flex: 1; border: 1px solid #e4e6ea; border-radius: 10px; padding: 10px 8px; text-align: left; background: #fafbfc; }
.type-item b { display: block; font-size: 14px; }
.type-item small { font-size: 11px; color: var(--muted); }
.type-item.on { border-color: var(--red); background: var(--red-soft); }
.type-item.on b { color: var(--red); }
.quick-reasons { display: flex; flex-wrap: wrap; gap: 8px; margin-top: 8px; }
.chip { height: 26px; padding: 0 11px; border-radius: 13px; background: #f4f5f7; font-size: 12px; color: var(--text-2); }
.evi-row { display: flex; gap: 8px; }
.evi { width: 70px; height: 70px; border-radius: 8px; overflow: hidden; position: relative; background: #f4f5f7; flex: 0 0 70px; }
.evi img { width: 100%; height: 100%; object-fit: cover; }
.evi.add { border: 1px dashed #cfd3d9; display: flex; align-items: center; justify-content: center; color: var(--muted); font-size: 24px; }
.evi-del { position: absolute; top: 0; right: 0; width: 18px; height: 18px; background: rgba(0, 0, 0, 0.5); color: #fff; font-size: 13px; line-height: 16px; }
.rules { line-height: 18px; }
.reject-card { background: #fff5f3; color: var(--red); font-size: 13px; }
.submit-bar { position: fixed; bottom: 0; left: 50%; transform: translateX(-50%); width: 100%; max-width: 430px; padding: 10px 14px; background: #fff; border-top: 1px solid var(--line); }
</style>
