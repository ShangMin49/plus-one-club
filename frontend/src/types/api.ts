/**
 * 與 docs/openapi.yaml 100% 對應的 API 型別定義
 */

export type ActivityCategory = 'DINING' | 'MEAL' | 'BADMINTON' | 'GROUP_BUY' | 'DRINKS' | 'OTHER'

export type ActivityStatus = 'OPEN' | 'CLOSED'

export type TemplateCreationMode = 'ADMIN_ONLY' | 'OPEN'

export type ErrorCode =
  | 'VALIDATION_ERROR'
  | 'ACTIVITY_NOT_FOUND'
  | 'REGISTRATION_NOT_FOUND'
  | 'TEMPLATE_NOT_FOUND'
  | 'DUPLICATE_OPEN_ACTIVITY'
  | 'IMAGE_NOT_FOUND'
  | 'INVALID_IMAGE_FILE'
  | 'IMAGE_LIMIT_EXCEEDED'
  | 'FILE_TOO_LARGE'
  | 'ACTIVITY_CLOSED'
  | 'CAPACITY_EXCEEDED'
  | 'INVALID_AUTH_CODE'
  | 'INVALID_ADMIN_CODE'
  | 'INTERNAL_ERROR'

export interface CreateActivityRequest {
  title: string
  category: ActivityCategory
  description?: string | null
  hostName: string
  maxCapacity?: number | null
  deadline?: string | null
  templateId?: string | null
  forceCreate?: boolean
}

export interface DisplayImage {
  id: string
  originalFilename: string
  url: string
}

export interface ActivityImage extends DisplayImage {
  activityId: string
  contentType: string
  fileSize: number
  displayOrder: number
  createdAt: string
}

export interface ActivitySummary {
  id: string
  title: string
  category: ActivityCategory
  description?: string | null
  hostName: string
  maxCapacity?: number | null
  deadline?: string | null
  status: ActivityStatus
  currentCount: number
  imageCount: number
  templateId?: string | null
  createdAt: string
  updatedAt: string
}

export interface ActivityCreatedResponse extends ActivitySummary {
  hostCode: string
}

export interface Registration {
  id: string
  activityId: string
  participantName: string
  quantity: number
  note?: string | null
  confirmed: boolean
  createdAt: string
}

export interface ActivityDetail extends ActivitySummary {
  confirmedCount: number
  registrations: Registration[]
  images: ActivityImage[]
}

export interface CreateRegistrationRequest {
  participantName: string
  quantity: number
  note?: string | null
}

export interface RegistrationCreatedResponse extends Registration {
  cancelCode: string
}

export interface ConfirmRegistrationRequest {
  confirmed: boolean
}

export interface TemplateConfigResponse {
  creationMode: TemplateCreationMode
}

export interface CreateTemplateRequest {
  name: string
  title: string
  category: ActivityCategory
  description?: string | null
  defaultMaxCapacity?: number | null
}

export interface TemplateImage extends DisplayImage {
  templateId: string
  contentType: string
  fileSize: number
  displayOrder: number
  createdAt: string
}

export interface ActivityTemplate {
  id: string
  name: string
  title: string
  category: ActivityCategory
  description?: string | null
  defaultMaxCapacity?: number | null
  activeActivityId?: string | null
  images: TemplateImage[]
  createdAt: string
  updatedAt: string
}

export interface ActivityTemplateCreatedResponse extends ActivityTemplate {
  manageCode?: string | null
}

export interface FieldError {
  field: string
  message: string
}

export interface ErrorResponse {
  code: ErrorCode
  message: string
  timestamp: string
  fieldErrors?: FieldError[] | null
}

export interface ListActivitiesParams {
  status?: ActivityStatus
  category?: ActivityCategory
}

export interface ListTemplatesParams {
  category?: ActivityCategory
}

export interface CancelRegistrationAuth {
  cancelCode?: string
  hostCode?: string
}

export interface TemplateAuth {
  adminCode?: string
  templateCode?: string
}
