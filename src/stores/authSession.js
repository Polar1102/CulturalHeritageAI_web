import { computed, readonly, ref } from 'vue'

const SESSION_KEY = 'heritage-current-user-v1'
const ACCOUNTS_KEY = 'heritage-demo-accounts-v1'

export const ROLE_OPTIONS = [
  { id: 'visitor', label: '游客', description: '浏览与识读', icon: '♙' },
  { id: 'designer', label: '设计师 / 研究者', description: '创作与研究', icon: '✎' },
  { id: 'expert', label: '文化专家', description: '专业解读', icon: '⌘' },
]

const fallbackAccount = {
  account: 'demo',
  password: '123456',
  role: 'designer',
  displayName: '墨染青花',
  email: 'moranhua@wenyi.ai',
  phone: '138 **** 8821',
  bio: '关注传统工艺与文化遗产数字化研究，希望用设计连接历史与未来。',
}

function readJson(key, fallback) {
  try {
    return JSON.parse(window.localStorage.getItem(key)) ?? fallback
  } catch {
    return fallback
  }
}

function loadAccounts() {
  const accounts = readJson(ACCOUNTS_KEY, [])
  return Array.isArray(accounts) && accounts.length ? accounts : [fallbackAccount]
}

const currentUser = ref(readJson(SESSION_KEY, null))
const isAuthenticated = computed(() => Boolean(currentUser.value))
const userRole = computed(() => currentUser.value?.role || 'visitor')
const roleLabel = computed(
  () => ROLE_OPTIONS.find((item) => item.id === userRole.value)?.label || '游客',
)
const isExpert = computed(() => isAuthenticated.value && userRole.value === 'expert')

function persistSession(user) {
  currentUser.value = user
  if (user) window.localStorage.setItem(SESSION_KEY, JSON.stringify(user))
  else window.localStorage.removeItem(SESSION_KEY)
}

function toSafeUser(user) {
  return {
    account: user.account,
    role: user.role,
    displayName: user.displayName,
    email: user.email,
    phone: user.phone,
    bio: user.bio,
  }
}

function signIn({ account, password }) {
  const normalized = account.trim().toLowerCase()
  const matched = loadAccounts().find(
    (item) => item.account.toLowerCase() === normalized && item.password === password,
  )
  if (!matched) return { ok: false, message: '账号或密码不正确' }
  const safeUser = toSafeUser(matched)
  persistSession(safeUser)
  return { ok: true, user: safeUser }
}

function register({ account, password, role }) {
  const normalized = account.trim().toLowerCase()
  if (!ROLE_OPTIONS.some((item) => item.id === role))
    return { ok: false, message: '请选择有效的用户身份' }
  const accounts = loadAccounts()
  if (accounts.some((item) => item.account.toLowerCase() === normalized))
    return { ok: false, message: '该账号已注册，请直接登录' }
  const created = {
    account: account.trim(),
    password,
    role,
    displayName: account.trim(),
    email: `${normalized}@wenyi.ai`,
    phone: '待补充',
    bio: '探索文化遗产背后的故事与智慧。',
  }
  accounts.push(created)
  window.localStorage.setItem(ACCOUNTS_KEY, JSON.stringify(accounts))
  const safeUser = toSafeUser(created)
  persistSession(safeUser)
  return { ok: true, user: safeUser }
}

function updateProfile({ displayName, email, phone, bio }) {
  if (!currentUser.value) return false
  const accounts = loadAccounts()
  const account = accounts.find((item) => item.account === currentUser.value.account)
  if (account) {
    account.displayName = displayName.trim() || account.displayName
    account.email = email?.trim() || account.email
    account.phone = phone?.trim() || account.phone
    account.bio = bio?.trim() || account.bio
    window.localStorage.setItem(ACCOUNTS_KEY, JSON.stringify(accounts))
  }
  persistSession({
    ...currentUser.value,
    displayName: displayName.trim() || currentUser.value.displayName,
    email: email?.trim() || currentUser.value.email,
    phone: phone?.trim() || currentUser.value.phone,
    bio: bio?.trim() || currentUser.value.bio,
  })
  return true
}

function signOut() {
  persistSession(null)
}

export function useAuthSession() {
  return {
    currentUser: readonly(currentUser),
    isAuthenticated: readonly(isAuthenticated),
    userRole: readonly(userRole),
    roleLabel: readonly(roleLabel),
    isExpert: readonly(isExpert),
    signIn,
    register,
    updateProfile,
    signOut,
  }
}
