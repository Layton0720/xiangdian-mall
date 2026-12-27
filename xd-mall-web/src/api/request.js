// 统一请求封装：拼接 /api/v1 前缀、携带 token、解析统一响应 Result{code,message,data}
const BASE = '/api/v1'

export class ApiError extends Error {
  constructor(code, message, data) {
    super(message || '请求失败')
    this.code = code
    this.data = data
  }
}

export async function request(path, options = {}) {
  const { method = 'GET', data, params, headers = {}, raw = false } = options
  let url = BASE + path
  if (params) {
    const q = Object.entries(params)
      .filter(([, v]) => v !== undefined && v !== null && v !== '')
      .map(([k, v]) => `${k}=${encodeURIComponent(v)}`)
      .join('&')
    if (q) url += '?' + q
  }
  const h = { ...headers }
  let body
  if (raw) {
    body = data
  } else if (data !== undefined) {
    h['Content-Type'] = 'application/json'
    body = JSON.stringify(data)
  }
  const token = localStorage.getItem('xd_token')
  if (token) h['Authorization'] = 'Bearer ' + token

  let resp
  try {
    resp = await fetch(url, { method, headers: h, body })
  } catch (e) {
    throw new ApiError(-1, '网络异常，请确认后端服务已启动')
  }
  let json = null
  try {
    json = await resp.json()
  } catch (e) {
    throw new ApiError(-2, '服务端响应异常')
  }
  if (!json || json.code !== 0) {
    const code = json ? json.code : -2
    const message = json ? json.message : '请求失败'
    if (code === 40101) {
      // 登录失效：清理本地登录态，由页面或路由守卫跳转登录页
      window.dispatchEvent(new CustomEvent('xd-unauthorized'))
    }
    throw new ApiError(code, message, json ? json.data : null)
  }
  return json.data
}
