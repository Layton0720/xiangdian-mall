import { createRouter, createWebHistory } from 'vue-router'
import { useUserStore } from '../stores/user'

const routes = [
  { path: '/login', component: () => import('../views/Login.vue'), meta: { title: '登录' } },
  { path: '/', component: () => import('../views/Home.vue'), meta: { title: '首页', tab: true } },
  { path: '/discover', component: () => import('../views/Discover.vue'), meta: { title: '一起逛', tab: true } },
  { path: '/search', component: () => import('../views/Search.vue'), meta: { title: '搜索' } },
  { path: '/product/:id', component: () => import('../views/ProductDetail.vue'), meta: { title: '商品详情' } },
  { path: '/cart', component: () => import('../views/Cart.vue'), meta: { title: '购物车', tab: true, requiresAuth: true } },
  { path: '/checkout', component: () => import('../views/Checkout.vue'), meta: { title: '确认订单', requiresAuth: true } },
  { path: '/pay/:orderId', component: () => import('../views/Pay.vue'), meta: { title: '收银台', requiresAuth: true } },
  { path: '/orders', component: () => import('../views/Orders.vue'), meta: { title: '我的订单', requiresAuth: true } },
  { path: '/order/:orderId', component: () => import('../views/OrderDetail.vue'), meta: { title: '订单详情', requiresAuth: true } },
  { path: '/address', component: () => import('../views/Address.vue'), meta: { title: '收货地址', requiresAuth: true } },
  { path: '/notifications', component: () => import('../views/Notifications.vue'), meta: { title: '消息通知', tab: true, requiresAuth: true } },
  { path: '/after-sale/apply', component: () => import('../views/ApplyAfterSale.vue'), meta: { title: '申请售后', requiresAuth: true } },
  { path: '/mine', component: () => import('../views/Mine.vue'), meta: { title: '我的', tab: true } },
  { path: '/seller', component: () => import('../views/SellerCenter.vue'), meta: { title: '卖家中心', requiresAuth: true, seller: true } },
  { path: '/seller/publish', component: () => import('../views/SellerPublish.vue'), meta: { title: '发布商品', requiresAuth: true, seller: true } },
  { path: '/:pathMatch(.*)*', redirect: '/' }
]

const router = createRouter({
  history: createWebHistory(),
  routes,
  scrollBehavior: () => ({ top: 0 })
})

// 登录守卫：需要登录的页面未登录时跳到登录页；卖家页面校验卖家角色
router.beforeEach((to) => {
  const user = useUserStore()
  if (to.meta.requiresAuth && !user.isLogin) {
    return { path: '/login', query: { redirect: to.fullPath } }
  }
  if (to.meta.seller && !user.isSeller) {
    return { path: '/mine' }
  }
  return true
})

router.afterEach((to) => {
  document.title = (to.meta.title ? to.meta.title + ' - ' : '') + '饷店'
})

export default router
