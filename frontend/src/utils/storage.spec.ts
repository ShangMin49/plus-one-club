import { beforeEach, describe, expect, it } from 'vitest'
import {
  getAdminCode,
  getAllCancelCodes,
  getAllTemplateManageCodes,
  getCancelCode,
  getHostCode,
  getTemplateManageCode,
  removeAdminCode,
  removeCancelCode,
  removeHostCode,
  removeTemplateManageCode,
  saveAdminCode,
  saveCancelCode,
  saveHostCode,
  saveTemplateManageCode,
} from '@/utils/storage'

describe('storage 工具函式', () => {
  beforeEach(() => {
    window.localStorage.clear()
    window.sessionStorage.clear()
  })

  it('應正確儲存、讀取（轉大寫）與移除 hostCode', () => {
    saveHostCode('act-1', ' h3k8m1 ')
    expect(getHostCode('act-1')).toBe('H3K8M1')

    removeHostCode('act-1')
    expect(getHostCode('act-1')).toBeNull()
  })

  it('應正確儲存、讀取全部與移除 cancelCode', () => {
    saveCancelCode('reg-1', 'a7b9c2')
    saveCancelCode('reg-2', 'x1y2z3')

    expect(getCancelCode('reg-1')).toBe('A7B9C2')
    expect(getAllCancelCodes()).toEqual({
      'reg-1': 'A7B9C2',
      'reg-2': 'X1Y2Z3',
    })

    removeCancelCode('reg-1')
    expect(getCancelCode('reg-1')).toBeNull()
    expect(getAllCancelCodes()).toEqual({
      'reg-2': 'X1Y2Z3',
    })
  })

  it('當 localStorage 資料損毀時應安全回傳空值', () => {
    window.localStorage.setItem('plus_one_club_host_codes', '{invalid json')
    expect(getHostCode('act-1')).toBeNull()
  })

  it('應正確於 sessionStorage 讀寫與清除 adminCode', () => {
    saveAdminCode(' ADMIN123 ')
    expect(getAdminCode()).toBe('ADMIN123')

    removeAdminCode()
    expect(getAdminCode()).toBeNull()
  })

  it('應正確於 localStorage 讀寫與移除 templateManageCode', () => {
    saveTemplateManageCode('tpl-1', 't9p4k2')
    expect(getTemplateManageCode('tpl-1')).toBe('T9P4K2')
    expect(getAllTemplateManageCodes()).toEqual({ 'tpl-1': 'T9P4K2' })

    removeTemplateManageCode('tpl-1')
    expect(getTemplateManageCode('tpl-1')).toBeNull()
  })
})
