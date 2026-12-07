import { describe, expect, it } from 'vitest'
import {
  formatFileSize,
  MAX_IMAGE_FILE_SIZE_BYTES,
  validateImageFiles,
} from '@/utils/image'

function createMockFile(name: string, size: number, type: string): File {
  const file = new File(['x'], name, { type })
  Object.defineProperty(file, 'size', { value: size })
  return file
}

describe('image 驗證工具函式', () => {
  it('應接受合法 JPEG/PNG/WebP/GIF 且在 5MB 與 5 張上限內的檔案', () => {
    const files = [
      createMockFile('menu1.jpg', 1024, 'image/jpeg'),
      createMockFile('menu2.png', 2048, 'image/png'),
      createMockFile('menu3.webp', 3072, 'image/webp'),
    ]

    const result = validateImageFiles(files, 1)
    expect(result.validFiles).toHaveLength(3)
    expect(result.errors).toHaveLength(0)
  })

  it('應拒絕空檔、非圖片格式與超過 5MB 的檔案', () => {
    const files = [
      createMockFile('empty.jpg', 0, 'image/jpeg'),
      createMockFile('doc.pdf', 1024, 'application/pdf'),
      createMockFile('huge.png', MAX_IMAGE_FILE_SIZE_BYTES + 1, 'image/png'),
      createMockFile('ok.gif', 512, 'image/gif'),
    ]

    const result = validateImageFiles(files, 0)
    expect(result.validFiles).toHaveLength(1)
    expect(result.validFiles[0].name).toBe('ok.gif')
    expect(result.errors).toHaveLength(3)
  })

  it('應在超過單活動 5 張上限時截斷並回報錯誤', () => {
    const files = [
      createMockFile('a.jpg', 100, 'image/jpeg'),
      createMockFile('b.jpg', 100, 'image/jpeg'),
      createMockFile('c.jpg', 100, 'image/jpeg'),
    ]

    const result = validateImageFiles(files, 4)
    expect(result.validFiles).toHaveLength(1)
    expect(result.validFiles[0].name).toBe('a.jpg')
    expect(result.errors[0]).toContain('最多 5 張上限')
  })

  it('應正確格式化檔案大小', () => {
    expect(formatFileSize(512)).toBe('512 B')
    expect(formatFileSize(2048)).toBe('2.0 KB')
    expect(formatFileSize(2 * 1024 * 1024)).toBe('2.00 MB')
  })
})
