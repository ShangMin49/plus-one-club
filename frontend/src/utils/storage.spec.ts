import { beforeEach, describe, expect, it } from 'vitest'
import {
  getAllCancelCodes,
  getCancelCode,
  getHostCode,
  removeCancelCode,
  removeHostCode,
  saveCancelCode,
  saveHostCode,
} from '@/utils/storage'

describe('storage 工具函式', () => {
  beforeEach(() => {
    window.localStorage.clear()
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
})
