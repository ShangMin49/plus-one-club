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
    badgeClass: 'bg-orange-100 text-orange-800 border-orange-200',
  },
  {
    value: 'MEAL',
    label: '餐點',
    badgeClass: 'bg-amber-100 text-amber-800 border-amber-200',
  },
  {
    value: 'BADMINTON',
    label: '羽球',
    badgeClass: 'bg-emerald-100 text-emerald-800 border-emerald-200',
  },
  {
    value: 'GROUP_BUY',
    label: '團購',
    badgeClass: 'bg-violet-100 text-violet-800 border-violet-200',
  },
  {
    value: 'DRINKS',
    label: '飲料',
    badgeClass: 'bg-sky-100 text-sky-800 border-sky-200',
  },
  {
    value: 'OTHER',
    label: '其他',
    badgeClass: 'bg-slate-100 text-slate-700 border-slate-200',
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
