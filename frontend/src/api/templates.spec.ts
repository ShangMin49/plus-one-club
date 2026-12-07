import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import {
  createTemplate,
  deleteTemplate,
  deleteTemplateImage,
  getTemplate,
  getTemplateConfig,
  listTemplates,
  updateTemplate,
  uploadTemplateImages,
} from '@/api'

function createJsonResponse(body: unknown, status = 200): Response {
  return new Response(JSON.stringify(body), {
    status,
    headers: { 'Content-Type': 'application/json' },
  })
}

describe('templates API client（8 支合約端點）', () => {
  const fetchMock = vi.fn<typeof fetch>()

  beforeEach(() => {
    fetchMock.mockReset()
    vi.stubGlobal('fetch', fetchMock)
  })

  afterEach(() => {
    vi.unstubAllGlobals()
  })

  it('1. getTemplateConfig 應呼叫 GET /api/templates/config', async () => {
    fetchMock.mockResolvedValueOnce(createJsonResponse({ creationMode: 'ADMIN_ONLY' }))

    const config = await getTemplateConfig()
    expect(config.creationMode).toBe('ADMIN_ONLY')
    expect(String(fetchMock.mock.calls[0][0])).toBe('http://localhost:8080/api/templates/config')
  })

  it('2. listTemplates 應支援 category query 篩選', async () => {
    fetchMock.mockResolvedValueOnce(createJsonResponse([]))

    await listTemplates({ category: 'DRINKS' })
    expect(String(fetchMock.mock.calls[0][0])).toBe(
      'http://localhost:8080/api/templates?category=DRINKS',
    )
  })

  it('3. getTemplate 應呼叫 GET /api/templates/{templateId}', async () => {
    fetchMock.mockResolvedValueOnce(
      createJsonResponse({
        id: 'tpl-1',
        name: '五十嵐',
        title: '週五五十嵐',
        category: 'DRINKS',
        images: [],
        createdAt: '2026-12-07T14:00:00Z',
        updatedAt: '2026-12-07T14:00:00Z',
      }),
    )

    const tpl = await getTemplate('tpl-1')
    expect(tpl.id).toBe('tpl-1')
    expect(String(fetchMock.mock.calls[0][0])).toBe('http://localhost:8080/api/templates/tpl-1')
  })

  it('4. createTemplate 應帶入 X-Admin-Code 並回傳建立結果', async () => {
    fetchMock.mockResolvedValueOnce(
      createJsonResponse(
        {
          id: 'tpl-1',
          name: '五十嵐',
          title: '週五五十嵐',
          category: 'DRINKS',
          images: [],
          manageCode: 'T9P4K2',
          createdAt: '2026-12-07T14:00:00Z',
          updatedAt: '2026-12-07T14:00:00Z',
        },
        201,
      ),
    )

    const created = await createTemplate(
      { name: '五十嵐', title: '週五五十嵐', category: 'DRINKS' },
      { adminCode: 'ADMIN123' },
    )
    expect(created.manageCode).toBe('T9P4K2')
    const [url, init] = fetchMock.mock.calls[0]
    expect(String(url)).toBe('http://localhost:8080/api/templates')
    expect(init?.method).toBe('POST')
    expect(init?.headers).toMatchObject({ 'X-Admin-Code': 'ADMIN123' })
  })

  it('5. updateTemplate 應送出 PUT 並帶入 X-Template-Code', async () => {
    fetchMock.mockResolvedValueOnce(
      createJsonResponse({
        id: 'tpl-1',
        name: '五十嵐更新版',
        title: '週五五十嵐',
        category: 'DRINKS',
        images: [],
        createdAt: '2026-12-07T14:00:00Z',
        updatedAt: '2026-12-07T15:00:00Z',
      }),
    )

    const updated = await updateTemplate(
      'tpl-1',
      { name: '五十嵐更新版', title: '週五五十嵐', category: 'DRINKS' },
      { templateCode: 'T9P4K2' },
    )
    expect(updated.name).toBe('五十嵐更新版')
    const [url, init] = fetchMock.mock.calls[0]
    expect(String(url)).toBe('http://localhost:8080/api/templates/tpl-1')
    expect(init?.method).toBe('PUT')
    expect(init?.headers).toMatchObject({ 'X-Template-Code': 'T9P4K2' })
  })

  it('6. deleteTemplate 應送出 DELETE 並處理 204', async () => {
    fetchMock.mockResolvedValueOnce(new Response(null, { status: 204 }))

    await deleteTemplate('tpl-1', { adminCode: 'ADMIN123' })
    const [url, init] = fetchMock.mock.calls[0]
    expect(String(url)).toBe('http://localhost:8080/api/templates/tpl-1')
    expect(init?.method).toBe('DELETE')
    expect(init?.headers).toMatchObject({ 'X-Admin-Code': 'ADMIN123' })
  })

  it('7. uploadTemplateImages 應以 FormData 上傳多檔且不手動設 Content-Type', async () => {
    fetchMock.mockResolvedValueOnce(
      createJsonResponse(
        [
          {
            id: 'timg-1',
            templateId: 'tpl-1',
            originalFilename: 'menu.jpg',
            contentType: 'image/jpeg',
            fileSize: 1024,
            displayOrder: 0,
            url: '/api/templates/tpl-1/images/timg-1',
            createdAt: '2026-12-07T14:00:00Z',
          },
        ],
        201,
      ),
    )

    const files = [new File(['a'], 'menu.jpg', { type: 'image/jpeg' })]
    const result = await uploadTemplateImages('tpl-1', files, { templateCode: 'T9P4K2' })
    expect(result).toHaveLength(1)
    const [url, init] = fetchMock.mock.calls[0]
    expect(String(url)).toBe('http://localhost:8080/api/templates/tpl-1/images')
    expect(init?.method).toBe('POST')
    expect(init?.headers).toMatchObject({ 'X-Template-Code': 'T9P4K2' })
    expect(init?.headers).not.toHaveProperty('Content-Type')
    expect(init?.body).toBeInstanceOf(FormData)
  })

  it('8. deleteTemplateImage 應送出 DELETE 並處理 204', async () => {
    fetchMock.mockResolvedValueOnce(new Response(null, { status: 204 }))

    await deleteTemplateImage('tpl-1', 'timg-1', { adminCode: 'ADMIN123' })
    const [url, init] = fetchMock.mock.calls[0]
    expect(String(url)).toBe('http://localhost:8080/api/templates/tpl-1/images/timg-1')
    expect(init?.method).toBe('DELETE')
    expect(init?.headers).toMatchObject({ 'X-Admin-Code': 'ADMIN123' })
  })
})
