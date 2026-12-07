/**
 * 活動圖片上傳前端預檢與格式化工具
 */

export const MAX_IMAGES_PER_ACTIVITY = 5
export const MAX_IMAGE_FILE_SIZE_BYTES = 5 * 1024 * 1024 // 5 MB

export const ALLOWED_IMAGE_MIME_TYPES: readonly string[] = [
  'image/jpeg',
  'image/png',
  'image/webp',
  'image/gif',
] as const

export const IMAGE_ACCEPT_ATTRIBUTE = ALLOWED_IMAGE_MIME_TYPES.join(',')

export interface ImageValidationResult {
  validFiles: File[]
  errors: string[]
}

export function validateImageFiles(
  incomingFiles: File[],
  currentTotalCount: number,
): ImageValidationResult {
  const validFiles: File[] = []
  const errors: string[] = []
  const remainingSlots = Math.max(0, MAX_IMAGES_PER_ACTIVITY - currentTotalCount)

  if (remainingSlots === 0 && incomingFiles.length > 0) {
    errors.push(`單一活動最多只能上傳 ${MAX_IMAGES_PER_ACTIVITY} 張圖片`)
    return { validFiles, errors }
  }

  for (const file of incomingFiles) {
    if (file.size === 0) {
      errors.push(`「${file.name}」為空檔案，無法上傳`)
      continue
    }
    if (!ALLOWED_IMAGE_MIME_TYPES.includes(file.type)) {
      errors.push(`「${file.name}」格式不支援，僅接受 JPEG、PNG、WebP 或 GIF`)
      continue
    }
    if (file.size > MAX_IMAGE_FILE_SIZE_BYTES) {
      errors.push(`「${file.name}」超過 5 MB 上限，請壓縮後再上傳`)
      continue
    }
    if (validFiles.length >= remainingSlots) {
      errors.push(`已達單一活動最多 ${MAX_IMAGES_PER_ACTIVITY} 張上限，部分圖片未加入`)
      break
    }
    validFiles.push(file)
  }

  return { validFiles, errors }
}

export function formatFileSize(bytes: number): string {
  if (bytes < 1024) {
    return `${bytes} B`
  }
  if (bytes < 1024 * 1024) {
    return `${(bytes / 1024).toFixed(1)} KB`
  }
  return `${(bytes / (1024 * 1024)).toFixed(2)} MB`
}
