import { request } from './request'

// 所有后端接口（与实验五 API 设计、实验八/九 xd-mall 后端一一对应）
export const api = {
  // 登录注册
  login: (data) => request('/auth/login', { method: 'POST', data }),
  register: (data) => request('/auth/register', { method: 'POST', data }),
  // 分类与商品
  categories: () => request('/categories'),
  products: (params) => request('/products', { params }),
  newArrivals: (params) => request('/products/new-arrivals', { params }),
  productDetail: (id) => request(`/products/${id}`),
  // 购物车
  cart: () => request('/cart'),
  addCartItem: (data) => request('/cart/items', { method: 'POST', data }),
  updateCartItem: (id, data) => request(`/cart/items/${id}`, { method: 'PATCH', data }),
  deleteCartItem: (id) => request(`/cart/items/${id}`, { method: 'DELETE' }),
  // 收货地址
  addresses: () => request('/addresses'),
  addAddress: (data) => request('/addresses', { method: 'POST', data }),
  // 订单
  orderPreview: (data) => request('/orders/preview', { method: 'POST', data }),
  createOrder: (data, idempotencyKey) =>
    request('/orders', { method: 'POST', data, headers: { 'Idempotency-Key': idempotencyKey } }),
  orders: (params) => request('/orders', { params }),
  orderDetail: (id) => request(`/orders/${id}`),
  confirmOrder: (id) => request(`/orders/${id}/confirm`, { method: 'POST' }),
  timeoutCancel: (id) => request(`/internal/orders/${id}/timeout-cancel`, { method: 'POST' }),
  // 支付
  prepay: (orderId) => request('/payments/wechat/prepay', { method: 'POST', data: { orderId } }),
  // 支付回调返回的是原始结构 {code:"SUCCESS", message:"OK"}，不走统一 Result 解包
  notifyPay: async (rawBody, sign) => {
    const resp = await fetch('/api/v1/payments/wechat/notify', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json', 'X-Wx-Sign': sign },
      body: rawBody
    })
    return resp.json()
  },
  // 售后（买家）
  applyAfterSale: (data) => request('/after-sales', { method: 'POST', data }),
  returnShipment: (id, data) => request(`/after-sales/${id}/return-shipment`, { method: 'POST', data }),
  // 通知
  notifications: (params) => request('/notifications', { params }),
  readNotification: (id) => request(`/notifications/${id}/read`, { method: 'PATCH' }),
  // 卖家
  sellerProducts: (params) => request('/seller/products', { params }),
  publishProduct: (data) => request('/seller/products', { method: 'POST', data }),
  auditProduct: (id, data) => request(`/internal/products/${id}/audit`, { method: 'POST', data }),
  sellerAfterSales: (params) => request('/seller/after-sales', { params }),
  sellerAfterSaleDetail: (id) => request(`/seller/after-sales/${id}`),
  agreeReturn: (id, data) => request(`/seller/after-sales/${id}/agree-return`, { method: 'POST', data }),
  confirmRefund: (id, data) => request(`/seller/after-sales/${id}/confirm-refund`, { method: 'POST', data }),
  // 文件上传
  uploadImage: (file, bizType = 'PRODUCT') => {
    const fd = new FormData()
    fd.append('file', file)
    fd.append('bizType', bizType)
    return request('/files/images', { method: 'POST', data: fd, raw: true })
  }
}
