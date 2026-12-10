/**
 * 活動分享連結與邀請文案工具（嚴格僅產生純淨活動網址，絕不包含 hostCode）
 */

export function buildActivityShareUrl(activityId: string, origin?: string): string {
  const baseOrigin = (origin ?? window.location.origin).replace(/\/+$/, '')
  return `${baseOrigin}/activities/${encodeURIComponent(activityId)}`
}

export function buildActivityInviteText(title: string, shareUrl: string): string {
  const normalizedTitle = title.trim() || 'Plus One Club 揪團活動'
  return `【+1 揪團邀請】${normalizedTitle}\n快來一起 +1 跟團！\n活動連結：${shareUrl}`
}

export async function copyTextToClipboard(text: string): Promise<boolean> {
  try {
    if (!navigator.clipboard?.writeText) {
      return false
    }
    await navigator.clipboard.writeText(text)
    return true
  } catch {
    return false
  }
}
