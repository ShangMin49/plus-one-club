<script setup lang="ts">
import { computed, ref } from 'vue'
import { RouterLink, useRouter } from 'vue-router'
import { createActivity, getErrorMessage, uploadActivityImages } from '@/api'
import CodeModal from '@/components/CodeModal.vue'
import ImageUploader from '@/components/ImageUploader.vue'
import type { ActivityCategory } from '@/types/api'
import { CATEGORY_OPTIONS, toIsoUtcString } from '@/utils/format'
import { saveHostCode } from '@/utils/storage'

const router = useRouter()

const title = ref('')
const category = ref<ActivityCategory>('DRINKS')
const description = ref('')
const hostName = ref('')
const maxCapacityInput = ref<string>('')
const deadlineInput = ref('')
const selectedFiles = ref<File[]>([])

const submitting = ref(false)
const submitStageText = ref('確認開團')
const errorMessage = ref<string | null>(null)

const createdActivityId = ref<string | null>(null)
const createdHostCode = ref('')
const uploadWarning = ref<string | null>(null)
const showHostCodeModal = ref(false)

const isMenuRecommended = computed(
  () => category.value === 'DRINKS' || category.value === 'GROUP_BUY',
)

const imageHintText = computed(() =>
  isMenuRecommended.value
    ? '建議上傳菜單圖片方便大家點單（支援多張，單張 5 MB 以內）。'
    : '可選填上傳菜單、價目表或場地照片，方便跟團者參考。',
)

async function handleSubmit(): Promise<void> {
  errorMessage.value = null
  uploadWarning.value = null
  const trimmedTitle = title.value.trim()
  const trimmedHost = hostName.value.trim()
  const trimmedDescription = description.value.trim()
  const trimmedCapacity = maxCapacityInput.value.trim()

  if (!trimmedTitle) {
    errorMessage.value = '請輸入活動標題'
    return
  }
  if (trimmedTitle.length > 100) {
    errorMessage.value = '活動標題不可超過 100 字'
    return
  }
  if (!trimmedHost) {
    errorMessage.value = '請輸入團主暱稱'
    return
  }
  if (trimmedHost.length > 50) {
    errorMessage.value = '團主暱稱不可超過 50 字'
    return
  }

  let parsedCapacity: number | null = null
  if (trimmedCapacity !== '') {
    const num = Number(trimmedCapacity)
    if (!Number.isInteger(num) || num < 1) {
      errorMessage.value = '名額上限須為大於等於 1 的整數，或留空代表無上限'
      return
    }
    parsedCapacity = num
  }

  const parsedDeadline = toIsoUtcString(deadlineInput.value)

  submitting.value = true
  submitStageText.value = '建立活動中...'
  try {
    const created = await createActivity({
      title: trimmedTitle,
      category: category.value,
      description: trimmedDescription.length > 0 ? trimmedDescription : null,
      hostName: trimmedHost,
      maxCapacity: parsedCapacity,
      deadline: parsedDeadline,
    })

    saveHostCode(created.id, created.hostCode)
    createdActivityId.value = created.id
    createdHostCode.value = created.hostCode

    if (selectedFiles.value.length > 0) {
      submitStageText.value = '上傳菜單圖片中...'
      try {
        await uploadActivityImages(created.id, selectedFiles.value, created.hostCode)
      } catch (uploadError) {
        uploadWarning.value = `活動已建立成功，但圖片上傳失敗（${getErrorMessage(uploadError, '請稍後再試')}）。您可先保存團主管理碼，再前往活動詳情頁的團主管理面板補傳圖片。`
      }
    }

    showHostCodeModal.value = true
  } catch (error) {
    errorMessage.value = getErrorMessage(error, '建立活動失敗，請稍後再試')
  } finally {
    submitting.value = false
    submitStageText.value = '確認開團'
  }
}

function handleModalClose(): void {
  showHostCodeModal.value = false
  if (createdActivityId.value) {
    void router.push(`/activities/${createdActivityId.value}`)
  }
}
</script>

<template>
  <div class="max-w-2xl mx-auto space-y-6">
    <div class="flex items-center justify-between gap-4">
      <div>
        <h1 class="text-2xl font-bold tracking-tight text-slate-900">發起新活動</h1>
        <p class="mt-1 text-sm text-slate-600">
          填寫活動資訊即可建立專屬 +1 頁面，建立後將產生一次性團主管理碼。
        </p>
      </div>
      <RouterLink
        to="/"
        class="text-sm font-medium text-slate-600 hover:text-indigo-600 shrink-0"
      >
        ← 返回大廳
      </RouterLink>
    </div>

    <form
      class="rounded-2xl border border-slate-200 bg-white p-6 shadow-xs space-y-5"
      novalidate
      @submit.prevent="handleSubmit"
    >
      <div>
        <label
          for="activity-title"
          class="block text-sm font-medium text-slate-700 mb-1"
        >
          活動標題 <span class="text-rose-500">*</span>
        </label>
        <input
          id="activity-title"
          v-model="title"
          type="text"
          maxlength="100"
          placeholder="例如：週五下午茶：五十嵐飲料團"
          class="w-full rounded-lg border border-slate-300 px-3.5 py-2.5 text-sm text-slate-900 placeholder:text-slate-400 focus:border-indigo-500 focus:outline-none focus:ring-2 focus:ring-indigo-200"
          :disabled="submitting"
        />
      </div>

      <div class="grid grid-cols-1 sm:grid-cols-2 gap-4">
        <div>
          <label
            for="activity-category"
            class="block text-sm font-medium text-slate-700 mb-1"
          >
            活動分類 <span class="text-rose-500">*</span>
          </label>
          <select
            id="activity-category"
            v-model="category"
            class="w-full rounded-lg border border-slate-300 bg-white px-3.5 py-2.5 text-sm text-slate-900 focus:border-indigo-500 focus:outline-none focus:ring-2 focus:ring-indigo-200"
            :disabled="submitting"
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

        <div>
          <label
            for="activity-host"
            class="block text-sm font-medium text-slate-700 mb-1"
          >
            團主暱稱 <span class="text-rose-500">*</span>
          </label>
          <input
            id="activity-host"
            v-model="hostName"
            type="text"
            maxlength="50"
            placeholder="例如：小明"
            class="w-full rounded-lg border border-slate-300 px-3.5 py-2.5 text-sm text-slate-900 placeholder:text-slate-400 focus:border-indigo-500 focus:outline-none focus:ring-2 focus:ring-indigo-200"
            :disabled="submitting"
          />
        </div>
      </div>

      <div>
        <label
          for="activity-description"
          class="block text-sm font-medium text-slate-700 mb-1"
        >
          活動說明（選填）
        </label>
        <textarea
          id="activity-description"
          v-model="description"
          rows="4"
          maxlength="1000"
          placeholder="可填寫地點、費用、匯款帳號或點餐注意事項..."
          class="w-full rounded-lg border border-slate-300 px-3.5 py-2.5 text-sm text-slate-900 placeholder:text-slate-400 focus:border-indigo-500 focus:outline-none focus:ring-2 focus:ring-indigo-200"
          :disabled="submitting"
        />
      </div>

      <div class="grid grid-cols-1 sm:grid-cols-2 gap-4">
        <div>
          <label
            for="activity-capacity"
            class="block text-sm font-medium text-slate-700 mb-1"
          >
            名額 / 份數上限（選填）
          </label>
          <input
            id="activity-capacity"
            v-model="maxCapacityInput"
            type="number"
            min="1"
            placeholder="留空代表無上限"
            class="w-full rounded-lg border border-slate-300 px-3.5 py-2.5 text-sm text-slate-900 placeholder:text-slate-400 focus:border-indigo-500 focus:outline-none focus:ring-2 focus:ring-indigo-200"
            :disabled="submitting"
          />
        </div>

        <div>
          <label
            for="activity-deadline"
            class="block text-sm font-medium text-slate-700 mb-1"
          >
            報名截止時間（選填）
          </label>
          <input
            id="activity-deadline"
            v-model="deadlineInput"
            type="datetime-local"
            class="w-full rounded-lg border border-slate-300 px-3.5 py-2.5 text-sm text-slate-900 focus:border-indigo-500 focus:outline-none focus:ring-2 focus:ring-indigo-200"
            :disabled="submitting"
          />
        </div>
      </div>

      <ImageUploader
        v-model="selectedFiles"
        :disabled="submitting"
        :hint-text="imageHintText"
        :highlight-hint="isMenuRecommended"
      />

      <p
        v-if="errorMessage"
        class="rounded-lg border border-rose-200 bg-rose-50 px-3.5 py-2.5 text-sm text-rose-700"
        role="alert"
      >
        {{ errorMessage }}
      </p>

      <div class="flex items-center justify-end gap-3 pt-2">
        <RouterLink
          to="/"
          class="rounded-lg border border-slate-300 bg-white px-4 py-2.5 text-sm font-medium text-slate-700 hover:bg-slate-50 transition-colors"
        >
          取消
        </RouterLink>
        <button
          type="submit"
          class="rounded-lg bg-indigo-600 px-5 py-2.5 text-sm font-semibold text-white shadow-xs hover:bg-indigo-700 disabled:opacity-50 disabled:cursor-not-allowed transition-colors cursor-pointer"
          :disabled="submitting"
        >
          {{ submitting ? submitStageText : '確認開團' }}
        </button>
      </div>
    </form>

    <CodeModal
      :open="showHostCodeModal"
      title="開團成功！請妥善保存團主管理碼"
      description="以下管理碼僅在建立時顯示一次，未來用於確認名單、管理圖片、移除報名或關閉活動。"
      code-label="一次性團主管理碼（Host Code）"
      :code="createdHostCode"
      :warning-message="uploadWarning"
      confirm-text="前往活動頁"
      @close="handleModalClose"
    />
  </div>
</template>
