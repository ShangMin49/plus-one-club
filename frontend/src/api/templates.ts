import { apiRequest } from '@/api/client'
import type {
  ActivityTemplate,
  ActivityTemplateCreatedResponse,
  CreateTemplateRequest,
  ListTemplatesParams,
  TemplateAuth,
  TemplateConfigResponse,
  TemplateImage,
} from '@/types/api'

function buildTemplateAuthHeaders(auth?: TemplateAuth): Record<string, string | undefined> {
  return {
    'X-Admin-Code': auth?.adminCode,
    'X-Template-Code': auth?.templateCode,
  }
}

/**
 * 1. GET /api/templates/config — 取得範本建立權限模式設定
 */
export function getTemplateConfig(): Promise<TemplateConfigResponse> {
  return apiRequest<TemplateConfigResponse>('/api/templates/config', {
    method: 'GET',
  })
}

/**
 * 2. GET /api/templates — 取得團購範本列表
 */
export function listTemplates(params?: ListTemplatesParams): Promise<ActivityTemplate[]> {
  return apiRequest<ActivityTemplate[]>('/api/templates', {
    method: 'GET',
    query: {
      category: params?.category,
    },
  })
}

/**
 * 3. GET /api/templates/{templateId} — 取得單一團購範本詳情
 */
export function getTemplate(templateId: string): Promise<ActivityTemplate> {
  return apiRequest<ActivityTemplate>(`/api/templates/${encodeURIComponent(templateId)}`, {
    method: 'GET',
  })
}

/**
 * 4. POST /api/templates — 建立團購範本
 */
export function createTemplate(
  payload: CreateTemplateRequest,
  auth?: TemplateAuth,
): Promise<ActivityTemplateCreatedResponse> {
  return apiRequest<ActivityTemplateCreatedResponse>('/api/templates', {
    method: 'POST',
    headers: buildTemplateAuthHeaders(auth),
    body: payload,
  })
}

/**
 * 5. PUT /api/templates/{templateId} — 更新團購範本
 */
export function updateTemplate(
  templateId: string,
  payload: CreateTemplateRequest,
  auth?: TemplateAuth,
): Promise<ActivityTemplate> {
  return apiRequest<ActivityTemplate>(`/api/templates/${encodeURIComponent(templateId)}`, {
    method: 'PUT',
    headers: buildTemplateAuthHeaders(auth),
    body: payload,
  })
}

/**
 * 6. DELETE /api/templates/{templateId} — 刪除團購範本
 */
export function deleteTemplate(templateId: string, auth?: TemplateAuth): Promise<void> {
  return apiRequest<void>(`/api/templates/${encodeURIComponent(templateId)}`, {
    method: 'DELETE',
    headers: buildTemplateAuthHeaders(auth),
  })
}

/**
 * 7. POST /api/templates/{templateId}/images — 上傳範本預設菜單圖片
 */
export function uploadTemplateImages(
  templateId: string,
  files: File[],
  auth?: TemplateAuth,
): Promise<TemplateImage[]> {
  const formData = new FormData()
  for (const file of files) {
    formData.append('files', file)
  }

  return apiRequest<TemplateImage[]>(
    `/api/templates/${encodeURIComponent(templateId)}/images`,
    {
      method: 'POST',
      headers: buildTemplateAuthHeaders(auth),
      body: formData,
    },
  )
}

/**
 * 8. DELETE /api/templates/{templateId}/images/{imageId} — 刪除範本菜單圖片
 */
export function deleteTemplateImage(
  templateId: string,
  imageId: string,
  auth?: TemplateAuth,
): Promise<void> {
  return apiRequest<void>(
    `/api/templates/${encodeURIComponent(templateId)}/images/${encodeURIComponent(imageId)}`,
    {
      method: 'DELETE',
      headers: buildTemplateAuthHeaders(auth),
    },
  )
}
