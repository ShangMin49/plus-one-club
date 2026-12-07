import { mount } from '@vue/test-utils'
import { describe, expect, it } from 'vitest'
import ImageGallery from '@/components/ImageGallery.vue'
import type { ActivityImage } from '@/types/api'

const sampleImages: ActivityImage[] = [
  {
    id: 'img-1',
    activityId: 'act-1',
    originalFilename: 'menu-1.jpg',
    contentType: 'image/jpeg',
    fileSize: 102400,
    displayOrder: 0,
    url: '/api/activities/act-1/images/img-1',
    createdAt: '2026-12-07T14:00:00Z',
  },
  {
    id: 'img-2',
    activityId: 'act-1',
    originalFilename: 'menu-2.png',
    contentType: 'image/png',
    fileSize: 204800,
    displayOrder: 1,
    url: '/api/activities/act-1/images/img-2',
    createdAt: '2026-12-07T14:01:00Z',
  },
]

describe('ImageGallery 與 ImageLightbox 元件', () => {
  it('點擊縮圖應開啟燈箱並支援鍵盤 ArrowRight 切圖與 Escape 關閉', async () => {
    const wrapper = mount(ImageGallery, {
      props: {
        images: sampleImages,
        isHostMode: false,
      },
    })

    expect(wrapper.text()).toContain('菜單 / 活動圖片（2 張）')
    expect(wrapper.find('[role="dialog"]').exists()).toBe(false)

    // 點擊第一張縮圖開啟燈箱
    await wrapper.find('button').trigger('click')
    expect(wrapper.find('[role="dialog"]').exists()).toBe(true)
    expect(wrapper.find('[role="dialog"]').text()).toContain('menu-1.jpg')
    expect(wrapper.find('[role="dialog"]').text()).toContain('1 / 2')

    // 按下右方向鍵切換下一張
    window.dispatchEvent(new KeyboardEvent('keydown', { key: 'ArrowRight' }))
    await wrapper.vm.$nextTick()
    expect(wrapper.find('[role="dialog"]').text()).toContain('menu-2.png')
    expect(wrapper.find('[role="dialog"]').text()).toContain('2 / 2')

    // 按下 ESC 關閉燈箱
    window.dispatchEvent(new KeyboardEvent('keydown', { key: 'Escape' }))
    await wrapper.vm.$nextTick()
    expect(wrapper.find('[role="dialog"]').exists()).toBe(false)
  })

  it('團主模式應顯示刪除按鈕並觸發 deleteImage 事件', async () => {
    const wrapper = mount(ImageGallery, {
      props: {
        images: sampleImages,
        isHostMode: true,
      },
    })

    const deleteButtons = wrapper.findAll('button[aria-label="刪除活動圖片"]')
    expect(deleteButtons).toHaveLength(2)

    await deleteButtons[0].trigger('click')
    const emitted = wrapper.emitted('deleteImage')
    expect(emitted).toHaveLength(1)
    expect(emitted?.[0][0]).toEqual(sampleImages[0])
  })
})
