<script setup lang="ts">
import { computed, onBeforeUnmount, ref, watch } from 'vue'
import {
  formatFileSize,
  IMAGE_ACCEPT_ATTRIBUTE,
  MAX_IMAGES_PER_ACTIVITY,
  validateImageFiles,
} from '@/utils/image'

interface PreviewItem {
  file: File
  url: string
}

const props = withDefaults(
  defineProps<{
    modelValue: File[]
    existingCount?: number
    disabled?: boolean
    hintText?: string
    highlightHint?: boolean
  }>(),
  {
    existingCount: 0,
    disabled: false,
    hintText: undefined,
    highlightHint: false,
  },
)

const emit = defineEmits<{
  'update:modelValue': [files: File[]]
}>()

const fileInputRef = ref<HTMLInputElement | null>(null)
const validationErrors = ref<string[]>([])
const previewItems = ref<PreviewItem[]>([])

const totalSelected = computed(() => props.existingCount + props.modelValue.length)
const remainingSlots = computed(() => Math.max(0, MAX_IMAGES_PER_ACTIVITY - totalSelected.value))

function syncPreviews(files: File[]): void {
  const existingMap = new Map<File, string>()
  for (const item of previewItems.value) {
    existingMap.set(item.file, item.url)
  }

  const nextItems: PreviewItem[] = files.map((file) => {
    const existingUrl = existingMap.get(file)
    if (existingUrl) {
      existingMap.delete(file)
      return { file, url: existingUrl }
    }
    return { file, url: URL.createObjectURL(file) }
  })

  for (const staleUrl of existingMap.values()) {
    URL.revokeObjectURL(staleUrl)
  }

  previewItems.value = nextItems
}

watch(
  () => props.modelValue,
  (files) => {
    syncPreviews(files)
  },
  { immediate: true },
)

onBeforeUnmount(() => {
  for (const item of previewItems.value) {
    URL.revokeObjectURL(item.url)
  }
})

function handleFilesAdded(incoming: File[]): void {
  if (incoming.length === 0) {
    return
  }
  const { validFiles, errors } = validateImageFiles(incoming, totalSelected.value)
  validationErrors.value = errors

  if (validFiles.length > 0) {
    emit('update:modelValue', [...props.modelValue, ...validFiles])
  }
}

function onInputChange(event: Event): void {
  const target = event.target as HTMLInputElement
  const selected = target.files ? Array.from(target.files) : []
  handleFilesAdded(selected)
  target.value = ''
}

function removeFile(index: number): void {
  validationErrors.value = []
  const next = props.modelValue.filter((_, idx) => idx !== index)
  emit('update:modelValue', next)
}

function openPicker(): void {
  if (!props.disabled && remainingSlots.value > 0) {
    fileInputRef.value?.click()
  }
}
</script>

<template>
  <div class="space-y-3">
    <div class="flex flex-wrap items-center justify-between gap-2">
      <label class="block text-sm font-medium text-slate-700">
        菜單 / 活動附圖（選填，最多 {{ MAX_IMAGES_PER_ACTIVITY }} 張）
      </label>
      <span class="text-xs text-slate-500">
        已選 {{ modelValue.length }} 張・剩餘可上傳 {{ remainingSlots }} 張
      </span>
    </div>

    <div
      v-if="hintText"
      class="rounded-xl px-3.5 py-2.5 text-xs leading-relaxed border"
      :class="
        highlightHint
          ? 'border-amber-200 bg-amber-50 text-amber-800 font-medium'
          : 'border-slate-200 bg-slate-50 text-slate-600'
      "
    >
      {{ hintText }}
    </div>

    <div
      class="rounded-xl border-2 border-dashed p-4 text-center transition-colors"
      :class="
        disabled || remainingSlots === 0
          ? 'border-slate-200 bg-slate-50 text-slate-400'
          : 'border-slate-300 bg-slate-50/50 hover:border-indigo-400 hover:bg-indigo-50/30 cursor-pointer'
      "
      @click="openPicker"
    >
      <input
        ref="fileInputRef"
        type="file"
        multiple
        :accept="IMAGE_ACCEPT_ATTRIBUTE"
        :disabled="disabled || remainingSlots === 0"
        class="hidden"
        @change="onInputChange"
      />
      <p class="text-sm font-medium text-slate-700">
        {{
          remainingSlots === 0
            ? `已達 ${MAX_IMAGES_PER_ACTIVITY} 張上限`
            : '點擊選擇圖片（支援多選）'
        }}
      </p>
      <p class="mt-1 text-xs text-slate-500">
        支援 JPEG、PNG、WebP、GIF，單張上限 5 MB
      </p>
    </div>

    <div
      v-if="validationErrors.length > 0"
      class="rounded-lg border border-rose-200 bg-rose-50 px-3.5 py-2.5 space-y-1 text-xs text-rose-700"
      role="alert"
    >
      <p
        v-for="(err, idx) in validationErrors"
        :key="idx"
      >
        {{ err }}
      </p>
    </div>

    <div
      v-if="previewItems.length > 0"
      class="grid grid-cols-2 sm:grid-cols-3 gap-3"
    >
      <div
        v-for="(item, index) in previewItems"
        :key="`${item.file.name}-${item.file.size}-${index}`"
        class="group relative overflow-hidden rounded-xl border border-slate-200 bg-white"
      >
        <img
          :src="item.url"
          :alt="item.file.name"
          class="h-28 w-full object-cover bg-slate-100"
        />
        <div class="p-2 text-[11px] text-slate-600 truncate">
          <p class="font-medium text-slate-800 truncate">{{ item.file.name }}</p>
          <p class="text-slate-400">{{ formatFileSize(item.file.size) }}</p>
        </div>
        <button
          type="button"
          class="absolute top-1.5 right-1.5 rounded-full bg-slate-900/75 px-2 py-0.5 text-[11px] font-semibold text-white hover:bg-rose-600 transition-colors cursor-pointer"
          :disabled="disabled"
          aria-label="移除待傳圖片"
          @click.stop="removeFile(index)"
        >
          ✕
        </button>
      </div>
    </div>
  </div>
</template>
