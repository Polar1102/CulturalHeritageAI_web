import { mount } from '@vue/test-utils'
import { describe, expect, it, vi } from 'vitest'
import StatusView from '../../src/views/system/StatusView.vue'

const push = vi.fn()
vi.mock('vue-router', () => ({
  useRoute: () => ({ query: {} }),
  useRouter: () => ({ push }),
}))

describe('状态页面', () => {
  it('展示 404 并可返回首页', async () => {
    const wrapper = mount(StatusView, { props: { status: 404 } })
    expect(wrapper.get('h1').text()).toBe('页面未找到')
    await wrapper.get('button').trigger('click')
    expect(push).toHaveBeenCalledWith('/home')
  })
})
