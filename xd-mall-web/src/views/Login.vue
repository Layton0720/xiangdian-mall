<template>
  <div class="login-page">
    <div class="login-top">
      <div class="logo-circle">饷</div>
      <h1>饷店</h1>
      <p>品牌特卖 · 正品保障 · 极速退款</p>
    </div>

    <div class="login-card">
      <div class="login-tabs">
        <button :class="{ on: mode === 'login' }" @click="mode = 'login'">登录</button>
        <button :class="{ on: mode === 'register' }" @click="mode = 'register'">注册</button>
      </div>

      <template v-if="mode === 'login'">
        <div class="form-item">
          <label class="form-label">手机号</label>
          <input v-model.trim="form.phone" class="field" type="tel" maxlength="11" placeholder="请输入手机号" />
        </div>
        <button class="btn btn-primary btn-block" :disabled="loading" @click="doLogin">登 录</button>
        <div class="demo-title">演示账号（点击自动填充）</div>
        <div class="demo-row">
          <button v-for="d in demoAccounts" :key="d.phone" class="demo-chip" @click="fillDemo(d)">
            <b>{{ d.name }}</b><span>{{ d.roleText }} · {{ d.phone }}</span>
          </button>
        </div>
        <p class="login-tip">演示系统不设密码，凭手机号即可登录</p>
      </template>

      <template v-else>
        <div class="form-item">
          <label class="form-label">手机号</label>
          <input v-model.trim="reg.phone" class="field" type="tel" maxlength="11" placeholder="请输入手机号" />
        </div>
        <div class="form-item">
          <label class="form-label">昵称</label>
          <input v-model.trim="reg.nickname" class="field" maxlength="20" placeholder="给自己起个昵称" />
        </div>
        <div class="form-item">
          <label class="form-label">注册身份</label>
          <div class="role-row">
            <button class="role-item" :class="{ on: reg.role === 'BUYER' }" @click="reg.role = 'BUYER'">我是买家</button>
            <button class="role-item" :class="{ on: reg.role === 'SELLER' }" @click="reg.role = 'SELLER'">我是卖家</button>
          </div>
        </div>
        <button class="btn btn-primary btn-block" :disabled="loading" @click="doRegister">注册并登录</button>
      </template>
    </div>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { api } from '../api'
import { useUserStore } from '../stores/user'
import { useCartStore } from '../stores/cart'
import { toast } from '../stores/ui'

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()
const cartStore = useCartStore()

const mode = ref('login')
const loading = ref(false)
const form = reactive({ phone: '13800000001' })
const reg = reactive({ phone: '', nickname: '', role: 'BUYER' })

const demoAccounts = [
  { name: '张女士', phone: '13800000001', roleText: '买家' },
  { name: '李老板', phone: '13900000002', roleText: '卖家' },
  { name: '王先生', phone: '13700000003', roleText: '买家' }
]

function fillDemo(d) { form.phone = d.phone }
function afterLogin(vo, phone) {
  userStore.setLogin(vo, phone)
  cartStore.refresh()
  toast(`欢迎回来，${vo.nickname}`)
  const redirect = route.query.redirect
  if (redirect) router.replace(String(redirect))
  else router.replace('/')
}
async function doLogin() {
  if (!/^1\d{10}$/.test(form.phone)) { toast('请输入 11 位手机号'); return }
  loading.value = true
  try {
    const vo = await api.login({ phone: form.phone })
    afterLogin(vo, form.phone)
  } catch (e) {
    toast(e.message)
  } finally { loading.value = false }
}
async function doRegister() {
  if (!/^1\d{10}$/.test(reg.phone)) { toast('请输入 11 位手机号'); return }
  if (!reg.nickname) { toast('请输入昵称'); return }
  loading.value = true
  try {
    const vo = await api.register({ phone: reg.phone, nickname: reg.nickname, role: reg.role })
    afterLogin(vo, reg.phone)
  } catch (e) {
    toast(e.message)
  } finally { loading.value = false }
}
</script>

<style scoped>
.login-page { min-height: 100vh; background: linear-gradient(180deg, #ff5a3c 0%, #f0382b 38%, #f5f6f8 38.1%); padding-bottom: 30px; }
.login-top { padding: 46px 24px 26px; color: #fff; }
.logo-circle { width: 56px; height: 56px; border-radius: 16px; background: #fff; color: var(--red); font-size: 30px; font-weight: 800; display: flex; align-items: center; justify-content: center; box-shadow: 0 6px 16px rgba(0, 0, 0, 0.12); }
.login-top h1 { margin: 12px 0 4px; font-size: 26px; letter-spacing: 2px; }
.login-top p { margin: 0; font-size: 13px; opacity: 0.92; }
.login-card { background: #fff; border-radius: 16px; margin: 0 16px; padding: 6px 18px 20px; box-shadow: 0 8px 24px rgba(30, 20, 20, 0.08); }
.login-tabs { display: flex; gap: 26px; margin-bottom: 8px; }
.login-tabs button { font-size: 17px; padding: 12px 0 10px; color: var(--muted); font-weight: 600; position: relative; }
.login-tabs button.on { color: var(--text); }
.login-tabs button.on::after { content: ''; position: absolute; left: 50%; bottom: 4px; width: 24px; height: 3px; border-radius: 2px; background: var(--red); transform: translateX(-50%); }
.login-card .btn-block { margin-top: 16px; }
.demo-title { margin-top: 18px; font-size: 12px; color: var(--muted); }
.demo-row { display: flex; flex-direction: column; gap: 8px; margin-top: 8px; }
.demo-chip { display: flex; align-items: center; justify-content: space-between; border: 1px dashed #ffc9be; background: #fff8f5; border-radius: 10px; padding: 9px 12px; text-align: left; }
.demo-chip b { font-size: 14px; color: var(--text); }
.demo-chip span { font-size: 12px; color: var(--red); }
.login-tip { text-align: center; color: var(--muted); font-size: 12px; margin: 14px 0 0; }
.role-row { display: flex; gap: 10px; }
.role-item { flex: 1; height: 38px; border-radius: 8px; border: 1px solid #e4e6ea; background: #fafbfc; color: var(--text-2); }
.role-item.on { border-color: var(--red); color: var(--red); background: var(--red-soft); font-weight: 600; }
</style>
