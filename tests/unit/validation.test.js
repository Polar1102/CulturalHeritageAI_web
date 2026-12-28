import { describe, expect, it } from 'vitest'
import {
  isSafeInternalRedirect,
  validateAuthForm,
  validateWorkForm,
} from '../../src/utils/validation'

describe('表单校验', () => {
  it('拒绝无效注册信息', () => {
    expect(
      validateAuthForm({
        mode: 'register',
        account: 'ab',
        password: '123456',
        confirmPassword: '123456',
        agreed: true,
      }),
    ).toContain('3 至 50')
    expect(
      validateAuthForm({
        mode: 'register',
        account: 'valid_user',
        password: '123456',
        confirmPassword: '654321',
        agreed: true,
      }),
    ).toContain('不一致')
  })

  it('校验作品字段与关键词数量', () => {
    expect(
      validateWorkForm({
        title: '青花梅瓶',
        category: 'porcelain',
        description: '作品说明',
        visibility: 'public',
        tags: '青花 清代 景德镇',
      }),
    ).toBe('')
    expect(
      validateWorkForm({
        title: '青花梅瓶',
        category: 'porcelain',
        description: '',
        visibility: 'public',
        tags: '一 二 三 四 五 六 七 八 九',
      }),
    ).toContain('最多')
  })

  it('只接受站内重定向地址', () => {
    expect(isSafeInternalRedirect('/profile?section=works')).toBe(true)
    expect(isSafeInternalRedirect('//example.com')).toBe(false)
    expect(isSafeInternalRedirect('https://example.com')).toBe(false)
  })
})
