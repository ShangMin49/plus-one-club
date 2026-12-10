<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { RouterLink, useRoute } from 'vue-router'
import {
  cancelRegistration,
  closeActivity,
  confirmRegistration,
  createRegistration,
  deleteActivityImage,
  getActivityDetail,
  getErrorMessage,
  uploadActivityImages,
} from '@/api'
import CategoryBadge from '@/components/CategoryBadge.vue'
import CodeModal from '@/components/CodeModal.vue'
import HostPanel from '@/components/HostPanel.vue'
import ImageGallery from '@/components/ImageGallery.vue'
import ProgressBar from '@/components/ProgressBar.vue'
import RegistrationForm from '@/components/RegistrationForm.vue'
import RegistrationList from '@/components/RegistrationList.vue'
import type {
  ActivityDetail,
  ActivityImage,
  CreateRegistrationRequest,
  Registration,
} from '@/types/api'
import { formatDateTime, getStatusLabel, isDeadlinePassed } from '@/utils/format'
import { buildActivityShareUrl, copyTextToClipboard } from '@/utils/share'
import {
  getAllCancelCodes,
  getHostCode,
  removeCancelCode,
  removeHostCode,
  saveCancelCode,
  saveHostCode,
} from '@/utils/storage'

const route = useRoute()
const activityId = computed(() => String(route.params.id ?? ''))

const activity = ref<ActivityDetail | null>(null)
const loading = ref(false)
const loadError = ref<string | null>(null)

const hostCode = ref<string | null>(null)
const savedCancelCodes = ref<Record<string, string>>({})

const registrationFormRef = ref<InstanceType<typeof RegistrationForm> | null>(null)
const registering = ref(false)
const registerError = ref<string | null>(null)

const actionError = ref<string | null>(null)
const actionSuccess = ref<string | null>(null)
const busyRegistrationId = ref<string | null>(null)
const closingActivity = ref(false)
const uploadingImages = ref(false)
const deletingImageId = ref<string | null>(null)

const showCancelCodeModal = ref(false)
const latestCancelCode = ref('')
const copiedShareLink = ref(false)

const isExpired = computed(() => isDeadlinePassed(activity.value?.deadline))

const remainingCapacity = computed<number | null>(() => {
  if (!activity.value || activity.value.maxCapacity === null || activity.value.maxCapacity === undefined) {
    return null
  }
  return Math.max(0, activity.value.maxCapacity - activity.value.currentCount)
})

const isRegistrationDisabled = computed(() => {
  if (!activity.value) {
    return true
  }
  if (activity.value.status === 'CLOSED') {
    return true
  }
  if (isExpired.value) {
    return true
  }
  if (remainingCapacity.value !== null && remainingCapacity.value <= 0) {
    return true
  }
  return false
})

const registrationDisabledReason = computed(() => {
  if (!activity.value) {
    return '載入中...'
  }
  if (activity.value.status === 'CLOSED') {
    return '團主已關閉此活動，無法再新增 +1 報名。'
  }
  if (isExpired.value) {
    return '已超過報名截止時間，無法再新增 +1 報名。'
  }
  if (remainingCapacity.value !== null && remainingCapacity.value <= 0) {
    return '此活動已額滿，目前無剩餘名額。'
  }
  return undefined
})

function syncLocalCodes(): void {
  hostCode.value = getHostCode(activityId.value)
  savedCancelCodes.value = getAllCancelCodes()
}

function clearFeedback(): void {
  actionError.value = null
  actionSuccess.value = null
}

async function handleShareActivity(): Promise<void> {
  if (!activity.value) {
    return
  }
  clearFeedback()
  const shareUrl = buildActivityShareUrl(activity.value.id)
  const ok = await copyTextToClipboard(shareUrl)
  if (ok) {
    copiedShareLink.value = true
    actionSuccess.value = '已複製活動分享連結，可直接貼到群組邀請大家 +1！'
    window.setTimeout(() => {
      copiedShareLink.value = false
    }, 2000)
  } else {
    actionError.value = '無法自動存取剪貼簿，請手動複製瀏覽器網址列。'
  }
}

async function fetchDetail(): Promise<void> {
  if (!activityId.value) {
    return
  }
  loading.value = true
  loadError.value = null
  try {
    activity.value = await getActivityDetail(activityId.value)
  } catch (error) {
    loadError.value = getErrorMessage(error, '找不到此活動或載入失敗')
  } finally {
    loading.value = false
  }
}

async function handleRegister(payload: CreateRegistrationRequest): Promise<void> {
  if (!activity.value) {
    return
  }
  registering.value = true
  registerError.value = null
  clearFeedback()
  try {
    const created = await createRegistration(activity.value.id, payload)
    saveCancelCode(created.id, created.cancelCode)
    savedCancelCodes.value = getAllCancelCodes()
    latestCancelCode.value = created.cancelCode
    showCancelCodeModal.value = true
    registrationFormRef.value?.resetForm()
    await fetchDetail()
  } catch (error) {
    registerError.value = getErrorMessage(error, '報名失敗，請稍後再試')
  } finally {
    registering.value = false
  }
}

function handleApplyHostCode(code: string): void {
  clearFeedback()
  saveHostCode(activityId.value, code)
  hostCode.value = code
  actionSuccess.value = '已載入團主管理碼，現在可進行名單確認、圖片管理與活動關閉。'
}

function handleClearHostCode(): void {
  clearFeedback()
  removeHostCode(activityId.value)
  hostCode.value = null
  actionSuccess.value = '已離開團主管理模式。'
}

async function handleToggleConfirm(registration: Registration): Promise<void> {
  if (!activity.value || !hostCode.value) {
    return
  }
  clearFeedback()
  busyRegistrationId.value = registration.id
  try {
    const updated = await confirmRegistration(
      activity.value.id,
      registration.id,
      { confirmed: !registration.confirmed },
      hostCode.value,
    )
    const targetIndex = activity.value.registrations.findIndex((item) => item.id === updated.id)
    if (targetIndex !== -1) {
      activity.value.registrations[targetIndex] = updated
      activity.value.confirmedCount = activity.value.registrations
        .filter((item) => item.confirmed)
        .reduce((sum, item) => sum + item.quantity, 0)
    }
    actionSuccess.value = `已將「${updated.participantName}」更新為${updated.confirmed ? '已確認' : '未確認'}。`
  } catch (error) {
    actionError.value = getErrorMessage(error, '更新確認狀態失敗，請檢查團主管理碼是否正確')
  } finally {
    busyRegistrationId.value = null
  }
}

async function executeCancel(
  registration: Registration,
  auth: { cancelCode?: string; hostCode?: string },
): Promise<void> {
  if (!activity.value) {
    return
  }
  clearFeedback()
  busyRegistrationId.value = registration.id
  try {
    await cancelRegistration(activity.value.id, registration.id, auth)
    if (auth.cancelCode) {
      removeCancelCode(registration.id)
      savedCancelCodes.value = getAllCancelCodes()
    }
    actionSuccess.value = `已取消「${registration.participantName}」的 +${registration.quantity} 報名。`
    await fetchDetail()
  } catch (error) {
    actionError.value = getErrorMessage(error, '取消報名失敗，請確認驗證碼是否正確')
  } finally {
    busyRegistrationId.value = null
  }
}

async function handleCancelBySavedCode(registration: Registration): Promise<void> {
  const code = savedCancelCodes.value[registration.id]
  if (!code) {
    return
  }
  await executeCancel(registration, { cancelCode: code })
}

async function handleCancelByManualCode(
  registration: Registration,
  cancelCode: string,
): Promise<void> {
  await executeCancel(registration, { cancelCode })
}

async function handleRemoveByHost(registration: Registration): Promise<void> {
  if (!hostCode.value) {
    return
  }
  await executeCancel(registration, { hostCode: hostCode.value })
}

async function handleUploadImages(files: File[]): Promise<void> {
  if (!activity.value || !hostCode.value || files.length === 0) {
    return
  }
  clearFeedback()
  uploadingImages.value = true
  try {
    const uploaded = await uploadActivityImages(activity.value.id, files, hostCode.value)
    activity.value.images = [...activity.value.images, ...uploaded].sort(
      (a, b) => a.displayOrder - b.displayOrder,
    )
    activity.value.imageCount = activity.value.images.length
    actionSuccess.value = `已成功上傳 ${uploaded.length} 張活動圖片。`
  } catch (error) {
    actionError.value = getErrorMessage(error, '上傳圖片失敗，請檢查檔案限制與團主管理碼')
  } finally {
    uploadingImages.value = false
  }
}

async function handleDeleteImage(image: ActivityImage): Promise<void> {
  if (!activity.value || !hostCode.value) {
    return
  }
  clearFeedback()
  deletingImageId.value = image.id
  try {
    await deleteActivityImage(activity.value.id, image.id, hostCode.value)
    activity.value.images = activity.value.images.filter((item) => item.id !== image.id)
    activity.value.imageCount = activity.value.images.length
    actionSuccess.value = `已刪除圖片「${image.originalFilename}」。`
  } catch (error) {
    actionError.value = getErrorMessage(error, '刪除圖片失敗，請檢查團主管理碼是否正確')
  } finally {
    deletingImageId.value = null
  }
}

async function handleCloseActivity(): Promise<void> {
  if (!activity.value || !hostCode.value) {
    return
  }
  clearFeedback()
  closingActivity.value = true
  try {
    const updatedSummary = await closeActivity(activity.value.id, hostCode.value)
    activity.value = {
      ...activity.value,
      ...updatedSummary,
    }
    actionSuccess.value = '活動已成功關閉，將不再接受新報名。'
  } catch (error) {
    actionError.value = getErrorMessage(error, '關閉活動失敗，請確認團主管理碼是否正確')
  } finally {
    closingActivity.value = false
  }
}

watch(activityId, () => {
  syncLocalCodes()
  void fetchDetail()
})

onMounted(() => {
  syncLocalCodes()
  void fetchDetail()
})
</script>

<template>
  <div class="space-y-6">
    <div>
      <RouterLink
        to="/"
        class="inline-flex items-center gap-1 text-sm font-medium text-muted hover:text-sage-hover transition-colors"
      >
        ← 返回活動大廳
      </RouterLink>
    </div>

    <!-- 載入中 -->
    <div
      v-if="loading && !activity"
      class="rounded-3xl border border-warm-border bg-cream p-6 animate-pulse space-y-4"
    >
      <div class="h-6 w-28 rounded-full bg-sage-mist" />
      <div class="h-8 w-2/3 rounded-full bg-sage-mist" />
      <div class="h-4 w-full rounded-full bg-sage-pale" />
      <div class="h-3 w-full rounded-full bg-sage-mist" />
    </div>

    <!-- 載入錯誤 -->
    <div
      v-else-if="loadError"
      class="rounded-3xl border border-terracotta-border bg-terracotta-bg p-6 text-center space-y-3"
      role="alert"
    >
      <p class="text-base font-semibold text-terracotta">{{ loadError }}</p>
      <RouterLink
        to="/"
        class="inline-flex rounded-full bg-sage px-5 py-2 text-sm font-semibold text-cream hover:bg-sage-hover transition-colors"
      >
        回到活動大廳
      </RouterLink>
    </div>

    <!-- 活動主內容 -->
    <template v-else-if="activity">
      <!-- 活動資訊與進度統計 -->
      <section class="rounded-3xl border border-warm-border bg-cream p-5 sm:p-7 shadow-xs space-y-5">
        <div class="flex flex-wrap items-center justify-between gap-2">
          <div class="flex flex-wrap items-center gap-2">
            <CategoryBadge :category="activity.category" />
            <span
              class="inline-flex items-center rounded-full px-3 py-0.5 text-xs font-medium"
              :class="
                activity.status === 'OPEN'
                  ? 'bg-moss-bg text-moss ring-1 ring-inset ring-moss-border'
                  : 'bg-sage-mist/80 text-muted ring-1 ring-inset ring-warm-border'
              "
            >
              {{ getStatusLabel(activity.status) }}
            </span>
            <span
              v-if="activity.status === 'OPEN' && isExpired"
              class="inline-flex items-center rounded-full bg-wheat-bg px-3 py-0.5 text-xs font-medium text-wheat ring-1 ring-inset ring-wheat-border"
            >
              已逾截止時間
            </span>
          </div>

          <button
            type="button"
            class="inline-flex items-center gap-1.5 rounded-full border border-sage-soft bg-sage-pale px-4 py-1.5 text-xs font-semibold text-sage-hover hover:bg-sage-mist transition-colors cursor-pointer"
            @click="handleShareActivity"
          >
            <span>{{ copiedShareLink ? '已複製連結！' : '分享活動' }}</span>
          </button>
        </div>

        <div class="space-y-2">
          <h1 class="text-2xl sm:text-3xl font-bold tracking-tight text-ink">
            {{ activity.title }}
          </h1>
          <p
            v-if="activity.description"
            class="text-sm sm:text-base text-muted whitespace-pre-line leading-relaxed"
          >
            {{ activity.description }}
          </p>
        </div>

        <div class="grid grid-cols-1 sm:grid-cols-3 gap-3">
          <div class="rounded-2xl bg-oat border border-warm-border p-4">
            <p class="text-xs text-muted">目前已報名總數</p>
            <p class="mt-1 text-2xl font-bold text-ink">
              {{ activity.currentCount }}
              <span class="text-xs font-normal text-muted">
                / {{ activity.maxCapacity ?? '無上限' }}
              </span>
            </p>
          </div>
          <div class="rounded-2xl bg-moss-bg/85 border border-moss-border p-4">
            <p class="text-xs text-moss font-medium">團主已確認數</p>
            <p class="mt-1 text-2xl font-bold text-moss">
              {{ activity.confirmedCount }}
            </p>
          </div>
          <div class="rounded-2xl bg-oat border border-warm-border p-4">
            <p class="text-xs text-muted">團主 / 截止時間</p>
            <p class="mt-1 text-sm font-semibold text-ink">{{ activity.hostName }}</p>
            <p class="text-xs text-muted">{{ formatDateTime(activity.deadline) }}</p>
          </div>
        </div>

        <ProgressBar
          :current-count="activity.currentCount"
          :max-capacity="activity.maxCapacity"
          :confirmed-count="activity.confirmedCount"
        />
      </section>

      <!-- 菜單 / 活動圖片畫廊與燈箱 -->
      <ImageGallery
        :images="activity.images"
        :is-host-mode="Boolean(hostCode)"
        :deleting-image-id="deletingImageId"
        @delete-image="handleDeleteImage"
      />

      <!-- 操作回饋訊息 -->
      <div
        v-if="actionError"
        class="rounded-2xl border border-terracotta-border bg-terracotta-bg px-4 py-3 text-sm text-terracotta"
        role="alert"
      >
        {{ actionError }}
      </div>
      <div
        v-if="actionSuccess"
        class="rounded-2xl border border-moss-border bg-moss-bg px-4 py-3 text-sm text-moss font-medium"
        role="status"
      >
        {{ actionSuccess }}
      </div>

      <!-- +1 報名表單 -->
      <RegistrationForm
        ref="registrationFormRef"
        :disabled="isRegistrationDisabled"
        :disabled-reason="registrationDisabledReason"
        :submitting="registering"
        :error-message="registerError"
        :remaining-capacity="remainingCapacity"
        @submit="handleRegister"
      />

      <!-- 團主管理面板 -->
      <HostPanel
        :host-code="hostCode"
        :activity-status="activity.status"
        :closing="closingActivity"
        :current-image-count="activity.images.length"
        :uploading-images="uploadingImages"
        @apply-host-code="handleApplyHostCode"
        @clear-host-code="handleClearHostCode"
        @close-activity="handleCloseActivity"
        @upload-images="handleUploadImages"
      />

      <!-- 跟團名單列表 -->
      <RegistrationList
        :registrations="activity.registrations"
        :activity-status="activity.status"
        :is-host-mode="Boolean(hostCode)"
        :saved-cancel-codes="savedCancelCodes"
        :busy-registration-id="busyRegistrationId"
        @toggle-confirm="handleToggleConfirm"
        @cancel-by-saved-code="handleCancelBySavedCode"
        @cancel-by-manual-code="handleCancelByManualCode"
        @remove-by-host="handleRemoveByHost"
      />
    </template>

    <CodeModal
      :open="showCancelCodeModal"
      title="+1 報名成功！請保存您的取消碼"
      description="若活動尚未結束且您需要取消報名，可使用此取消碼自行取消。"
      code-label="一次性取消碼（Cancel Code）"
      :code="latestCancelCode"
      confirm-text="完成"
      @close="showCancelCodeModal = false"
    />
  </div>
</template>
