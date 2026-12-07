import { apiRequest } from '@/api/client'
import type {
  ActivityCreatedResponse,
  ActivityDetail,
  ActivityImage,
  ActivitySummary,
  CancelRegistrationAuth,
  ConfirmRegistrationRequest,
  CreateActivityRequest,
  CreateRegistrationRequest,
  ListActivitiesParams,
  Registration,
  RegistrationCreatedResponse,
} from '@/types/api'

/**
 * 1. GET /api/activities — 取得活動列表
 */
export function listActivities(params?: ListActivitiesParams): Promise<ActivitySummary[]> {
  return apiRequest<ActivitySummary[]>('/api/activities', {
    method: 'GET',
    query: {
      status: params?.status,
      category: params?.category,
    },
  })
}

/**
 * 2. POST /api/activities — 建立新活動（開團）
 */
export function createActivity(payload: CreateActivityRequest): Promise<ActivityCreatedResponse> {
  return apiRequest<ActivityCreatedResponse>('/api/activities', {
    method: 'POST',
    body: payload,
  })
}

/**
 * 3. GET /api/activities/{activityId} — 取得活動詳情與跟團名單
 */
export function getActivityDetail(activityId: string): Promise<ActivityDetail> {
  return apiRequest<ActivityDetail>(`/api/activities/${encodeURIComponent(activityId)}`, {
    method: 'GET',
  })
}

/**
 * 4. PATCH /api/activities/{activityId}/close — 團主關閉活動
 */
export function closeActivity(activityId: string, hostCode: string): Promise<ActivitySummary> {
  return apiRequest<ActivitySummary>(`/api/activities/${encodeURIComponent(activityId)}/close`, {
    method: 'PATCH',
    headers: {
      'X-Host-Code': hostCode,
    },
  })
}

/**
 * 5. POST /api/activities/{activityId}/registrations — 報名 +1
 */
export function createRegistration(
  activityId: string,
  payload: CreateRegistrationRequest,
): Promise<RegistrationCreatedResponse> {
  return apiRequest<RegistrationCreatedResponse>(
    `/api/activities/${encodeURIComponent(activityId)}/registrations`,
    {
      method: 'POST',
      body: payload,
    },
  )
}

/**
 * 6. DELETE /api/activities/{activityId}/registrations/{registrationId} — 取消 +1 報名
 */
export function cancelRegistration(
  activityId: string,
  registrationId: string,
  auth: CancelRegistrationAuth,
): Promise<void> {
  return apiRequest<void>(
    `/api/activities/${encodeURIComponent(activityId)}/registrations/${encodeURIComponent(registrationId)}`,
    {
      method: 'DELETE',
      headers: {
        'X-Cancel-Code': auth.cancelCode,
        'X-Host-Code': auth.hostCode,
      },
    },
  )
}

/**
 * 7. PATCH /api/activities/{activityId}/registrations/{registrationId}/confirm — 團主確認或取消確認單筆跟團紀錄
 */
export function confirmRegistration(
  activityId: string,
  registrationId: string,
  payload: ConfirmRegistrationRequest,
  hostCode: string,
): Promise<Registration> {
  return apiRequest<Registration>(
    `/api/activities/${encodeURIComponent(activityId)}/registrations/${encodeURIComponent(registrationId)}/confirm`,
    {
      method: 'PATCH',
      headers: {
        'X-Host-Code': hostCode,
      },
      body: payload,
    },
  )
}

/**
 * 8. POST /api/activities/{activityId}/images — 團主上傳活動多張菜單圖片
 */
export function uploadActivityImages(
  activityId: string,
  files: File[],
  hostCode: string,
): Promise<ActivityImage[]> {
  const formData = new FormData()
  for (const file of files) {
    formData.append('files', file)
  }

  return apiRequest<ActivityImage[]>(
    `/api/activities/${encodeURIComponent(activityId)}/images`,
    {
      method: 'POST',
      headers: {
        'X-Host-Code': hostCode,
      },
      body: formData,
    },
  )
}

/**
 * 9. DELETE /api/activities/{activityId}/images/{imageId} — 團主刪除活動圖片
 */
export function deleteActivityImage(
  activityId: string,
  imageId: string,
  hostCode: string,
): Promise<void> {
  return apiRequest<void>(
    `/api/activities/${encodeURIComponent(activityId)}/images/${encodeURIComponent(imageId)}`,
    {
      method: 'DELETE',
      headers: {
        'X-Host-Code': hostCode,
      },
    },
  )
}
