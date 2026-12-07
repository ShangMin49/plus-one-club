import { flushPromises, mount } from '@vue/test-utils'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { createMemoryHistory, createRouter } from 'vue-router'
import * as api from '@/api'
import type { ActivityTemplate } from '@/types/api'
import TemplatesView from '@/views/TemplatesView.vue'

vi.mock('@/api', async (importOriginal) => {
  const actual = await importOriginal<typeof import('@/api')>()
  return {
    ...actual,
    getTemplateConfig: vi.fn(),
    listTemplates: vi.fn(),
    createTemplate: vi.fn(),
    updateTemplate: vi.fn(),
    deleteTemplate: vi.fn(),
    uploadTemplateImages: vi.fn(),
    deleteTemplateImage: vi.fn(),
  }
})

const mockTemplates: ActivityTemplate[] = [
  {
    id: 'tpl-active',
    name: '五十嵐飲料團',
    title: '週五下午茶：五十嵐',
    category: 'DRINKS',
    description: '14:30 結單',
    defaultMaxCapacity: 20,
    activeActivityId: 'act-999',
    images: [],
    createdAt: '2026-12-07T14:00:00Z',
    updatedAt: '2026-12-07T14:00:00Z',
  },
  {
    id: 'tpl-idle',
    name: '可不可紅茶團',
    title: '下午茶：可不可熟成紅茶',
    category: 'DRINKS',
    description: null,
    defaultMaxCapacity: null,
    activeActivityId: null,
    images: [],
    createdAt: '2026-12-07T13:00:00Z',
    updatedAt: '2026-12-07T13:00:00Z',
  },
]

describe('TemplatesView 頁面', () => {
  beforeEach(() => {
    window.localStorage.clear()
    window.sessionStorage.clear()
    vi.clearAllMocks()
    vi.mocked(api.listTemplates).mockResolvedValue(structuredClone(mockTemplates))
  })

  async function mountPage() {
    const router = createRouter({
      history: createMemoryHistory(),
      routes: [
        { path: '/templates', component: TemplatesView },
        { path: '/create', component: { template: '<div />' } },
        { path: '/activities/:id', component: { template: '<div />' } },
      ],
    })
    await router.push('/templates')
    await router.isReady()

    const wrapper = mount(TemplatesView, {
      global: { plugins: [router] },
    })
    await flushPromises()
    return wrapper
  }

  it('ADMIN_ONLY 模式下應顯示進行中徽章、前往 +1、仍要另開新團與快速開團', async () => {
    vi.mocked(api.getTemplateConfig).mockResolvedValueOnce({ creationMode: 'ADMIN_ONLY' })

    const wrapper = await mountPage()

    expect(wrapper.text()).toContain('僅限管理者建立模式')
    expect(wrapper.text()).toContain('🔥 進行中')
    expect(wrapper.text()).toContain('前往 +1')
    expect(wrapper.text()).toContain('仍要另開新團')
    expect(wrapper.text()).toContain('⚡ 快速開團')
    expect(wrapper.text()).not.toContain('新增團購範本')
  })

  it('OPEN 模式下所有人皆可建立範本，成功後應彈出一次性 manageCode Modal', async () => {
    vi.mocked(api.getTemplateConfig).mockResolvedValueOnce({ creationMode: 'OPEN' })
    vi.mocked(api.createTemplate).mockResolvedValueOnce({
      id: 'tpl-new',
      name: '麻古茶坊',
      title: '週三麻古團',
      category: 'DRINKS',
      description: null,
      defaultMaxCapacity: null,
      activeActivityId: null,
      images: [],
      manageCode: 'M8N7P6',
      createdAt: '2026-12-07T15:00:00Z',
      updatedAt: '2026-12-07T15:00:00Z',
    })

    const wrapper = await mountPage()

    const addBtn = wrapper.findAll('button').find((b) => b.text().includes('新增團購範本'))
    expect(addBtn).toBeDefined()
    await addBtn!.trigger('click')

    await wrapper.find('#template-name').setValue('麻古茶坊')
    await wrapper.find('#template-title').setValue('週三麻古團')
    const forms = wrapper.findAll('form')
    await forms[forms.length - 1].trigger('submit.prevent')
    await flushPromises()

    expect(api.createTemplate).toHaveBeenCalled()
    expect(wrapper.text()).toContain('M8N7P6')
  })
})
