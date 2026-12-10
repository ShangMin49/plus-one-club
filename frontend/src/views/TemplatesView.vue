<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { RouterLink } from 'vue-router'
import {
  createTemplate,
  deleteTemplate,
  deleteTemplateImage,
  getErrorMessage,
  getImageFullUrl,
  getTemplateConfig,
  listTemplates,
  updateTemplate,
  uploadTemplateImages,
} from '@/api'
import CategoryBadge from '@/components/CategoryBadge.vue'
import CodeModal from '@/components/CodeModal.vue'
import ImageLightbox from '@/components/ImageLightbox.vue'
import ImageUploader from '@/components/ImageUploader.vue'
import type {
  ActivityCategory,
  ActivityTemplate,
  TemplateAuth,
  TemplateCreationMode,
  TemplateImage,
} from '@/types/api'
import { CATEGORY_OPTIONS } from '@/utils/format'
import {
  getAdminCode,
  getAllTemplateManageCodes,
  removeAdminCode,
  removeTemplateManageCode,
  saveAdminCode,
  saveTemplateManageCode,
} from '@/utils/storage'

const creationMode = ref<TemplateCreationMode>('ADMIN_ONLY')
const selectedCategory = ref<ActivityCategory | 'ALL'>('ALL')
const templates = ref<ActivityTemplate[]>([])
const loading = ref(false)
const loadError = ref<string | null>(null)

const adminCode = ref<string | null>(null)
const adminCodeInput = ref('')
const savedManageCodes = ref<Record<string, string>>({})

const manualCodeTargetId = ref<string | null>(null)
const manualCodeInput = ref('')

const feedbackSuccess = ref<string | null>(null)
const feedbackError = ref<string | null>(null)

// 新增 / 編輯表單狀態
const showForm = ref(false)
const editingTemplate = ref<ActivityTemplate | null>(null)
const formName = ref('')
const formTitle = ref('')
const formCategory = ref<ActivityCategory>('DRINKS')
const formDescription = ref('')
const formMaxCapacity = ref('')
const formPendingFiles = ref<File[]>([])
const formSubmitting = ref(false)
const formError = ref<string | null>(null)
const deletingImageId = ref<string | null>(null)
const busyTemplateId = ref<string | null>(null)

// 一次性 manageCode Modal（OPEN 模式建立成功時顯示）
const showManageCodeModal = ref(false)
const latestManageCode = ref('')
const manageCodeWarning = ref<string | null>(null)

// 燈箱狀態
const lightboxOpen = ref(false)
const lightboxImages = ref<TemplateImage[]>([])
const lightboxIndex = ref(0)

const canCreateTemplate = computed(
  () => creationMode.value === 'OPEN' || Boolean(adminCode.value),
)

function clearFeedback(): void {
  feedbackSuccess.value = null
  feedbackError.value = null
}

function syncCodes(): void {
  adminCode.value = getAdminCode()
  savedManageCodes.value = getAllTemplateManageCodes()
}

function canManageTemplate(templateId: string): boolean {
  if (adminCode.value) {
    return true
  }
  return creationMode.value === 'OPEN' && Boolean(savedManageCodes.value[templateId])
}

function resolveTemplateAuth(templateId?: string): TemplateAuth {
  return {
    adminCode: adminCode.value ?? undefined,
    templateCode: templateId ? savedManageCodes.value[templateId] : undefined,
  }
}

async function fetchConfigAndTemplates(): Promise<void> {
  loading.value = true
  loadError.value = null
  try {
    const [config, list] = await Promise.all([
      getTemplateConfig(),
      listTemplates({
        category: selectedCategory.value === 'ALL' ? undefined : selectedCategory.value,
      }),
    ])
    creationMode.value = config.creationMode
    templates.value = list
  } catch (error) {
    loadError.value = getErrorMessage(error, '無法載入團購範本，請稍後再試')
  } finally {
    loading.value = false
  }
}

async function fetchTemplatesOnly(): Promise<void> {
  loading.value = true
  loadError.value = null
  try {
    templates.value = await listTemplates({
      category: selectedCategory.value === 'ALL' ? undefined : selectedCategory.value,
    })
  } catch (error) {
    loadError.value = getErrorMessage(error, '無法載入團購範本，請稍後再試')
  } finally {
    loading.value = false
  }
}

function handleApplyAdminCode(): void {
  clearFeedback()
  const trimmed = adminCodeInput.value.trim()
  if (!trimmed) {
    return
  }
  saveAdminCode(trimmed)
  adminCode.value = trimmed
  adminCodeInput.value = ''
  feedbackSuccess.value = '已載入管理者驗證碼（僅保存於本次瀏覽器工作階段）。'
}

function handleClearAdminCode(): void {
  clearFeedback()
  removeAdminCode()
  adminCode.value = null
  feedbackSuccess.value = '已清除管理者驗證碼。'
}

function openManualCodeInput(templateId: string): void {
  manualCodeTargetId.value = templateId
  manualCodeInput.value = ''
}

function saveManualTemplateCode(templateId: string): void {
  const normalized = manualCodeInput.value.trim().toUpperCase()
  if (!normalized) {
    return
  }
  saveTemplateManageCode(templateId, normalized)
  savedManageCodes.value = getAllTemplateManageCodes()
  manualCodeTargetId.value = null
  manualCodeInput.value = ''
  feedbackSuccess.value = '已載入範本管理碼，現在可編輯、刪除或管理此範本圖片。'
}

function openCreateForm(): void {
  clearFeedback()
  editingTemplate.value = null
  formName.value = ''
  formTitle.value = ''
  formCategory.value = 'DRINKS'
  formDescription.value = ''
  formMaxCapacity.value = ''
  formPendingFiles.value = []
  formError.value = null
  showForm.value = true
}

function openEditForm(template: ActivityTemplate): void {
  clearFeedback()
  editingTemplate.value = template
  formName.value = template.name
  formTitle.value = template.title
  formCategory.value = template.category
  formDescription.value = template.description ?? ''
  formMaxCapacity.value =
    template.defaultMaxCapacity !== null && template.defaultMaxCapacity !== undefined
      ? String(template.defaultMaxCapacity)
      : ''
  formPendingFiles.value = []
  formError.value = null
  showForm.value = true
}

function closeForm(): void {
  showForm.value = false
  editingTemplate.value = null
  formPendingFiles.value = []
  formError.value = null
}

async function handleSubmitForm(): Promise<void> {
  formError.value = null
  clearFeedback()

  const trimmedName = formName.value.trim()
  const trimmedTitle = formTitle.value.trim()
  const trimmedDesc = formDescription.value.trim()
  const trimmedCap = formMaxCapacity.value.trim()

  if (!trimmedName) {
    formError.value = '請輸入範本名稱'
    return
  }
  if (!trimmedTitle) {
    formError.value = '請輸入預設活動標題'
    return
  }

  let parsedCapacity: number | null = null
  if (trimmedCap !== '') {
    const num = Number(trimmedCap)
    if (!Number.isInteger(num) || num < 1) {
      formError.value = '預設名額上限須為大於等於 1 的整數，或留空代表無上限'
      return
    }
    parsedCapacity = num
  }

  const payload = {
    name: trimmedName,
    title: trimmedTitle,
    category: formCategory.value,
    description: trimmedDesc.length > 0 ? trimmedDesc : null,
    defaultMaxCapacity: parsedCapacity,
  }

  formSubmitting.value = true
  try {
    if (editingTemplate.value) {
      const targetId = editingTemplate.value.id
      const auth = resolveTemplateAuth(targetId)
      await updateTemplate(targetId, payload, auth)

      if (formPendingFiles.value.length > 0) {
        await uploadTemplateImages(targetId, formPendingFiles.value, auth)
      }

      feedbackSuccess.value = `已更新團購範本「${trimmedName}」。`
      closeForm()
      await fetchTemplatesOnly()
    } else {
      const created = await createTemplate(payload, {
        adminCode: adminCode.value ?? undefined,
      })

      if (created.manageCode) {
        saveTemplateManageCode(created.id, created.manageCode)
        savedManageCodes.value = getAllTemplateManageCodes()
      }

      manageCodeWarning.value = null
      if (formPendingFiles.value.length > 0) {
        try {
          await uploadTemplateImages(created.id, formPendingFiles.value, {
            adminCode: adminCode.value ?? undefined,
            templateCode: created.manageCode ?? undefined,
          })
        } catch (uploadError) {
          manageCodeWarning.value = `範本已建立，但圖片上傳失敗（${getErrorMessage(uploadError, '請稍後再試')}），您可在編輯範本中補傳。`
        }
      }

      if (created.manageCode) {
        latestManageCode.value = created.manageCode
        showManageCodeModal.value = true
      } else {
        feedbackSuccess.value = `已建立團購範本「${created.name}」。`
      }

      closeForm()
      await fetchTemplatesOnly()
    }
  } catch (error) {
    formError.value = getErrorMessage(error, '儲存範本失敗，請檢查欄位或驗證碼是否正確')
  } finally {
    formSubmitting.value = false
  }
}

async function handleDeleteExistingImage(image: TemplateImage): Promise<void> {
  if (!editingTemplate.value) {
    return
  }
  formError.value = null
  deletingImageId.value = image.id
  try {
    const auth = resolveTemplateAuth(editingTemplate.value.id)
    await deleteTemplateImage(editingTemplate.value.id, image.id, auth)
    editingTemplate.value = {
      ...editingTemplate.value,
      images: editingTemplate.value.images.filter((item) => item.id !== image.id),
    }
    await fetchTemplatesOnly()
  } catch (error) {
    formError.value = getErrorMessage(error, '刪除範本圖片失敗，請確認驗證碼')
  } finally {
    deletingImageId.value = null
  }
}

async function handleDeleteTemplate(template: ActivityTemplate): Promise<void> {
  clearFeedback()
  busyTemplateId.value = template.id
  try {
    await deleteTemplate(template.id, resolveTemplateAuth(template.id))
    removeTemplateManageCode(template.id)
    savedManageCodes.value = getAllTemplateManageCodes()
    feedbackSuccess.value = `已刪除團購範本「${template.name}」（既有歷史活動不受影響）。`
    await fetchTemplatesOnly()
  } catch (error) {
    feedbackError.value = getErrorMessage(error, '刪除範本失敗，請確認驗證碼是否正確')
  } finally {
    busyTemplateId.value = null
  }
}

function openLightbox(images: TemplateImage[], index: number): void {
  lightboxImages.value = images
  lightboxIndex.value = index
  lightboxOpen.value = true
}

watch(selectedCategory, () => {
  void fetchTemplatesOnly()
})

onMounted(() => {
  syncCodes()
  void fetchConfigAndTemplates()
})
</script>

<template>
  <div class="space-y-6">
    <!-- 頂部標題與新增按鈕 -->
    <section class="flex flex-col sm:flex-row sm:items-end justify-between gap-4">
      <div>
        <h1 class="text-2xl sm:text-3xl font-bold tracking-tight text-ink">團購範本</h1>
        <p class="mt-1.5 text-sm text-muted">
          預先維護常訂店家與菜單圖片，一鍵快速開團並自動檢查是否已有進行中的同款團購。
        </p>
      </div>

      <button
        v-if="canCreateTemplate"
        type="button"
        class="self-start sm:self-auto inline-flex items-center gap-1.5 rounded-full bg-sage px-5 py-2 text-sm font-semibold text-cream shadow-xs hover:bg-sage-hover transition-colors cursor-pointer"
        @click="openCreateForm"
      >
        <span>+</span>
        <span>新增團購範本</span>
      </button>
    </section>

    <!-- 權限模式與管理者驗證區塊 -->
    <section class="rounded-3xl border border-warm-border bg-cream p-5 shadow-xs space-y-3">
      <div class="flex flex-wrap items-center justify-between gap-2">
        <div class="flex flex-wrap items-center gap-2">
          <span
            class="inline-flex items-center rounded-full px-3 py-0.5 text-xs font-semibold"
            :class="
              creationMode === 'ADMIN_ONLY'
                ? 'bg-sage-mist text-ink'
                : 'bg-moss-bg text-moss'
            "
          >
            {{ creationMode === 'ADMIN_ONLY' ? '僅限管理者建立模式' : '開放社群建立模式' }}
          </span>
          <p class="text-xs text-muted">
            {{
              creationMode === 'ADMIN_ONLY'
                ? '請輸入管理者驗證碼（X-Admin-Code）以新增、編輯或刪除範本。'
                : '所有人皆可直接建立範本；您也可選填管理者驗證碼以管理全部範本。'
            }}
          </p>
        </div>
        <span
          v-if="adminCode"
          class="inline-flex items-center gap-2 text-xs font-semibold text-sage-hover"
        >
          <span>管理者模式已啟用</span>
          <button
            type="button"
            class="rounded-full border border-warm-border bg-cream px-3 py-1 text-xs font-medium text-muted hover:bg-sage-mist/50 cursor-pointer"
            @click="handleClearAdminCode"
          >
            離開管理模式
          </button>
        </span>
      </div>

      <form
        v-if="!adminCode"
        class="flex flex-col sm:flex-row gap-2.5"
        @submit.prevent="handleApplyAdminCode"
      >
        <input
          v-model="adminCodeInput"
          type="password"
          placeholder="輸入管理者驗證碼（僅存於本次分頁工作階段）"
          class="flex-1 rounded-full border border-warm-border bg-oat/50 px-4 py-2 text-sm text-ink placeholder:text-subtle focus:bg-cream focus:border-sage focus:outline-none focus:ring-2 focus:ring-sage-soft/50"
        />
        <button
          type="submit"
          class="rounded-full bg-ink px-5 py-2 text-sm font-semibold text-cream hover:bg-ink/90 transition-colors cursor-pointer"
        >
          管理者驗證
        </button>
      </form>
    </section>

    <!-- 回饋訊息 -->
    <div
      v-if="feedbackError"
      class="rounded-2xl border border-terracotta-border bg-terracotta-bg px-4 py-3 text-sm text-terracotta"
      role="alert"
    >
      {{ feedbackError }}
    </div>
    <div
      v-if="feedbackSuccess"
      class="rounded-2xl border border-moss-border bg-moss-bg px-4 py-3 text-sm text-moss font-medium"
      role="status"
    >
      {{ feedbackSuccess }}
    </div>

    <!-- 新增 / 編輯範本表單 -->
    <section
      v-if="showForm"
      class="rounded-3xl border border-sage-soft bg-cream p-6 shadow-sm space-y-4"
    >
      <div class="flex items-center justify-between gap-2">
        <h2 class="text-lg font-bold text-ink">
          {{ editingTemplate ? `編輯範本：${editingTemplate.name}` : '新增團購範本' }}
        </h2>
        <button
          type="button"
          class="text-xs font-medium text-muted hover:text-ink cursor-pointer"
          @click="closeForm"
        >
          取消關閉
        </button>
      </div>

      <form
        class="space-y-4"
        novalidate
        @submit.prevent="handleSubmitForm"
      >
        <div class="grid grid-cols-1 sm:grid-cols-2 gap-4">
          <div>
            <label
              for="template-name"
              class="block text-sm font-medium text-ink mb-1.5"
            >
              範本名稱 <span class="text-terracotta">*</span>
            </label>
            <input
              id="template-name"
              v-model="formName"
              type="text"
              maxlength="80"
              placeholder="例如：五十嵐飲料團"
              class="w-full rounded-2xl border border-warm-border bg-oat/50 px-4 py-2.5 text-sm text-ink focus:bg-cream focus:border-sage focus:outline-none focus:ring-2 focus:ring-sage-soft/50"
              :disabled="formSubmitting"
            />
          </div>

          <div>
            <label
              for="template-category"
              class="block text-sm font-medium text-ink mb-1.5"
            >
              分類 <span class="text-terracotta">*</span>
            </label>
            <select
              id="template-category"
              v-model="formCategory"
              class="w-full rounded-2xl border border-warm-border bg-oat/50 px-4 py-2.5 text-sm text-ink focus:bg-cream focus:border-sage focus:outline-none focus:ring-2 focus:ring-sage-soft/50"
              :disabled="formSubmitting"
            >
              <option
                v-for="cat in CATEGORY_OPTIONS"
                :key="cat.value"
                :value="cat.value"
              >
                {{ cat.label }}
              </option>
            </select>
          </div>
        </div>

        <div class="grid grid-cols-1 sm:grid-cols-3 gap-4">
          <div class="sm:col-span-2">
            <label
              for="template-title"
              class="block text-sm font-medium text-ink mb-1.5"
            >
              預設活動標題 <span class="text-terracotta">*</span>
            </label>
            <input
              id="template-title"
              v-model="formTitle"
              type="text"
              maxlength="100"
              placeholder="例如：週五下午茶：五十嵐手搖飲"
              class="w-full rounded-2xl border border-warm-border bg-oat/50 px-4 py-2.5 text-sm text-ink focus:bg-cream focus:border-sage focus:outline-none focus:ring-2 focus:ring-sage-soft/50"
              :disabled="formSubmitting"
            />
          </div>

          <div>
            <label
              for="template-capacity"
              class="block text-sm font-medium text-ink mb-1.5"
            >
              預設上限（選填）
            </label>
            <input
              id="template-capacity"
              v-model="formMaxCapacity"
              type="number"
              min="1"
              placeholder="留空代表無上限"
              class="w-full rounded-2xl border border-warm-border bg-oat/50 px-4 py-2.5 text-sm text-ink focus:bg-cream focus:border-sage focus:outline-none focus:ring-2 focus:ring-sage-soft/50"
              :disabled="formSubmitting"
            />
          </div>
        </div>

        <div>
          <label
            for="template-description"
            class="block text-sm font-medium text-ink mb-1.5"
          >
            預設說明（選填）
          </label>
          <textarea
            id="template-description"
            v-model="formDescription"
            rows="3"
            maxlength="1000"
            placeholder="例如：請備註甜度冰塊，14:30 準時結單！"
            class="w-full rounded-2xl border border-warm-border bg-oat/50 px-4 py-2.5 text-sm text-ink focus:bg-cream focus:border-sage focus:outline-none focus:ring-2 focus:ring-sage-soft/50"
            :disabled="formSubmitting"
          />
        </div>

        <!-- 編輯模式：顯示既有菜單圖 -->
        <div
          v-if="editingTemplate && editingTemplate.images.length > 0"
          class="space-y-2"
        >
          <p class="text-sm font-medium text-ink">
            既有預設菜單圖片（{{ editingTemplate.images.length }} 張）
          </p>
          <div class="grid grid-cols-2 sm:grid-cols-5 gap-2.5">
            <div
              v-for="img in editingTemplate.images"
              :key="img.id"
              class="relative overflow-hidden rounded-2xl border border-warm-border bg-oat/60"
            >
              <img
                :src="getImageFullUrl(img.url)"
                :alt="img.originalFilename"
                class="h-24 w-full object-cover"
              />
              <button
                type="button"
                class="absolute top-1.5 right-1.5 rounded-full bg-terracotta/95 px-2.5 py-0.5 text-[11px] font-semibold text-cream hover:bg-terracotta-hover cursor-pointer"
                :disabled="deletingImageId === img.id"
                @click="handleDeleteExistingImage(img)"
              >
                {{ deletingImageId === img.id ? '刪除中' : '刪除' }}
              </button>
            </div>
          </div>
        </div>

        <ImageUploader
          v-model="formPendingFiles"
          :existing-count="editingTemplate?.images.length ?? 0"
          :disabled="formSubmitting"
          hint-text="上傳範本預設菜單圖片（最多 5 張），套用此範本開團時會自動複製至新活動。"
        />

        <p
          v-if="formError"
          class="rounded-2xl border border-terracotta-border bg-terracotta-bg px-4 py-2.5 text-sm text-terracotta"
          role="alert"
        >
          {{ formError }}
        </p>

        <div class="flex justify-end gap-2.5">
          <button
            type="button"
            class="rounded-full border border-warm-border bg-cream px-5 py-2 text-sm font-medium text-muted hover:bg-sage-mist/50 cursor-pointer"
            @click="closeForm"
          >
            取消
          </button>
          <button
            type="submit"
            class="rounded-full bg-sage px-6 py-2 text-sm font-semibold text-cream hover:bg-sage-hover disabled:opacity-50 cursor-pointer"
            :disabled="formSubmitting"
          >
            {{ formSubmitting ? '儲存中...' : editingTemplate ? '儲存變更' : '建立範本' }}
          </button>
        </div>
      </form>
    </section>

    <!-- 分類篩選 -->
    <section
      aria-label="範本分類篩選"
      class="flex flex-wrap items-center gap-2"
    >
      <button
        type="button"
        class="rounded-full border px-4 py-1.5 text-xs font-semibold transition-colors cursor-pointer"
        :class="
          selectedCategory === 'ALL'
            ? 'border-sage bg-sage text-cream shadow-xs'
            : 'border-warm-border bg-cream text-muted hover:border-sage-soft hover:text-ink'
        "
        @click="selectedCategory = 'ALL'"
      >
        全部
      </button>

      <button
        v-for="cat in CATEGORY_OPTIONS"
        :key="cat.value"
        type="button"
        class="rounded-full border px-4 py-1.5 text-xs font-semibold transition-colors cursor-pointer"
        :class="
          selectedCategory === cat.value
            ? 'border-sage bg-sage text-cream shadow-xs'
            : 'border-warm-border bg-cream text-muted hover:border-sage-soft hover:text-ink'
        "
        @click="selectedCategory = cat.value"
      >
        {{ cat.label }}
      </button>
    </section>

    <!-- 錯誤 / 載入 / 空狀態 -->
    <div
      v-if="loadError"
      class="rounded-3xl border border-terracotta-border bg-terracotta-bg p-4 text-sm text-terracotta"
      role="alert"
    >
      {{ loadError }}
    </div>

    <div
      v-else-if="loading"
      class="grid grid-cols-1 md:grid-cols-2 gap-4"
    >
      <div
        v-for="n in 4"
        :key="n"
        class="h-52 rounded-3xl border border-warm-border bg-cream p-5 animate-pulse space-y-3"
      >
        <div class="h-5 w-24 rounded-full bg-sage-mist" />
        <div class="h-6 w-2/3 rounded-full bg-sage-mist" />
        <div class="h-4 w-full rounded-full bg-sage-pale" />
      </div>
    </div>

    <div
      v-else-if="templates.length === 0"
      class="rounded-3xl border border-dashed border-warm-border bg-cream/90 px-6 py-14 text-center space-y-3"
    >
      <p class="text-base font-semibold text-ink">目前尚無符合條件的團購範本</p>
      <p class="text-sm text-muted">
        {{
          canCreateTemplate
            ? '點擊右上角「+ 新增團購範本」建立常用店家與菜單！'
            : '請先透過上方管理者驗證碼登入後建立範本。'
        }}
      </p>
    </div>

    <!-- 範本卡片列表 -->
    <div
      v-else
      class="grid grid-cols-1 md:grid-cols-2 gap-5"
    >
      <article
        v-for="tpl in templates"
        :key="tpl.id"
        class="rounded-3xl border border-warm-border bg-cream p-5 sm:p-6 shadow-xs flex flex-col justify-between gap-4"
      >
        <div class="space-y-3">
          <div class="flex flex-wrap items-center justify-between gap-2">
            <div class="flex flex-wrap items-center gap-2">
              <CategoryBadge :category="tpl.category" />
              <span
                v-if="tpl.activeActivityId"
                class="inline-flex items-center rounded-full bg-wheat-bg px-3 py-0.5 text-xs font-semibold text-wheat ring-1 ring-inset ring-wheat-border"
              >
                🔥 進行中
              </span>
            </div>

            <div class="flex items-center gap-1.5">
              <template v-if="canManageTemplate(tpl.id)">
                <button
                  type="button"
                  class="rounded-full border border-warm-border bg-cream px-3 py-1 text-xs font-medium text-muted hover:border-sage-soft hover:text-ink cursor-pointer"
                  @click="openEditForm(tpl)"
                >
                  編輯
                </button>
                <button
                  type="button"
                  class="rounded-full border border-terracotta-border bg-terracotta-bg px-3 py-1 text-xs font-medium text-terracotta hover:bg-terracotta-border/60 disabled:opacity-50 cursor-pointer"
                  :disabled="busyTemplateId === tpl.id"
                  @click="handleDeleteTemplate(tpl)"
                >
                  刪除
                </button>
              </template>
              <button
                v-else-if="creationMode === 'OPEN'"
                type="button"
                class="rounded-full border border-warm-border bg-cream px-3 py-1 text-xs font-medium text-muted hover:text-sage-hover cursor-pointer"
                @click="openManualCodeInput(tpl.id)"
              >
                輸入管理碼
              </button>
            </div>
          </div>

          <!-- OPEN 模式手動輸入單一範本管理碼 -->
          <form
            v-if="manualCodeTargetId === tpl.id"
            class="flex items-center gap-2 rounded-2xl bg-oat/80 p-2.5 border border-warm-border"
            @submit.prevent="saveManualTemplateCode(tpl.id)"
          >
            <input
              v-model="manualCodeInput"
              type="text"
              placeholder="輸入 6 碼範本管理碼"
              class="flex-1 rounded-full border border-warm-border bg-cream px-3 py-1 text-xs uppercase tracking-wider text-ink"
            />
            <button
              type="submit"
              class="rounded-full bg-sage px-3 py-1 text-xs font-semibold text-cream cursor-pointer"
            >
              套用
            </button>
            <button
              type="button"
              class="text-xs text-muted cursor-pointer"
              @click="manualCodeTargetId = null"
            >
              取消
            </button>
          </form>

          <div>
            <h3 class="text-lg font-bold text-ink">{{ tpl.name }}</h3>
            <p class="text-sm font-medium text-ink/85 mt-0.5">{{ tpl.title }}</p>
            <p
              v-if="tpl.description"
              class="text-xs text-muted mt-1 line-clamp-2 leading-relaxed"
            >
              {{ tpl.description }}
            </p>
            <p class="text-xs text-subtle mt-1.5">
              預設上限：{{ tpl.defaultMaxCapacity ? `${tpl.defaultMaxCapacity} 份` : '無上限' }}
            </p>
          </div>

          <!-- 範本菜單縮圖 -->
          <div
            v-if="tpl.images.length > 0"
            class="flex items-center gap-2 overflow-x-auto pb-1"
          >
            <button
              v-for="(img, idx) in tpl.images"
              :key="img.id"
              type="button"
              class="shrink-0 overflow-hidden rounded-xl border border-warm-border hover:border-sage transition-colors cursor-pointer"
              @click="openLightbox(tpl.images, idx)"
            >
              <img
                :src="getImageFullUrl(img.url)"
                :alt="img.originalFilename"
                class="h-16 w-16 object-cover"
              />
            </button>
          </div>
        </div>

        <!-- 底部行動按鈕 -->
        <div class="pt-3.5 border-t border-warm-border/70 flex flex-wrap items-center justify-between gap-2">
          <template v-if="tpl.activeActivityId">
            <RouterLink
              :to="`/activities/${tpl.activeActivityId}`"
              class="flex-1 text-center rounded-full bg-moss px-4 py-2 text-sm font-semibold text-cream hover:bg-moss-hover transition-colors"
            >
              前往 +1
            </RouterLink>
            <RouterLink
              :to="`/create?templateId=${tpl.id}&force=1`"
              class="rounded-full border border-warm-border bg-cream px-3.5 py-2 text-xs font-medium text-muted hover:border-sage-soft hover:text-ink transition-colors"
            >
              仍要另開新團
            </RouterLink>
          </template>
          <RouterLink
            v-else
            :to="`/create?templateId=${tpl.id}`"
            class="w-full text-center rounded-full bg-sage px-4 py-2 text-sm font-semibold text-cream hover:bg-sage-hover transition-colors"
          >
            ⚡ 快速開團
          </RouterLink>
        </div>
      </article>
    </div>

    <CodeModal
      :open="showManageCodeModal"
      title="範本建立成功！請保存範本管理碼"
      description="以下管理碼僅在建立時顯示一次，未來用於編輯、刪除範本或管理範本菜單圖片。"
      code-label="一次性範本管理碼（Manage Code）"
      :code="latestManageCode"
      :warning-message="manageCodeWarning"
      confirm-text="完成"
      @close="showManageCodeModal = false"
    />

    <ImageLightbox
      :open="lightboxOpen"
      :images="lightboxImages"
      :current-index="lightboxIndex"
      @update:current-index="lightboxIndex = $event"
      @close="lightboxOpen = false"
    />
  </div>
</template>
