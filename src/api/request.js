import axios from 'axios'

const TOKEN_KEY = 'heritage-access-token-v1'
const DEFAULT_TIMEOUT = 15_000

export class ApiError extends Error {
  constructor(message, { status = 0, code = '', details = null, cause } = {}) {
    super(message, { cause })
    this.name = 'ApiError'
    this.status = status
    this.code = code
    this.details = details
  }
}

function getTimeout() {
  const configured = Number(import.meta.env.VITE_API_TIMEOUT)
  return Number.isFinite(configured) && configured > 0 ? configured : DEFAULT_TIMEOUT
}

function normalizeError(error) {
  if (axios.isCancel(error) || error?.code === 'ERR_CANCELED')
    return new ApiError('请求已取消', { code: 'REQUEST_CANCELED', cause: error })
  if (error?.code === 'ECONNABORTED')
    return new ApiError('请求超时，请稍后重试', { code: 'REQUEST_TIMEOUT', cause: error })
  if (!error?.response)
    return new ApiError('网络连接失败，请检查网络后重试', { code: 'NETWORK_ERROR', cause: error })

  const { status, data } = error.response
  const serverMessage = typeof data === 'string' ? data : data?.message || data?.error
  const fallback = {
    400: '请求参数不正确',
    401: '登录状态已失效，请重新登录',
    403: '当前账号无权执行此操作',
    404: '请求的资源不存在',
    409: '数据状态冲突，请刷新后重试',
    422: '提交内容未通过校验',
    429: '操作过于频繁，请稍后再试',
  }[status]
  return new ApiError(serverMessage || fallback || '服务暂时不可用', {
    status,
    code: data?.code || `HTTP_${status}`,
    details: data?.details || data,
    cause: error,
  })
}

export const request = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || '/api',
  timeout: getTimeout(),
  headers: { Accept: 'application/json' },
})

request.interceptors.request.use((config) => {
  const token = window.localStorage.getItem(TOKEN_KEY)
  if (token) config.headers.Authorization = `Bearer ${token}`
  return config
})

request.interceptors.response.use(
  (response) => response.data,
  (error) => {
    const normalized = normalizeError(error)
    if (normalized.status === 401 && !error.config?.url?.startsWith('/auth/')) {
      window.localStorage.removeItem(TOKEN_KEY)
      window.dispatchEvent(new CustomEvent('heritage:unauthorized'))
    }
    return Promise.reject(normalized)
  },
)

export function setAccessToken(token) {
  if (token) window.localStorage.setItem(TOKEN_KEY, token)
  else window.localStorage.removeItem(TOKEN_KEY)
}

export function getAccessToken() {
  return window.localStorage.getItem(TOKEN_KEY)
}

export function createRequestController() {
  return new AbortController()
}

export function isRequestCanceled(error) {
  return error instanceof ApiError && error.code === 'REQUEST_CANCELED'
}

export function resolveApiAssetUrl(path) {
  if (!path || /^(data:|blob:|https?:\/\/)/i.test(path)) return path || ''
  const base = import.meta.env.VITE_API_ORIGIN || window.location.origin
  return new URL(path, base).toString()
}
