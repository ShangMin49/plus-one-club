import { mount } from '@vue/test-utils'
import { describe, expect, it } from 'vitest'
import RegistrationForm from '@/components/RegistrationForm.vue'

describe('RegistrationForm 元件', () => {
  it('當未填寫暱稱時應顯示驗證錯誤且不觸發 submit', async () => {
    const wrapper = mount(RegistrationForm, {
      props: {
        disabled: false,
        submitting: false,
      },
    })

    await wrapper.find('form').trigger('submit.prevent')

    expect(wrapper.text()).toContain('請輸入您的暱稱')
    expect(wrapper.emitted('submit')).toBeUndefined()
  })

  it('填寫合法資料送出時應觸發 submit 事件並帶入正確 payload', async () => {
    const wrapper = mount(RegistrationForm, {
      props: {
        disabled: false,
        submitting: false,
        remainingCapacity: 5,
      },
    })

    await wrapper.find('#participant-name').setValue(' 小華 ')
    await wrapper.find('#participant-quantity').setValue(2)
    await wrapper.find('#participant-note').setValue(' 四季春微糖去冰 ')
    await wrapper.find('form').trigger('submit.prevent')

    const emitted = wrapper.emitted('submit')
    expect(emitted).toHaveLength(1)
    expect(emitted?.[0][0]).toEqual({
      participantName: '小華',
      quantity: 2,
      note: '四季春微糖去冰',
    })
  })

  it('活動關閉時應隱藏表單並顯示禁用原因', () => {
    const wrapper = mount(RegistrationForm, {
      props: {
        disabled: true,
        disabledReason: '團主已關閉此活動，無法再新增 +1 報名。',
        submitting: false,
      },
    })

    expect(wrapper.find('form').exists()).toBe(false)
    expect(wrapper.text()).toContain('團主已關閉此活動')
  })
})
