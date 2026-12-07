/**
 * 本機儲存工具：管理團主管理碼（hostCode）、報名取消碼（cancelCode）、
 * 範本管理碼（manageCode）與管理員驗證碼（adminCode，存於 sessionStorage）
 */

const HOST_CODES_KEY = 'plus_one_club_host_codes'
const CANCEL_CODES_KEY = 'plus_one_club_cancel_codes'
const TEMPLATE_CODES_KEY = 'plus_one_club_template_codes'
const ADMIN_CODE_SESSION_KEY = 'plus_one_club_admin_code'

function readCodeMap(storageKey: string): Record<string, string> {
  try {
    const raw = window.localStorage.getItem(storageKey)
    if (!raw) {
      return {}
    }
    const parsed: unknown = JSON.parse(raw)
    if (typeof parsed !== 'object' || parsed === null || Array.isArray(parsed)) {
      return {}
    }
    const result: Record<string, string> = {}
    for (const [key, value] of Object.entries(parsed)) {
      if (typeof value === 'string' && value.trim() !== '') {
        result[key] = value.trim()
      }
    }
    return result
  } catch {
    return {}
  }
}

function writeCodeMap(storageKey: string, map: Record<string, string>): void {
  try {
    window.localStorage.setItem(storageKey, JSON.stringify(map))
  } catch {
    // 忽略無痕模式或儲存空間不足造成的例外
  }
}

export function saveHostCode(activityId: string, hostCode: string): void {
  const normalized = hostCode.trim().toUpperCase()
  if (!activityId || !normalized) {
    return
  }
  const map = readCodeMap(HOST_CODES_KEY)
  map[activityId] = normalized
  writeCodeMap(HOST_CODES_KEY, map)
}

export function getHostCode(activityId: string): string | null {
  const map = readCodeMap(HOST_CODES_KEY)
  return map[activityId] ?? null
}

export function removeHostCode(activityId: string): void {
  const map = readCodeMap(HOST_CODES_KEY)
  if (activityId in map) {
    delete map[activityId]
    writeCodeMap(HOST_CODES_KEY, map)
  }
}

export function saveCancelCode(registrationId: string, cancelCode: string): void {
  const normalized = cancelCode.trim().toUpperCase()
  if (!registrationId || !normalized) {
    return
  }
  const map = readCodeMap(CANCEL_CODES_KEY)
  map[registrationId] = normalized
  writeCodeMap(CANCEL_CODES_KEY, map)
}

export function getCancelCode(registrationId: string): string | null {
  const map = readCodeMap(CANCEL_CODES_KEY)
  return map[registrationId] ?? null
}

export function getAllCancelCodes(): Record<string, string> {
  return readCodeMap(CANCEL_CODES_KEY)
}

export function removeCancelCode(registrationId: string): void {
  const map = readCodeMap(CANCEL_CODES_KEY)
  if (registrationId in map) {
    delete map[registrationId]
    writeCodeMap(CANCEL_CODES_KEY, map)
  }
}

export function saveTemplateManageCode(templateId: string, manageCode: string): void {
  const normalized = manageCode.trim().toUpperCase()
  if (!templateId || !normalized) {
    return
  }
  const map = readCodeMap(TEMPLATE_CODES_KEY)
  map[templateId] = normalized
  writeCodeMap(TEMPLATE_CODES_KEY, map)
}

export function getTemplateManageCode(templateId: string): string | null {
  const map = readCodeMap(TEMPLATE_CODES_KEY)
  return map[templateId] ?? null
}

export function getAllTemplateManageCodes(): Record<string, string> {
  return readCodeMap(TEMPLATE_CODES_KEY)
}

export function removeTemplateManageCode(templateId: string): void {
  const map = readCodeMap(TEMPLATE_CODES_KEY)
  if (templateId in map) {
    delete map[templateId]
    writeCodeMap(TEMPLATE_CODES_KEY, map)
  }
}

export function saveAdminCode(adminCode: string): void {
  const trimmed = adminCode.trim()
  if (!trimmed) {
    return
  }
  try {
    window.sessionStorage.setItem(ADMIN_CODE_SESSION_KEY, trimmed)
  } catch {
    // 忽略無痕模式例外
  }
}

export function getAdminCode(): string | null {
  try {
    const raw = window.sessionStorage.getItem(ADMIN_CODE_SESSION_KEY)
    return raw && raw.trim() !== '' ? raw.trim() : null
  } catch {
    return null
  }
}

export function removeAdminCode(): void {
  try {
    window.sessionStorage.removeItem(ADMIN_CODE_SESSION_KEY)
  } catch {
    // 忽略無痕模式例外
  }
}
