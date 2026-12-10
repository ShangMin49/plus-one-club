import { flushPromises, mount } from '@vue/test-utils'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { createMemoryHistory, createRouter } from 'vue-router'
import * as api from '@/api'
import type { ActivityTemplate } from '@/types/api'
import CreateActivityView from '@/views/CreateActivityView.vue'

vi.mock('@/api', async (importOriginal) => {
  const actual = await importOriginal<typeof import('@/api')>()
  return {
    ...actual,
    listTemplates: vi.fn(),
    getTemplate: vi.fn(),
    createActivity: vi.fn(),
    uploadActivityImages: vi.fn(),
  }
})

const templateWithActive: ActivityTemplate = {
  id: 'tpl-1',
  name: '五十嵐飲料團',
  title: '週五下午茶：五十嵐手搖飲',
  category: 'DRINKS',
  description: '請備註甜度冰塊',
  defaultMaxCapacity: 20,
  activeActivityId: 'act-existing',
  images: [
    {
      id: 'timg-1',
      templateId: 'tpl-1',
      originalFilename: '50lan.jpg',
      contentType: 'image/jpeg',
      fileSize: 102400,
      displayOrder: 0,
      url: '/api/templates/tpl-1/images/timg-1',
      createdAt: '2026-12-07T14:00:00Z',
    },
  ],
  createdAt: '2026-12-07T14:00:00Z',
  updatedAt: '2026-12-07T14:00:00Z',
}

describe('CreateActivityView 套用範本與防重複開團', () => {
  beforeEach(() => {
    window.localStorage.clear()
    vi.clearAllMocks()
    vi.mocked(api.listTemplates).mockResolvedValue([structuredClone(templateWithActive)])
  })

  it('透過 ?templateId=tpl-1 進入時應自動帶入欄位、顯示進行中警示與支援 forceCreate 送出', async () => {
    vi.mocked(api.createActivity).mockResolvedValueOnce({
      id: 'act-new',
      title: '週五下午茶：五十嵐手搖飲',
      category: 'DRINKS',
      description: '請備註甜度冰塊',
      hostName: '小明',
      maxCapacity: 20,
      deadline: null,
      status: 'OPEN',
      currentCount: 0,
      imageCount: 1,
      templateId: 'tpl-1',
      hostCode: 'H3K8M1',
      createdAt: '2026-12-07T15:00:00Z',
      updatedAt: '2026-12-07T15:00:00Z',
    })

    const router = createRouter({
      history: createMemoryHistory(),
      routes: [
        { path: '/', component: { template: '<div />' } },
        { path: '/templates', component: { template: '<div />' } },
        { path: '/create', component: CreateActivityView },
        { path: '/activities/:id', component: { template: '<div />' } },
      ],
    })
    await router.push('/create?templateId=tpl-1')
    await router.isReady()

    const wrapper = mount(CreateActivityView, {
      global: { plugins: [router] },
    })
    await flushPromises()

    expect((wrapper.find('#activity-title').element as HTMLInputElement).value).toBe(
      '週五下午茶：五十嵐手搖飲',
    )
    expect(wrapper.text()).toContain('此範本目前已有進行中的團購活動')
    expect(wrapper.text()).toContain('直接前往 +1')
    expect(wrapper.text()).toContain('範本預設菜單圖片（1 張')

    await wrapper.find('#force-create-checkbox').setValue(true)
    await wrapper.find('#activity-host').setValue('小明')
    await wrapper.find('form').trigger('submit.prevent')
    await flushPromises()

    expect(api.createActivity).toHaveBeenCalledWith(
      expect.objectContaining({
        templateId: 'tpl-1',
        forceCreate: true,
        hostName: '小明',
      }),
    )
    expect(wrapper.text()).toContain('H3K8M1')
    expect(wrapper.text()).toContain('/activities/act-new')
    expect(wrapper.text()).toContain('複製活動連結')
    expect(wrapper.text()).toContain('複製揪團邀請文案')
  })

  it('選擇 MEAL（餐點）分類時應顯示建議上傳菜單圖片提示', async () => {
    const router = createRouter({
      history: createMemoryHistory(),
      routes: [
        { path: '/', component: { template: '<div />' } },
        { path: '/templates', component: { template: '<div />' } },
        { path: '/create', component: CreateActivityView },
        { path: '/activities/:id', component: { template: '<div />' } },
      ],
    })
    await router.push('/create')
    await router.isReady()

    const wrapper = mount(CreateActivityView, {
      global: { plugins: [router] },
    })
    await flushPromises()

    await wrapper.find('#activity-category').setValue('MEAL')
    expect(wrapper.text()).toContain('餐點')
    expect(wrapper.text()).toContain('建議上傳菜單圖片方便大家點單')
  })
})
