import { flushPromises, mount } from '@vue/test-utils'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { createMemoryHistory, createRouter } from 'vue-router'
import * as api from '@/api'
import type { ActivityDetail } from '@/types/api'
import { saveHostCode } from '@/utils/storage'
import ActivityDetailView from '@/views/ActivityDetailView.vue'

vi.mock('@/api', async (importOriginal) => {
  const actual = await importOriginal<typeof import('@/api')>()
  return {
    ...actual,
    getActivityDetail: vi.fn(),
    createRegistration: vi.fn(),
    confirmRegistration: vi.fn(),
    closeActivity: vi.fn(),
    cancelRegistration: vi.fn(),
    uploadActivityImages: vi.fn(),
    deleteActivityImage: vi.fn(),
  }
})

const mockDetail: ActivityDetail = {
  id: 'act-1',
  title: '週五下午茶：五十嵐飲料團',
  category: 'DRINKS',
  description: '14:30 結單',
  hostName: '小明',
  maxCapacity: 10,
  deadline: '2099-12-10T06:30:00Z',
  status: 'OPEN',
  currentCount: 2,
  imageCount: 1,
  confirmedCount: 0,
  createdAt: '2026-12-07T14:00:00Z',
  updatedAt: '2026-12-07T14:00:00Z',
  images: [
    {
      id: 'img-1',
      activityId: 'act-1',
      originalFilename: '50lan-menu.jpg',
      contentType: 'image/jpeg',
      fileSize: 204800,
      displayOrder: 0,
      url: '/api/activities/act-1/images/img-1',
      createdAt: '2026-12-07T14:02:00Z',
    },
  ],
  registrations: [
    {
      id: 'reg-1',
      activityId: 'act-1',
      participantName: '小華',
      quantity: 2,
      note: '四季春微糖去冰',
      confirmed: false,
      createdAt: '2026-12-07T14:05:00Z',
    },
  ],
}

describe('ActivityDetailView 頁面', () => {
  beforeEach(() => {
    window.localStorage.clear()
    vi.clearAllMocks()
    vi.mocked(api.getActivityDetail).mockResolvedValue(structuredClone(mockDetail))
  })

  async function mountPage() {
    const router = createRouter({
      history: createMemoryHistory(),
      routes: [
        { path: '/', component: { template: '<div />' } },
        { path: '/activities/:id', component: ActivityDetailView },
      ],
    })
    await router.push('/activities/act-1')
    await router.isReady()

    const wrapper = mount(ActivityDetailView, {
      global: { plugins: [router] },
    })
    await flushPromises()
    return wrapper
  }

  it('應載入活動詳情與跟團名單並顯示進度統計', async () => {
    const wrapper = await mountPage()

    expect(api.getActivityDetail).toHaveBeenCalledWith('act-1')
    expect(wrapper.text()).toContain('週五下午茶：五十嵐飲料團')
    expect(wrapper.text()).toContain('50lan-menu.jpg')
    expect(wrapper.text()).toContain('小華')
    expect(wrapper.text()).toContain('四季春微糖去冰')
  })

  it('團主模式應可刪除活動圖片並更新畫面', async () => {
    saveHostCode('act-1', 'H3K8M1')
    vi.mocked(api.deleteActivityImage).mockResolvedValueOnce(undefined)

    const wrapper = await mountPage()
    const deleteBtn = wrapper.find('button[aria-label="刪除活動圖片"]')
    expect(deleteBtn.exists()).toBe(true)

    await deleteBtn.trigger('click')
    await flushPromises()

    expect(api.deleteActivityImage).toHaveBeenCalledWith('act-1', 'img-1', 'H3K8M1')
    expect(wrapper.text()).toContain('已刪除圖片「50lan-menu.jpg」')
  })

  it('偵測到 localStorage 的 hostCode 時應啟用團主模式並可切換 confirmed', async () => {
    saveHostCode('act-1', 'H3K8M1')
    vi.mocked(api.confirmRegistration).mockResolvedValueOnce({
      ...mockDetail.registrations[0],
      confirmed: true,
    })

    const wrapper = await mountPage()

    expect(wrapper.text()).toContain('團主碼：H3K8M1')
    const confirmBtn = wrapper.findAll('button').find((btn) => btn.text().includes('標記已確認'))
    expect(confirmBtn).toBeDefined()

    await confirmBtn!.trigger('click')
    await flushPromises()

    expect(api.confirmRegistration).toHaveBeenCalledWith(
      'act-1',
      'reg-1',
      { confirmed: true },
      'H3K8M1',
    )
    expect(wrapper.text()).toContain('已確認')
  })

  it('報名 +1 成功後應保存 cancelCode 並顯示取消碼 Modal', async () => {
    vi.mocked(api.createRegistration).mockResolvedValueOnce({
      id: 'reg-2',
      activityId: 'act-1',
      participantName: '阿明',
      quantity: 1,
      note: '珍奶微糖',
      confirmed: false,
      createdAt: '2026-12-07T14:20:00Z',
      cancelCode: 'Z9Y8X7',
    })

    const wrapper = await mountPage()

    await wrapper.find('#participant-name').setValue('阿明')
    await wrapper.find('#participant-quantity').setValue(1)
    await wrapper.find('#participant-note').setValue('珍奶微糖')
    await wrapper.find('form').trigger('submit.prevent')
    await flushPromises()

    expect(api.createRegistration).toHaveBeenCalledWith('act-1', {
      participantName: '阿明',
      quantity: 1,
      note: '珍奶微糖',
    })
    expect(wrapper.text()).toContain('Z9Y8X7')
  })

  it('點擊「分享活動」按鈕應複製純淨活動連結（不含 hostCode）並顯示成功回饋', async () => {
    saveHostCode('act-1', 'H3K8M1')
    const writeTextMock = vi.fn<(text: string) => Promise<void>>().mockResolvedValue(undefined)
    Object.defineProperty(navigator, 'clipboard', {
      value: { writeText: writeTextMock },
      configurable: true,
    })

    const wrapper = await mountPage()
    const shareBtn = wrapper.findAll('button').find((btn) => btn.text().includes('分享活動'))
    expect(shareBtn).toBeDefined()

    await shareBtn!.trigger('click')
    await flushPromises()

    expect(writeTextMock).toHaveBeenCalledTimes(1)
    const copiedUrl = writeTextMock.mock.calls[0][0]
    expect(copiedUrl).toMatch(/\/activities\/act-1$/)
    expect(copiedUrl).not.toContain('H3K8M1')
    expect(wrapper.text()).toContain('已複製活動分享連結')
  })
})
