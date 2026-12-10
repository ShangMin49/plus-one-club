<script setup lang="ts">
import { ref } from 'vue'
import ImageUploader from '@/components/ImageUploader.vue'
import type { ActivityStatus } from '@/types/api'
import { MAX_IMAGES_PER_ACTIVITY } from '@/utils/image'

const props = defineProps<{
  hostCode: string | null
  activityStatus: ActivityStatus
  closing: boolean
  currentImageCount: number
  uploadingImages: boolean
}>()

const emit = defineEmits<{
  applyHostCode: [code: string]
  clearHostCode: []
  closeActivity: []
  uploadImages: [files: File[]]
}>()

const inputCode = ref('')
const showConfirmClose = ref(false)
const pendingFiles = ref<File[]>([])

function handleApply(): void {
  const normalized = inputCode.value.trim().toUpperCase()
  if (!normalized) {
    return
  }
  emit('applyHostCode', normalized)
  inputCode.value = ''
}

function handleConfirmClose(): void {
  showConfirmClose.value = false
  emit('closeActivity')
}

function handleUpload(): void {
  if (pendingFiles.value.length === 0 || props.uploadingImages) {
    return
  }
  emit('uploadImages', [...pendingFiles.value])
  pendingFiles.value = []
}
</script>

<template>
  <section class="rounded-3xl border border-warm-border bg-cream p-5 sm:p-6 shadow-xs space-y-4">
    <div class="flex flex-wrap items-center justify-between gap-2">
      <div>
        <h2 class="text-base font-bold text-ink">團主管理面板</h2>
        <p class="text-xs text-muted mt-0.5">
          驗證團主管理碼後，可逐筆標記收款／確認名單、補傳或刪除菜單圖片、移除異常報名或關閉活動。
        </p>
      </div>
      <span
        v-if="hostCode"
        class="inline-flex items-center rounded-full bg-sage-pale px-3.5 py-1 text-xs font-semibold text-sage-hover ring-1 ring-inset ring-sage-soft/60"
      >
        團主碼：{{ hostCode }}
      </span>
    </div>

    <div
      v-if="!hostCode"
      class="flex flex-col sm:flex-row gap-2.5"
    >
      <input
        v-model="inputCode"
        type="text"
        placeholder="輸入 6 碼團主管理碼（如 H3K8M1）"
        class="flex-1 rounded-full border border-warm-border bg-oat/50 px-4 py-2 text-sm uppercase tracking-wider text-ink placeholder:normal-case placeholder:tracking-normal placeholder:text-subtle focus:bg-cream focus:border-sage focus:outline-none focus:ring-2 focus:ring-sage-soft/50"
        @keyup.enter="handleApply"
      />
      <button
        type="button"
        class="rounded-full bg-ink px-5 py-2 text-sm font-semibold text-cream hover:bg-ink/90 transition-colors cursor-pointer"
        @click="handleApply"
      >
        啟用團主模式
      </button>
    </div>

    <div
      v-else
      class="space-y-4"
    >
      <div class="flex flex-wrap items-center justify-between gap-3 rounded-2xl bg-sage-mist/45 p-4 border border-warm-border">
        <div class="text-sm text-ink">
          <p class="font-medium">已載入團主管理碼，可直接於下方名單操作確認與移除。</p>
          <p class="text-xs text-muted mt-0.5">
            {{
              activityStatus === 'OPEN'
                ? '關閉活動後將停止新報名，但您仍可繼續核對名單。'
                : '此活動已關閉，您仍可繼續核對收款與確認名單。'
            }}
          </p>
        </div>

        <div class="flex flex-wrap items-center gap-2">
          <template v-if="activityStatus === 'OPEN'">
            <button
              v-if="!showConfirmClose"
              type="button"
              class="rounded-full bg-terracotta px-4 py-2 text-xs font-semibold text-cream hover:bg-terracotta-hover transition-colors cursor-pointer disabled:opacity-50"
              :disabled="closing"
              @click="showConfirmClose = true"
            >
              關閉活動
            </button>
            <div
              v-else
              class="flex items-center gap-2"
            >
              <span class="text-xs font-medium text-terracotta">確定要關閉活動？</span>
              <button
                type="button"
                class="rounded-full bg-terracotta px-3.5 py-1.5 text-xs font-semibold text-cream hover:bg-terracotta-hover transition-colors cursor-pointer disabled:opacity-50"
                :disabled="closing"
                @click="handleConfirmClose"
              >
                {{ closing ? '處理中...' : '確定關閉' }}
              </button>
              <button
                type="button"
                class="rounded-full border border-warm-border bg-cream px-3.5 py-1.5 text-xs font-medium text-muted hover:bg-sage-mist/50 transition-colors cursor-pointer"
                :disabled="closing"
                @click="showConfirmClose = false"
              >
                取消
              </button>
            </div>
          </template>

          <button
            type="button"
            class="rounded-full border border-warm-border bg-cream px-3.5 py-2 text-xs font-medium text-muted hover:bg-sage-mist/50 transition-colors cursor-pointer"
            @click="emit('clearHostCode')"
          >
            離開團主模式
          </button>
        </div>
      </div>

      <!-- 團主補傳菜單圖片 -->
      <div class="rounded-2xl border border-warm-border bg-oat/60 p-4 space-y-3">
        <ImageUploader
          v-model="pendingFiles"
          :existing-count="currentImageCount"
          :disabled="uploadingImages"
          :hint-text="
            currentImageCount >= MAX_IMAGES_PER_ACTIVITY
              ? `目前已上傳 ${currentImageCount} 張，已達上限；若要更換請先從畫廊刪除舊圖。`
              : `目前已上傳 ${currentImageCount} / ${MAX_IMAGES_PER_ACTIVITY} 張，可於此補傳菜單或附圖。`
          "
        />
        <div
          v-if="pendingFiles.length > 0"
          class="flex justify-end"
        >
          <button
            type="button"
            class="rounded-full bg-sage px-5 py-2 text-xs font-semibold text-cream hover:bg-sage-hover disabled:opacity-50 transition-colors cursor-pointer"
            :disabled="uploadingImages"
            @click="handleUpload"
          >
            {{ uploadingImages ? '上傳中...' : `上傳 ${pendingFiles.length} 張圖片` }}
          </button>
        </div>
      </div>
    </div>
  </section>
</template>
