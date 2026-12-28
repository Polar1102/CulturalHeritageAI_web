import { computed, readonly, ref } from 'vue'
import { getAccessToken, request, setAccessToken } from '../api/request'
import { useRecognitionSession } from './recognitionSession'

const SESSION_KEY = 'heritage-server-user-v2'

export const ROLE_OPTIONS = [
  { id: 'visitor', label: '游客', description: '浏览与识读', icon: '♙' },
  { id: 'designer', label: '设计师 / 研究者', description: '创作与研究', icon: '✎' },
  { id: 'expert', label: '文化专家', description: '专业解读', icon: '⌘' },
  { id: 'admin', label: '管理员', description: '管理平台', icon: '⌘' },
]

function readJson(key, fallback) {
  try {
    return JSON.parse(window.localStorage.getItem(key)) ?? fallback
  } catch {
    return fallback
  }
}

const currentUser = ref(getAccessToken() ? readJson(SESSION_KEY, null) : null)
const isAuthenticated = computed(() => Boolean(currentUser.value))
const userRole = computed(() => currentUser.value?.role || 'visitor')
const roleLabel = computed(
  () => ROLE_OPTIONS.find((item) => item.id === userRole.value)?.label || '游客',
)
const isExpert = computed(() => isAuthenticated.value && ['expert', 'admin'].includes(userRole.value))

function persistSession(user) {
  currentUser.value = user
  if (user) window.localStorage.setItem(SESSION_KEY, JSON.stringify(user))
  else window.localStorage.removeItem(SESSION_KEY)
}

async function authenticate(action, { account, password }) {
  try {
    const { token, userId, username, role } = await request.post(`/auth/${action}`, {
      username: account.trim(), password,
    })
    const user = { userId, account: username, displayName: username, role }
    setAccessToken(token)
    persistSession(user)
    try {
      const { email, phone, bio } = await request.get(`/users/${userId}`)
      if (currentUser.value?.userId === userId) persistSession({ ...user, email, phone, bio })
    } catch {
      // 登录已成功，资料可在后续操作中重新读取。
    }
    return { ok: Boolean(currentUser.value), message: '登录会话已失效' }
  } catch (error) {
    return { ok: false, message: error.status === 401 ? '账号或密码不正确' : error.message }
  }
}

async function updateProfile({ displayName, email, phone, bio }) {
  if (!currentUser.value) return false
  const user = currentUser.value
  await request.put(`/users/${user.userId}`, { email, phone, bio })
  if (currentUser.value?.userId === user.userId)
    persistSession({ ...user, displayName, email, phone, bio })
  return true
}

function signOut() {
  setAccessToken(null)
  persistSession(null)
  useRecognitionSession().clearRecognitionTask()
}

export function useAuthSession() {
  return {
    currentUser: readonly(currentUser),
    isAuthenticated: readonly(isAuthenticated),
    userRole: readonly(userRole),
    roleLabel: readonly(roleLabel),
    isExpert: readonly(isExpert),
    signIn: (credentials) => authenticate('login', credentials),
    register: (credentials) => authenticate('register', credentials),
    updateProfile,
    signOut,
  }
}
