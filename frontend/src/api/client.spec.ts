import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { apiRequest, getApiBaseUrl, getImageFullUrl } from '@/api/client'

describe('API client 同源模式與路徑解析', () => {
  const fetchMock = vi.fn<typeof fetch>()

  beforeEach(() => {
    fetchMock.mockReset()
    vi.stubGlobal('fetch', fetchMock)
  })

  afterEach(() => {
    vi.unstubAllEnvs()
    vi.unstubAllGlobals()
  })

  it('未設定 VITE_API_BASE_URL 時應回退預設 http://localhost:8080', () => {
    vi.stubEnv('VITE_API_BASE_URL', '')
    expect(getApiBaseUrl()).toBe('http://localhost:8080')
    expect(getImageFullUrl('/api/activities/1/images/2')).toBe(
      'http://localhost:8080/api/activities/1/images/2'
    )
  })

  it("設定 VITE_API_BASE_URL='/' 時應啟用同源相對路徑模式", async () => {
    vi.stubEnv('VITE_API_BASE_URL', '/')
    expect(getApiBaseUrl()).toBe('')
    expect(getImageFullUrl('/api/activities/1/images/2')).toBe('/api/activities/1/images/2')

    fetchMock.mockResolvedValueOnce(
      new Response(JSON.stringify([]), {
        status: 200,
        headers: { 'Content-Type': 'application/json' },
      })
    )

    await apiRequest('/api/activities', { query: { status: 'OPEN' } })

    expect(fetchMock).toHaveBeenCalledTimes(1)
    const [requestUrl] = fetchMock.mock.calls[0]
    expect(String(requestUrl)).toBe(`${window.location.origin}/api/activities?status=OPEN`)
  })

  it('設定絕對網址時應自動去除尾端斜線並正確拼接圖片路徑', () => {
    vi.stubEnv('VITE_API_BASE_URL', 'https://club.example.com/')
    expect(getApiBaseUrl()).toBe('https://club.example.com')
    expect(getImageFullUrl('api/templates/1/images/2')).toBe(
      'https://club.example.com/api/templates/1/images/2'
    )
    expect(getImageFullUrl('https://cdn.example.com/menu.png')).toBe(
      'https://cdn.example.com/menu.png'
    )
  })
})
