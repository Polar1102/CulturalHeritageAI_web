const ACCOUNT_PATTERN = /^[\p{L}\p{N}_.@+-]+$/u

export function validateAccount(value) {
  const account = String(value || '').trim()
  if (!account) return '请输入账号'
  if (account.length < 3 || account.length > 50) return '账号长度应为 3 至 50 个字符'
  if (!ACCOUNT_PATTERN.test(account)) return '账号只能包含文字、数字及 _ . @ + -'
  return ''
}

export function validatePassword(value) {
  const password = String(value || '')
  if (password.length < 6 || password.length > 64) return '密码长度应为 6 至 64 位'
  if (/\s/.test(password)) return '密码不能包含空格'
  return ''
}

export function validateAuthForm({ mode, account, password, confirmPassword, agreed }) {
  return (
    validateAccount(account) ||
    validatePassword(password) ||
    (mode === 'register' && password !== confirmPassword ? '两次输入的密码不一致' : '') ||
    (mode === 'register' && !agreed ? '请先阅读并同意用户协议与隐私政策' : '')
  )
}

export function validateWorkForm(form) {
  const title = String(form.title || '').trim()
  const description = String(form.description || '').trim()
  const tags = String(form.tags || '')
    .trim()
    .split(/\s+/)
    .filter(Boolean)

  if (title.length < 2 || title.length > 36) return '作品标题应为 2 至 36 个字符'
  if (!['porcelain', 'embroidery', 'mask'].includes(form.category)) return '请选择有效的作品分类'
  if (description.length > 240) return '作品说明不能超过 240 个字符'
  if (tags.length > 8) return '关键词最多填写 8 个'
  if (tags.some((tag) => tag.length > 12)) return '单个关键词不能超过 12 个字符'
  if (!['public', 'private'].includes(form.visibility)) return '请选择有效的公开范围'
  return ''
}

export function isSafeInternalRedirect(value) {
  return typeof value === 'string' && value.startsWith('/') && !value.startsWith('//')
}
