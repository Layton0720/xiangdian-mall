<template>
  <div class="page with-bar publish-page">
    <NavBar title="发布商品">
      <template #right><button class="demo-link" @click="fillDemo">填入示例</button></template>
    </NavBar>

    <div class="card">
      <div class="form-item">
        <label class="form-label">商品标题 <em>*</em></label>
        <input v-model.trim="form.title" class="field" maxlength="50" placeholder="如：加绒加厚连帽卫衣" />
      </div>
      <div class="form-item">
        <label class="form-label">商品分类 <em>*</em></label>
        <select v-model="form.categoryId" class="field">
          <option v-for="c in categories" :key="c.categoryId" :value="c.categoryId">{{ c.name }}</option>
        </select>
      </div>
      <div class="form-item">
        <label class="form-label">品牌</label>
        <select v-model="form.brandId" class="field">
          <option v-for="b in brands" :key="b.brandId" :value="b.brandId">{{ b.name }}</option>
        </select>
      </div>
    </div>

    <div class="card">
      <label class="form-label">商品主图 <em>*</em>（第一张为主图）</label>
      <div class="img-row">
        <div v-for="(u, i) in form.mainImages" :key="u + i" class="up-item">
          <img :src="u" alt="" />
          <span v-if="i === 0" class="main-tag">主图</span>
          <button class="up-del" @click="form.mainImages.splice(i, 1)">×</button>
        </div>
        <label class="up-item add">
          <span>{{ uploading ? '上传中…' : '＋ 上传图片' }}</span>
          <input type="file" accept="image/*" hidden @change="onUpload" />
        </label>
      </div>
      <div class="small muted" style="margin-top: 6px">上传接口：POST /files/images（multipart: file + bizType=PRODUCT）</div>
    </div>

    <div class="card">
      <label class="form-label">商品详情描述</label>
      <textarea v-model.trim="form.detail" class="field" rows="3" maxlength="200" placeholder="面料、卖点、尺码建议等"></textarea>
    </div>

    <div class="card">
      <div class="sku-title"><span class="form-label" style="margin: 0">规格与库存 <em>*</em></span><button class="add-sku" @click="addSku">＋ 添加规格</button></div>
      <div v-for="(s, i) in form.skus" :key="i" class="sku-row">
        <input v-model.trim="s.color" class="field" placeholder="颜色" />
        <input v-model.trim="s.size" class="field" placeholder="尺码" />
        <input v-model="s.price" class="field" type="number" min="0.01" step="0.01" placeholder="价格(元)" />
        <input v-model="s.stock" class="field" type="number" min="0" step="1" placeholder="库存" />
        <button v-if="form.skus.length > 1" class="sku-del" @click="form.skus.splice(i, 1)">×</button>
      </div>
      <div class="small muted" style="margin-top: 6px">价格按“元”填写，提交时转换为“分”</div>
    </div>

    <div class="card small muted">
      提交后商品状态变为「待审核」，审核通过后上架（PENDING_AUDIT → ON_SHELF）；审核驳回则退回草稿（DRAFT）并通知卖家。
    </div>

    <div class="submit-bar">
      <button class="btn btn-ghost" :disabled="submitting" @click="submit(false)">存为草稿</button>
      <button class="btn btn-primary flex-1" :disabled="submitting" @click="submit(true)">{{ submitting ? '提交中…' : '提交审核' }}</button>
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { api } from '../api'
import NavBar from '../components/NavBar.vue'
import { toast } from '../stores/ui'

const router = useRouter()
const categories = ref([])
const brands = [{ brandId: 1, name: '秋水伊人' }, { brandId: 2, name: '漫步者' }, { brandId: 3, name: '南极人' }]
const submitting = ref(false)
const uploading = ref(false)
const form = reactive({
  title: '',
  categoryId: 1,
  brandId: 3,
  mainImages: [],
  detail: '',
  skus: [{ color: '', size: '', price: '', stock: '' }]
})

function addSku() { form.skus.push({ color: '', size: '', price: '', stock: '' }) }

function fillDemo() {
  form.title = '加绒加厚连帽卫衣'
  form.categoryId = 1
  form.brandId = 3
  form.mainImages = ['/img/p6-main.jpg']
  form.detail = '加绒加厚面料，连帽抽绳设计，冬季保暖百搭'
  form.skus = [
    { color: '黑色', size: 'M', price: '129', stock: '30' },
    { color: '黑色', size: 'L', price: '129', stock: '20' },
    { color: '灰色', size: 'M', price: '129', stock: '15' }
  ]
}

async function onUpload(e) {
  const file = e.target.files[0]
  e.target.value = ''
  if (!file) return
  uploading.value = true
  try {
    const res = await api.uploadImage(file, 'PRODUCT')
    form.mainImages.push(res.url)
    toast('图片上传成功')
  } catch (err) { toast(err.message) } finally { uploading.value = false }
}

async function submit(publishNow) {
  if (!form.title) { toast('请填写商品标题'); return }
  if (!form.mainImages.length) { toast('请至少上传一张主图'); return }
  const skus = []
  for (const s of form.skus) {
    if (!s.color || !s.size) { toast('请填写完整规格（颜色、尺码）'); return }
    const price = Math.round(Number(s.price) * 100)
    const stock = Number(s.stock)
    if (!(price > 0)) { toast('规格价格必须大于 0'); return }
    if (!(stock >= 0)) { toast('规格库存不能为负数'); return }
    skus.push({ color: s.color, size: s.size, price, stock })
  }
  submitting.value = true
  try {
    await api.publishProduct({
      title: form.title,
      categoryId: form.categoryId,
      brandId: form.brandId,
      mainImages: form.mainImages,
      detail: form.detail,
      publishNow,
      skus
    })
    toast(publishNow ? '发布成功，已提交审核' : '已存为草稿')
    router.replace('/seller')
  } catch (e) { toast(e.message) } finally { submitting.value = false }
}

onMounted(async () => {
  try {
    const list = await api.categories()
    categories.value = list
    if (list.length) form.categoryId = list[0].categoryId
  } catch (e) { /* ignore */ }
})
</script>

<style scoped>
.publish-page { background: #f5f6f8; }
.demo-link { color: var(--red); font-size: 13px; font-weight: 600; }
.form-label em { color: var(--red); font-style: normal; }
.img-row { display: flex; flex-wrap: wrap; gap: 8px; }
.up-item { width: 78px; height: 78px; border-radius: 10px; position: relative; overflow: hidden; background: #f4f5f7; flex: 0 0 78px; }
.up-item img { width: 100%; height: 100%; object-fit: cover; }
.up-item.add { border: 1px dashed #cfd3d9; display: flex; align-items: center; justify-content: center; font-size: 11px; color: var(--muted); text-align: center; padding: 4px; }
.main-tag { position: absolute; left: 0; bottom: 0; background: var(--red); color: #fff; font-size: 10px; padding: 1px 5px; border-radius: 0 6px 0 0; }
.up-del { position: absolute; top: 0; right: 0; width: 18px; height: 18px; background: rgba(0, 0, 0, 0.5); color: #fff; font-size: 13px; line-height: 16px; }
.sku-title { display: flex; justify-content: space-between; align-items: center; margin-bottom: 8px; }
.add-sku { color: var(--red); font-size: 12px; font-weight: 600; }
.sku-row { display: flex; gap: 6px; margin-bottom: 8px; align-items: center; }
.sku-row .field { padding: 0 6px; font-size: 12px; min-width: 0; }
.sku-del { width: 20px; height: 20px; flex: 0 0 20px; color: var(--muted); font-size: 16px; }
.submit-bar { position: fixed; bottom: 0; left: 50%; transform: translateX(-50%); width: 100%; max-width: 430px; padding: 10px 14px; background: #fff; border-top: 1px solid var(--line); display: flex; gap: 10px; z-index: 50; }
.submit-bar .btn { height: 42px; }
</style>
