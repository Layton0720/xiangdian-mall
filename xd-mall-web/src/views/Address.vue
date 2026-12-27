<template>
  <div class="page address-page with-bar">
    <NavBar title="收货地址" />

    <div v-if="list.length">
      <div v-for="a in list" :key="a.addressId" class="card addr-item">
        <div class="a-top"><b>{{ a.receiver }}</b><span>{{ a.phone }}</span><span v-if="a.isDefault === 1" class="tag red">默认地址</span></div>
        <div class="a-detail">{{ a.province }}{{ a.city }}{{ a.district }}{{ a.detail }}</div>
      </div>
    </div>
    <EmptyState v-else-if="!loading" icon="📍" text="还没有收货地址" />

    <div class="add-bar">
      <button class="btn btn-primary btn-block" @click="showAdd = true">+ 新增收货地址</button>
    </div>

    <div v-if="showAdd" class="sheet-mask" @click.self="showAdd = false">
      <div class="sheet">
        <div class="sheet-head"><span>新增收货地址</span><button class="sheet-close" @click="showAdd = false">×</button></div>
        <div class="form-item"><label class="form-label">收货人</label><input v-model.trim="form.receiver" class="field" placeholder="请输入收货人姓名" /></div>
        <div class="form-item"><label class="form-label">手机号</label><input v-model.trim="form.phone" class="field" maxlength="11" placeholder="请输入手机号" /></div>
        <div class="form-item">
          <label class="form-label">所在地区</label>
          <div class="region-row">
            <input v-model.trim="form.province" class="field" placeholder="省" />
            <input v-model.trim="form.city" class="field" placeholder="市" />
            <input v-model.trim="form.district" class="field" placeholder="区/县" />
          </div>
        </div>
        <div class="form-item"><label class="form-label">详细地址</label><input v-model.trim="form.detail" class="field" placeholder="街道、门牌号等" /></div>
        <div class="form-item flex" style="justify-content: space-between">
          <span>设为默认地址</span>
          <button class="switch" :class="{ on: form.isDefault === 1 }" @click="form.isDefault = form.isDefault === 1 ? 0 : 1"><i></i></button>
        </div>
        <button class="btn btn-primary btn-block" :disabled="submitting" @click="submit">保存地址</button>
      </div>
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { api } from '../api'
import NavBar from '../components/NavBar.vue'
import EmptyState from '../components/EmptyState.vue'
import { toast } from '../stores/ui'

const list = ref([])
const loading = ref(false)
const showAdd = ref(false)
const submitting = ref(false)
const form = reactive({ receiver: '', phone: '', province: '河南省', city: '开封市', district: '', detail: '', isDefault: 0 })

async function load() {
  loading.value = true
  try { list.value = await api.addresses() } catch (e) { toast(e.message) } finally { loading.value = false }
}
async function submit() {
  if (!form.receiver) { toast('请填写收货人'); return }
  if (!/^1\d{10}$/.test(form.phone)) { toast('请填写正确的手机号'); return }
  if (!form.province || !form.city || !form.district || !form.detail) { toast('请填写完整的收货地址'); return }
  submitting.value = true
  try {
    await api.addAddress({ ...form })
    toast('地址已保存')
    showAdd.value = false
    Object.assign(form, { receiver: '', phone: '', province: '河南省', city: '开封市', district: '', detail: '', isDefault: 0 })
    await load()
  } catch (e) { toast(e.message) } finally { submitting.value = false }
}

onMounted(load)
</script>

<style scoped>
.address-page { background: #f5f6f8; }
.addr-item { }
.a-top { display: flex; align-items: center; gap: 8px; font-size: 15px; }
.a-detail { margin-top: 6px; font-size: 13px; color: var(--text-2); }
.add-bar { position: fixed; bottom: 0; left: 50%; transform: translateX(-50%); width: 100%; max-width: 430px; padding: 10px 14px; background: #fff; border-top: 1px solid var(--line); }
.region-row { display: flex; gap: 6px; }
.switch { width: 44px; height: 24px; border-radius: 12px; background: #d9dce1; position: relative; transition: background 0.2s; }
.switch i { position: absolute; top: 2px; left: 2px; width: 20px; height: 20px; border-radius: 50%; background: #fff; transition: left 0.2s; }
.switch.on { background: var(--red); }
.switch.on i { left: 22px; }
</style>
