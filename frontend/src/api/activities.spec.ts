import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import {
  ApiError,
  cancelRegistration,
  closeActivity,
  confirmRegistration,
  createActivity,
  createRegistration,
  deleteActivityImage,
  getActivityDetail,
  getErrorMessage,
  getImageFullUrl,
  listActivities,
  uploadActivityImages,
} from '@/api'

function createJsonResponse(body: unknown, status = 200): Response {
  return new Response(JSON.stringify(body), {
    status,
    headers: { 'Content-Type': 'application/json' },
  })
}

describe('activities API client（7 支合約端點）', () => {
  const fetchMock = vi.fn<typeof fetch>()

  beforeEach(() => {
    fetchMock.mockReset()
    vi.stubGlobal('fetch', fetchMock)
  })

  afterEach(() => {
    vi.unstubAllGlobals()
  })

  it('1. listActivities 應正確組裝 status 與 category query 參數', async () => {
    fetchMock.mockResolvedValueOnce(createJsonResponse([]))

    await listActivities({ status: 'OPEN', category: 'DRINKS' })

    expect(fetchMock).toHaveBeenCalledTimes(1)
    const [url, init] = fetchMock.mock.calls[0]
    expect(String(url)).toBe('http://localhost:8080/api/activities?status=OPEN&category=DRINKS')
    expect(init?.method).toBe('GET')
  })

  it('2. createActivity 應送出 POST /api/activities 並回傳 hostCode', async () => {
    const mockResponse = {
      id: 'act-1',
      title: '五十嵐飲料團',
      category: 'DRINKS',
      hostName: '小明',
      status: 'OPEN',
      currentCount: 0,
      createdAt: '2026-12-07T14:00:00Z',
      updatedAt: '2026-12-07T14:00:00Z',
      hostCode: 'H3K8M1',
    }
    fetchMock.mockResolvedValueOnce(createJsonResponse(mockResponse, 201))

    const result = await createActivity({
      title: '五十嵐飲料團',
      category: 'DRINKS',
      hostName: '小明',
      maxCapacity: 20,
    })

    expect(result.hostCode).toBe('H3K8M1')
    const [url, init] = fetchMock.mock.calls[0]
    expect(String(url)).toBe('http://localhost:8080/api/activities')
    expect(init?.method).toBe('POST')
  })

  it('3. getActivityDetail 應送出 GET /api/activities/{activityId}', async () => {
    fetchMock.mockResolvedValueOnce(
      createJsonResponse({
        id: 'act-1',
        title: '羽球臨打',
        category: 'BADMINTON',
        hostName: '小王',
        status: 'OPEN',
        currentCount: 2,
        confirmedCount: 1,
        registrations: [],
        createdAt: '2026-12-07T14:00:00Z',
        updatedAt: '2026-12-07T14:00:00Z',
      }),
    )

    const detail = await getActivityDetail('act-1')
    expect(detail.confirmedCount).toBe(1)
    const [url] = fetchMock.mock.calls[0]
    expect(String(url)).toBe('http://localhost:8080/api/activities/act-1')
  })

  it('4. closeActivity 應帶入 X-Host-Code Header 送出 PATCH', async () => {
    fetchMock.mockResolvedValueOnce(
      createJsonResponse({
        id: 'act-1',
        title: '羽球臨打',
        category: 'BADMINTON',
        hostName: '小王',
        status: 'CLOSED',
        currentCount: 2,
        createdAt: '2026-12-07T14:00:00Z',
        updatedAt: '2026-12-07T15:00:00Z',
      }),
    )

    const result = await closeActivity('act-1', 'H3K8M1')
    expect(result.status).toBe('CLOSED')
    const [url, init] = fetchMock.mock.calls[0]
    expect(String(url)).toBe('http://localhost:8080/api/activities/act-1/close')
    expect(init?.method).toBe('PATCH')
    expect(init?.headers).toMatchObject({ 'X-Host-Code': 'H3K8M1' })
  })

  it('5. createRegistration 應送出 POST 並回傳 cancelCode', async () => {
    fetchMock.mockResolvedValueOnce(
      createJsonResponse(
        {
          id: 'reg-1',
          activityId: 'act-1',
          participantName: '小華',
          quantity: 2,
          note: '微糖去冰',
          confirmed: false,
          createdAt: '2026-12-07T14:10:00Z',
          cancelCode: 'A7B9C2',
        },
        201,
      ),
    )

    const created = await createRegistration('act-1', {
      participantName: '小華',
      quantity: 2,
      note: '微糖去冰',
    })
    expect(created.cancelCode).toBe('A7B9C2')
    const [url, init] = fetchMock.mock.calls[0]
    expect(String(url)).toBe('http://localhost:8080/api/activities/act-1/registrations')
    expect(init?.method).toBe('POST')
  })

  it('6. cancelRegistration 應處理 204 No Content 並帶入 X-Cancel-Code 或 X-Host-Code', async () => {
    fetchMock.mockResolvedValueOnce(new Response(null, { status: 204 }))

    await cancelRegistration('act-1', 'reg-1', { cancelCode: 'A7B9C2' })

    const [url, init] = fetchMock.mock.calls[0]
    expect(String(url)).toBe('http://localhost:8080/api/activities/act-1/registrations/reg-1')
    expect(init?.method).toBe('DELETE')
    expect(init?.headers).toMatchObject({ 'X-Cancel-Code': 'A7B9C2' })
  })

  it('7. confirmRegistration 應帶入 X-Host-Code 並送出 confirmed 狀態', async () => {
    fetchMock.mockResolvedValueOnce(
      createJsonResponse({
        id: 'reg-1',
        activityId: 'act-1',
        participantName: '小華',
        quantity: 2,
        confirmed: true,
        createdAt: '2026-12-07T14:10:00Z',
      }),
    )

    const updated = await confirmRegistration('act-1', 'reg-1', { confirmed: true }, 'H3K8M1')
    expect(updated.confirmed).toBe(true)
    const [url, init] = fetchMock.mock.calls[0]
    expect(String(url)).toBe(
      'http://localhost:8080/api/activities/act-1/registrations/reg-1/confirm',
    )
    expect(init?.method).toBe('PATCH')
    expect(init?.headers).toMatchObject({ 'X-Host-Code': 'H3K8M1' })
  })

  it('8. uploadActivityImages 應使用 FormData 附加多筆 files、帶 X-Host-Code 且不手動設 Content-Type', async () => {
    fetchMock.mockResolvedValueOnce(
      createJsonResponse(
        [
          {
            id: 'img-1',
            activityId: 'act-1',
            originalFilename: 'menu.jpg',
            contentType: 'image/jpeg',
            fileSize: 1024,
            displayOrder: 0,
            url: '/api/activities/act-1/images/img-1',
            createdAt: '2026-12-07T14:20:00Z',
          },
        ],
        201,
      ),
    )

    const file1 = new File(['a'], 'menu1.jpg', { type: 'image/jpeg' })
    const file2 = new File(['b'], 'menu2.png', { type: 'image/png' })
    const uploaded = await uploadActivityImages('act-1', [file1, file2], 'H3K8M1')

    expect(uploaded).toHaveLength(1)
    const [url, init] = fetchMock.mock.calls[0]
    expect(String(url)).toBe('http://localhost:8080/api/activities/act-1/images')
    expect(init?.method).toBe('POST')
    expect(init?.headers).toMatchObject({ 'X-Host-Code': 'H3K8M1' })
    expect(init?.headers).not.toHaveProperty('Content-Type')
    expect(init?.body).toBeInstanceOf(FormData)
    expect((init?.body as FormData).getAll('files')).toHaveLength(2)
  })

  it('9. deleteActivityImage 應帶入 X-Host-Code 並處理 204 No Content', async () => {
    fetchMock.mockResolvedValueOnce(new Response(null, { status: 204 }))

    await deleteActivityImage('act-1', 'img-1', 'H3K8M1')

    const [url, init] = fetchMock.mock.calls[0]
    expect(String(url)).toBe('http://localhost:8080/api/activities/act-1/images/img-1')
    expect(init?.method).toBe('DELETE')
    expect(init?.headers).toMatchObject({ 'X-Host-Code': 'H3K8M1' })
  })

  it('getImageFullUrl 應正確拼接相對路徑並保留完整 URL', () => {
    expect(getImageFullUrl('/api/activities/act-1/images/img-1')).toBe(
      'http://localhost:8080/api/activities/act-1/images/img-1',
    )
    expect(getImageFullUrl('https://cdn.example.com/menu.jpg')).toBe(
      'https://cdn.example.com/menu.jpg',
    )
  })

  it('當後端回傳 ErrorResponse 時應拋出 ApiError 並保留錯誤碼與欄位錯誤', async () => {
    fetchMock.mockResolvedValueOnce(
      createJsonResponse(
        {
          code: 'CAPACITY_EXCEEDED',
          message: '活動名額已滿，無法報名',
          timestamp: '2026-12-07T14:00:00Z',
          fieldErrors: [{ field: 'quantity', message: 'exceeds remaining capacity' }],
        },
        409,
      ),
    )

    try {
      await createRegistration('act-1', { participantName: '小華', quantity: 99 })
      expect.unreachable('應該要拋出 ApiError')
    } catch (error) {
      expect(error).toBeInstanceOf(ApiError)
      const apiError = error as ApiError
      expect(apiError.status).toBe(409)
      expect(apiError.code).toBe('CAPACITY_EXCEEDED')
      expect(getErrorMessage(apiError)).toContain('活動名額已滿，無法報名')
      expect(getErrorMessage(apiError)).toContain('quantity')
    }
  })
})
