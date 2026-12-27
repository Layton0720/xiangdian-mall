// 金额（分）转元
export function fenToYuan(fen) {
  return ((Number(fen) || 0) / 100).toFixed(2)
}
export function money(fen) {
  return '¥' + fenToYuan(fen)
}
export function priceParts(fen) {
  const s = fenToYuan(fen)
  const i = s.indexOf('.')
  return { int: s.slice(0, i), dec: s.slice(i) }
}
// ISO 时间转 "2026-12-21 15:30"
export function formatTime(iso) {
  if (!iso) return ''
  return String(iso).replace('T', ' ').slice(0, 16)
}
// 规格对象 {"颜色":"米白色","尺码":"M"} -> "米白色 · M"
export function specsText(specs) {
  if (!specs) return ''
  return Object.values(specs).join(' · ')
}
export function maskPhone(p) {
  if (!p || p.length < 7) return p || ''
  return p.slice(0, 3) + '****' + p.slice(-4)
}
export function roleText(role) {
  return role === 'SELLER' ? '卖家' : '买家'
}

export const ORDER_STATUS = {
  WAIT_PAY: { text: '待支付', color: '#f0382b', desc: '等待买家付款，超时订单将自动取消' },
  PAID: { text: '已支付', color: '#ff7a3d', desc: '买家已付款，等待卖家发货' },
  COMPLETED: { text: '已完成', color: '#22a06b', desc: '交易已完成，可在 15 天内申请售后' },
  CANCELLED: { text: '已取消', color: '#999999', desc: '订单已取消，锁定库存已释放' },
  REFUNDED: { text: '已退款', color: '#7a6ff0', desc: '退款已完成，款项已原路退回' }
}

export const AFTER_SALE_STATUS = {
  APPLYING: { text: '待卖家处理', color: '#ff7a3d' },
  WAIT_BUYER_SHIP: { text: '待买家寄回', color: '#f0382b' },
  WAIT_SELLER_RECEIVE: { text: '待卖家收货', color: '#2f7cf6' },
  REFUNDED: { text: '已退款', color: '#22a06b' },
  REJECTED: { text: '已驳回', color: '#999999' }
}

export const AFTER_SALE_TYPE = { RETURN_REFUND: '退货退款', REFUND_ONLY: '仅退款' }

export const PRODUCT_STATUS = { ON_SHELF: '在售', DRAFT: '草稿', PENDING_AUDIT: '待审核', OFF_SHELF: '已下架' }
export const AUDIT_STATUS = { PENDING: '待审核', APPROVED: '已通过', REJECTED: '已驳回' }

export const NOTICE_TYPES = {
  PAY_SUCCESS: { icon: '💰', color: '#22a06b' },
  REFUND_SUCCESS: { icon: '💸', color: '#7a6ff0' },
  ORDER_TIMEOUT_CANCEL: { icon: '⏰', color: '#f0382b' },
  AFTER_SALE_APPLY: { icon: '📦', color: '#ff7a3d' },
  AFTER_SALE_AGREE: { icon: '✅', color: '#ff7a3d' },
  AFTER_SALE_SHIPPED: { icon: '🚚', color: '#2f7cf6' },
  AFTER_SALE_REJECTED: { icon: '❌', color: '#999999' },
  PRODUCT_AUDIT: { icon: '🔔', color: '#2f7cf6' }
}
