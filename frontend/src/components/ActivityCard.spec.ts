import { mount } from '@vue/test-utils'
import { describe, expect, it } from 'vitest'
import { createMemoryHistory, createRouter } from 'vue-router'
import ActivityCard from '@/components/ActivityCard.vue'
import type { ActivitySummary } from '@/types/api'

function createTestRouter() {
  return createRouter({
    history: createMemoryHistory(),
    routes: [
      { path: '/', component: { template: '<div />' } },
      { path: '/activities/:id', component: { template: '<div />' } },
    ],
  })
}

describe('ActivityCard 元件', () => {
  it('應正確顯示分類、標題、團主與名額進度', async () => {
    const router = createTestRouter()
    await router.push('/')
    await router.isReady()

    const activity: ActivitySummary = {
      id: 'act-1',
      title: '週五下午茶：五十嵐飲料團',
      category: 'DRINKS',
      description: '14:30 結單，請備註甜度冰塊！',
      hostName: '小明',
      maxCapacity: 20,
      deadline: '2099-12-10T06:30:00Z',
      status: 'OPEN',
      currentCount: 5,
      imageCount: 2,
      createdAt: '2026-12-07T14:00:00Z',
      updatedAt: '2026-12-07T14:00:00Z',
    }

    const wrapper = mount(ActivityCard, {
      props: { activity },
      global: { plugins: [router] },
    })

    expect(wrapper.text()).toContain('飲料')
    expect(wrapper.text()).toContain('進行中')
    expect(wrapper.text()).toContain('附 2 張菜單圖')
    expect(wrapper.text()).toContain('週五下午茶：五十嵐飲料團')
    expect(wrapper.text()).toContain('小明')
    expect(wrapper.text()).toContain('5 / 20 份')
    expect(wrapper.text()).toContain('25%')
  })

  it('無上限且已結束的活動應顯示無上限與已結束標籤', async () => {
    const router = createTestRouter()
    await router.push('/')
    await router.isReady()

    const activity: ActivitySummary = {
      id: 'act-2',
      title: '公司聚餐',
      category: 'DINING',
      description: null,
      hostName: '小美',
      maxCapacity: null,
      deadline: null,
      status: 'CLOSED',
      currentCount: 12,
      imageCount: 0,
      createdAt: '2026-12-07T14:00:00Z',
      updatedAt: '2026-12-07T14:00:00Z',
    }

    const wrapper = mount(ActivityCard, {
      props: { activity },
      global: { plugins: [router] },
    })

    expect(wrapper.text()).toContain('聚餐')
    expect(wrapper.text()).toContain('已結束')
    expect(wrapper.text()).toContain('無上限')
    expect(wrapper.text()).toContain('無截止時間')
  })
})
