import type { ErrorCode, ErrorResponse, FieldError } from '@/types/api'

const DEFAULT_API_BASE_URL = 'http://localhost:8080'

export function getApiBaseUrl(): string {
  const configured = import.meta.env.VITE_API_BASE_URL?.trim()
  if (configured === '/') {
    // 正式環境透過同源 Nginx 反代 /api/，回傳空字串以使用相對路徑
    return ''
  }
  const base = configured && configured.length > 0 ? configured : DEFAULT_API_BASE_URL
  return base.replace(/\/+$/, '')
}

export function getImageFullUrl(url: string): string {
  const trimmed = url.trim()
  if (/^https?:\/\//i.test(trimmed)) {
    return trimmed
  }
  const normalizedPath = trimmed.startsWith('/') ? trimmed : `/${trimmed}`
  return `${getApiBaseUrl()}${normalizedPath}`
}

export class ApiError extends Error {
  readonly status: number
  readonly code?: ErrorCode
  readonly timestamp?: string
  readonly fieldErrors?: FieldError[] | null

  constructor(status: number, message: string, errorResponse?: ErrorResponse) {
    super(message)
    this.name = 'ApiError'
    this.status = status
    this.code = errorResponse?.code
    this.timestamp = errorResponse?.timestamp
    this.fieldErrors = errorResponse?.fieldErrors
  }
}

export interface RequestOptions {
  method?: 'GET' | 'POST' | 'PUT' | 'PATCH' | 'DELETE'
  query?: Record<string, string | undefined>
  headers?: Record<string, string | undefined>
  body?: unknown
}

function isErrorResponse(value: unknown): value is ErrorResponse {
  if (typeof value !== 'object' || value === null) {
    return false
  }
  const candidate = value as Partial<ErrorResponse>
  return (
    typeof candidate.code === 'string' &&
    typeof candidate.message === 'string' &&
    typeof candidate.timestamp === 'string'
  )
}

export async function apiRequest<T>(path: string, options: RequestOptions = {}): Promise<T> {
  const { method = 'GET', query, headers = {}, body } = options
  const baseUrl = getApiBaseUrl()
  const normalizedPath = path.startsWith('/') ? path : `/${path}`
  const url =
    baseUrl === ''
      ? new URL(normalizedPath, window.location.origin)
      : new URL(`${baseUrl}${normalizedPath}`)

  if (query) {
    for (const [key, value] of Object.entries(query)) {
      if (value !== undefined && value !== '') {
        url.searchParams.set(key, value)
      }
    }
  }

  const requestHeaders: Record<string, string> = {
    Accept: 'application/json',
  }

  const isFormData = typeof FormData !== 'undefined' && body instanceof FormData
  if (body !== undefined && !isFormData) {
    requestHeaders['Content-Type'] = 'application/json'
  }

  for (const [key, value] of Object.entries(headers)) {
    if (value !== undefined && value.trim() !== '') {
      requestHeaders[key] = value.trim()
    }
  }

  const requestBody: BodyInit | undefined =
    body === undefined ? undefined : isFormData ? body : JSON.stringify(body)

  const response = await fetch(url.toString(), {
    method,
    headers: requestHeaders,
    body: requestBody,
  })

  if (!response.ok) {
    let parsedError: ErrorResponse | undefined
    const contentType = response.headers.get('content-type') ?? ''

    if (contentType.includes('application/json')) {
      try {
        const data: unknown = await response.json()
        if (isErrorResponse(data)) {
          parsedError = data
        }
      } catch {
        // 若錯誤回應不是合法 JSON，改用預設錯誤訊息
      }
    }

    const fallbackMessage = parsedError?.message ?? `請求失敗（HTTP ${response.status}）`
    throw new ApiError(response.status, fallbackMessage, parsedError)
  }

  if (response.status === 204) {
    return undefined as T
  }

  return (await response.json()) as T
}

export function getErrorMessage(error: unknown, fallback = '發生未知錯誤，請稍後再試'): string {
  if (error instanceof ApiError) {
    if (error.fieldErrors && error.fieldErrors.length > 0) {
      const details = error.fieldErrors.map((item) => `${item.field}: ${item.message}`).join('；')
      return `${error.message}（${details}）`
    }
    return error.message
  }
  if (error instanceof Error && error.message) {
    return error.message
  }
  return fallback
}
