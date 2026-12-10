import { describe, expect, it } from 'vitest'
import { buildActivityInviteText, buildActivityShareUrl } from '@/utils/share'

describe('share 工具函式', () => {
  it('buildActivityShareUrl 應回傳純淨活動連結且不包含任何 query 參數', () => {
    const url = buildActivityShareUrl('act-123', 'http://localhost:5173/')
    expect(url).toBe('http://localhost:5173/activities/act-123')
    expect(url).not.toContain('hostCode')
  })

  it('buildActivityInviteText 應包含活動標題與純淨分享網址', () => {
    const shareUrl = 'http://localhost:5173/activities/act-123'
    const text = buildActivityInviteText('週五午餐：雞腿便當團', shareUrl)
    expect(text).toContain('週五午餐：雞腿便當團')
    expect(text).toContain(shareUrl)
    expect(text).not.toContain('hostCode')
  })
})
