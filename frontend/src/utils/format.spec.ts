import { describe, expect, it } from 'vitest'
import {
  calcProgressPercent,
  formatDateTime,
  getCategoryMeta,
  getStatusLabel,
  isDeadlinePassed,
  toIsoUtcString,
} from '@/utils/format'

describe('format 工具函式', () => {
  it('應回傳正確的分類標籤與狀態文字', () => {
    expect(getCategoryMeta('DINING').label).toBe('聚餐')
    expect(getCategoryMeta('MEAL').label).toBe('餐點')
    expect(getCategoryMeta('BADMINTON').label).toBe('羽球')
    expect(getCategoryMeta('GROUP_BUY').label).toBe('團購')
    expect(getCategoryMeta('DRINKS').label).toBe('飲料')
    expect(getCategoryMeta('OTHER').label).toBe('其他')

    expect(getStatusLabel('OPEN')).toBe('進行中')
    expect(getStatusLabel('CLOSED')).toBe('已結束')
  })

  it('應正確計算進度百分比並限制在 0~100', () => {
    expect(calcProgressPercent(5, 20)).toBe(25)
    expect(calcProgressPercent(25, 20)).toBe(100)
    expect(calcProgressPercent(3, null)).toBe(0)
    expect(calcProgressPercent(3, 0)).toBe(0)
  })

  it('應正確判斷截止時間是否已過', () => {
    const now = new Date('2026-12-10T10:00:00Z')
    expect(isDeadlinePassed(null, now)).toBe(false)
    expect(isDeadlinePassed('2026-12-10T12:00:00Z', now)).toBe(false)
    expect(isDeadlinePassed('2026-12-10T09:59:59Z', now)).toBe(true)
  })

  it('應正確格式化日期並將本地時間轉換為 ISO UTC 字串', () => {
    expect(formatDateTime(null)).toBe('無截止時間')
    expect(formatDateTime('2026-12-10T06:30:00Z')).toContain('2026')
    expect(toIsoUtcString('')).toBeNull()
    const iso = toIsoUtcString('2026-12-10T14:30')
    expect(iso).toMatch(/^\d{4}-\d{2}-\d{2}T\d{2}:\d{2}:\d{2}\.\d{3}Z$/)
  })
})
