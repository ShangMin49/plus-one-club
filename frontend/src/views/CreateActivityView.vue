<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import {
  ApiError,
  createActivity,
  getErrorMessage,
  getImageFullUrl,
  getTemplate,
  listTemplates,
  uploadActivityImages,
} from '@/api'
import CodeModal from '@/components/CodeModal.vue'
import ImageLightbox from '@/components/ImageLightbox.vue'
import ImageUploader from '@/components/ImageUploader.vue'
import type { ActivityCategory, ActivityTemplate } from '@/types/api'
import { CATEGORY_OPTIONS, toIsoUtcString } from '@/utils/format'
import { buildActivityShareUrl } from '@/utils/share'
import { saveHostCode } from '@/utils/storage'

const route = useRoute()
const router = useRouter()

const templates = ref<ActivityTemplate[]>([])
const selectedTemplateId = ref<string>('')
const selectedTemplate = ref<ActivityTemplate | null>(null)
const forceCreate = ref(false)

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
const createdActivityTitle = ref('')
const createdHostCode = ref('')
const uploadWarning = ref<string | null>(null)
const showHostCodeModal = ref(false)

const previewLightboxOpen = ref(false)
const previewLightboxIndex = ref(0)

const isMenuRecommended = computed(
  () =>
    category.value === 'MEAL' ||
    category.value === 'DRINKS' ||
    category.value === 'GROUP_BUY',
)

const createdShareUrl = computed(() =>
  createdActivityId.value ? buildActivityShareUrl(createdActivityId.value) : null,
)

const templateImageCount = computed(() => selectedTemplate.value?.images.length ?? 0)

const imageHintText = computed(() => {
  if (selectedTemplate.value && templateImageCount.value > 0) {
    return `建立活動時會自動複製範本的 ${templateImageCount.value} 張菜單圖片；您亦可額外加傳圖片（合計上限 5 張）。`
  }
  return isMenuRecommended.value
    ? '建議上傳菜單圖片方便大家點單（支援多張，單張 5 MB 以內）。'
    : '可選填上傳菜單、價目表或場地照片，方便跟團者參考。'
})

function applyTemplate(template: ActivityTemplate | null, precheckForce = false): void {
  selectedTemplate.value = template
  forceCreate.value = precheckForce

  if (!template) {
    return
  }
  title.value = template.title
  category.value = template.category
  description.value = template.description ?? ''
  maxCapacityInput.value =
    template.defaultMaxCapacity !== null && template.defaultMaxCapacity !== undefined
      ? String(template.defaultMaxCapacity)
      : ''
}

function handleTemplateSelectChange(): void {
  errorMessage.value = null
  if (!selectedTemplateId.value) {
    applyTemplate(null, false)
    return
  }
  const found = templates.value.find((item) => item.id === selectedTemplateId.value) ?? null
  applyTemplate(found, false)
}

async function initTemplates(): Promise<void> {
  const queryTemplateId = typeof route.query.templateId === 'string' ? route.query.templateId : ''
  const queryForce = route.query.force === '1' || route.query.force === 'true'

  try {
    templates.value = await listTemplates()
  } catch {
    templates.value = []
  }

  if (queryTemplateId) {
    let target = templates.value.find((item) => item.id === queryTemplateId) ?? null
    if (!target) {
      try {
        target = await getTemplate(queryTemplateId)
        templates.value = [target, ...templates.value]
      } catch {
        target = null
      }
    }
    if (target) {
      selectedTemplateId.value = target.id
      applyTemplate(target, queryForce)
    }
  }
}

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
      templateId: selectedTemplate.value?.id ?? null,
      forceCreate: selectedTemplate.value ? forceCreate.value : false,
    })

    saveHostCode(created.id, created.hostCode)
    createdActivityId.value = created.id
    createdActivityTitle.value = created.title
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
    if (error instanceof ApiError && error.code === 'DUPLICATE_OPEN_ACTIVITY') {
      errorMessage.value =
        '此範本已有進行中的團購活動！您可以點擊上方「直接前往 +1」加入現有團購，或勾選「仍要另開新團」後再次送出。'
    } else {
      errorMessage.value = getErrorMessage(error, '建立活動失敗，請稍後再試')
    }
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

onMounted(() => {
  void initTemplates()
})
</script>

<template>
  <div class="max-w-2xl mx-auto space-y-6">
    <div class="flex items-center justify-between gap-4">
      <div>
        <h1 class="text-2xl font-bold tracking-tight text-slate-900">發起新活動</h1>
        <p class="mt-1 text-sm text-slate-600">
          填寫活動資訊或套用團購範本即可建立專屬 +1 頁面，建立後將產生一次性團主管理碼。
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
      <!-- 從團購範本快速帶入 -->
      <div class="rounded-xl border border-indigo-100 bg-indigo-50/50 p-4 space-y-3">
        <div class="flex items-center justify-between gap-2">
          <label
            for="template-selector"
            class="block text-sm font-semibold text-indigo-950"
          >
            ⚡ 從團購範本快速帶入（選填）
          </label>
          <RouterLink
            to="/templates"
            class="text-xs font-medium text-indigo-600 hover:underline"
          >
            瀏覽全部範本 →
          </RouterLink>
        </div>

        <select
          id="template-selector"
          v-model="selectedTemplateId"
          class="w-full rounded-lg border border-indigo-200 bg-white px-3.5 py-2 text-sm text-slate-900 focus:border-indigo-500 focus:outline-none focus:ring-2 focus:ring-indigo-200"
          :disabled="submitting"
          @change="handleTemplateSelectChange"
        >
          <option value="">不使用範本（手動填寫）</option>
          <option
            v-for="tpl in templates"
            :key="tpl.id"
            :value="tpl.id"
          >
            {{ tpl.name }}{{ tpl.activeActivityId ? '（🔥 進行中）' : '' }}
          </option>
        </select>

        <!-- 進行中活動防重複警示橫幅 -->
        <div
          v-if="selectedTemplate?.activeActivityId"
          class="rounded-xl border border-amber-300 bg-amber-50 p-4 space-y-3"
          role="alert"
        >
          <div class="flex flex-col sm:flex-row sm:items-center justify-between gap-2">
            <p class="text-sm font-semibold text-amber-900">
              🔥 此範本目前已有進行中的團購活動！
            </p>
            <RouterLink
              :to="`/activities/${selectedTemplate.activeActivityId}`"
              class="self-start sm:self-auto rounded-lg bg-emerald-600 px-3 py-1.5 text-xs font-semibold text-white hover:bg-emerald-700 transition-colors"
            >
              直接前往 +1
            </RouterLink>
          </div>
          <label class="flex items-start gap-2 text-xs text-amber-900 cursor-pointer">
            <input
              id="force-create-checkbox"
              v-model="forceCreate"
              type="checkbox"
              class="mt-0.5 rounded border-amber-400 text-indigo-600 focus:ring-indigo-500"
            />
            <span>我了解已有進行中團購，仍要另開新團（例如不同部門或樓層）</span>
          </label>
        </div>

        <!-- 範本預設菜單圖片預覽 -->
        <div
          v-if="selectedTemplate && selectedTemplate.images.length > 0"
          class="space-y-2"
        >
          <p class="text-xs font-medium text-indigo-900">
            範本預設菜單圖片（{{ selectedTemplate.images.length }} 張，建立活動時將自動複製）：
          </p>
          <div class="flex items-center gap-2 overflow-x-auto pb-1">
            <button
              v-for="(img, idx) in selectedTemplate.images"
              :key="img.id"
              type="button"
              class="shrink-0 overflow-hidden rounded-lg border border-indigo-200 bg-white hover:border-indigo-500 cursor-pointer"
              @click="
                previewLightboxIndex = idx;
                previewLightboxOpen = true;
              "
            >
              <img
                :src="getImageFullUrl(img.url)"
                :alt="img.originalFilename"
                class="h-16 w-16 object-cover"
              />
            </button>
          </div>
        </div>
      </div>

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
        :existing-count="templateImageCount"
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
      :share-url="createdShareUrl"
      :share-title="createdActivityTitle"
      :warning-message="uploadWarning"
      confirm-text="前往活動頁"
      @close="handleModalClose"
    />

    <ImageLightbox
      :open="previewLightboxOpen"
      :images="selectedTemplate?.images ?? []"
      :current-index="previewLightboxIndex"
      @update:current-index="previewLightboxIndex = $event"
      @close="previewLightboxOpen = false"
    />
  </div>
</template>
