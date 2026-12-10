import { flushPromises, mount } from '@vue/test-utils'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import CodeModal from '@/components/CodeModal.vue'

describe('CodeModal 元件（驗證碼與活動分享連結）', () => {
  const writeTextMock = vi.fn<(text: string) => Promise<void>>()

  beforeEach(() => {
    writeTextMock.mockReset()
    writeTextMock.mockResolvedValue(undefined)
    Object.defineProperty(navigator, 'clipboard', {
      value: { writeText: writeTextMock },
      configurable: true,
    })
  })

  it('應同時支援複製 hostCode、複製純淨活動連結與複製揪團邀請文案（皆不含 hostCode）', async () => {
    const wrapper = mount(CodeModal, {
      props: {
        open: true,
        title: '開團成功！',
        description: '請保存團主管理碼',
        codeLabel: '團主管理碼',
        code: 'H3K8M1',
        shareUrl: 'http://localhost:5173/activities/act-1',
        shareTitle: '週五午餐：雞腿便當團',
      },
    })

    expect(wrapper.text()).toContain('H3K8M1')
    expect(wrapper.text()).toContain('http://localhost:5173/activities/act-1')

    const copyLinkBtn = wrapper
      .findAll('button')
      .find((btn) => btn.text().includes('複製活動連結'))
    expect(copyLinkBtn).toBeDefined()
    await copyLinkBtn!.trigger('click')
    await flushPromises()

    expect(writeTextMock).toHaveBeenCalledWith('http://localhost:5173/activities/act-1')
    expect(writeTextMock.mock.calls[0][0]).not.toContain('H3K8M1')
    expect(wrapper.text()).toContain('已複製連結！')

    const copyInviteBtn = wrapper
      .findAll('button')
      .find((btn) => btn.text().includes('複製揪團邀請文案'))
    expect(copyInviteBtn).toBeDefined()
    await copyInviteBtn!.trigger('click')
    await flushPromises()

    const inviteCopied = writeTextMock.mock.calls[1][0]
    expect(inviteCopied).toContain('週五午餐：雞腿便當團')
    expect(inviteCopied).toContain('http://localhost:5173/activities/act-1')
    expect(inviteCopied).not.toContain('H3K8M1')
    expect(wrapper.text()).toContain('已複製邀請文案！')
  })
})
