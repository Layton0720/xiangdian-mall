import { reactive } from 'vue'

// 全局轻提示
export const ui = reactive({ toast: { show: false, text: '' } })
let timer = null

export function toast(text, duration = 1800) {
  ui.toast.text = text
  ui.toast.show = true
  clearTimeout(timer)
  timer = setTimeout(() => { ui.toast.show = false }, duration)
}
