import type { ActivityCategory, ActivityStatus } from '@/types/api'

export interface CategoryMeta {
  value: ActivityCategory
  label: string
  badgeClass: string
}

export const CATEGORY_OPTIONS: readonly CategoryMeta[] = [
  {
    value: 'DINING',
    label: '聚餐',
    badgeClass: 'bg-[#F3E6E0] text-[#8E5B4C] border-[#E5CEC3]',
  },
  {
    value: 'MEAL',
    label: '餐點',
    badgeClass: 'bg-[#F4EEDB] text-[#7E6A3B] border-[#E4D9B8]',
  },
  {
    value: 'BADMINTON',
    label: '羽球',
    badgeClass: 'bg-[#E5ECE2] text-[#4E6648] border-[#CDDACA]',
  },
  {
    value: 'GROUP_BUY',
    label: '團購',
    badgeClass: 'bg-[#E3EAEE] text-[#4B6370] border-[#C9D7DF]',
  },
  {
    value: 'DRINKS',
    label: '飲料',
    badgeClass: 'bg-[#EDE7DF] text-[#6D5B4B] border-[#DCD1C3]',
  },
  {
    value: 'OTHER',
    label: '其他',
    badgeClass: 'bg-[#EAEAE5] text-[#5D6057] border-[#D7D7CF]',
  },
] as const

const CATEGORY_MAP: Record<ActivityCategory, CategoryMeta> = {
  DINING: CATEGORY_OPTIONS[0],
  MEAL: CATEGORY_OPTIONS[1],
  BADMINTON: CATEGORY_OPTIONS[2],
  GROUP_BUY: CATEGORY_OPTIONS[3],
  DRINKS: CATEGORY_OPTIONS[4],
  OTHER: CATEGORY_OPTIONS[5],
}

export function getCategoryMeta(category: ActivityCategory): CategoryMeta {
  return CATEGORY_MAP[category]
}

export function getStatusLabel(status: ActivityStatus): string {
  return status === 'OPEN' ? '進行中' : '已結束'
}

export function formatDateTime(isoString?: string | null): string {
  if (!isoString) {
    return '無截止時間'
  }
  const date = new Date(isoString)
  if (Number.isNaN(date.getTime())) {
    return isoString
  }
  return new Intl.DateTimeFormat('zh-TW', {
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit',
    hour12: false,
  }).format(date)
}

export function isDeadlinePassed(deadline?: string | null, now: Date = new Date()): boolean {
  if (!deadline) {
    return false
  }
  const deadlineTime = new Date(deadline).getTime()
  if (Number.isNaN(deadlineTime)) {
    return false
  }
  return now.getTime() > deadlineTime
}

export function calcProgressPercent(currentCount: number, maxCapacity?: number | null): number {
  if (!maxCapacity || maxCapacity <= 0) {
    return 0
  }
  const ratio = (currentCount / maxCapacity) * 100
  return Math.max(0, Math.min(100, Math.round(ratio)))
}

export function toIsoUtcString(localDateTimeValue: string): string | null {
  const trimmed = localDateTimeValue.trim()
  if (!trimmed) {
    return null
  }
  const parsed = new Date(trimmed)
  if (Number.isNaN(parsed.getTime())) {
    return null
  }
  return parsed.toISOString()
}
