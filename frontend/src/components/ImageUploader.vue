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
      <label class="block text-sm font-medium text-ink">
        菜單 / 活動附圖（選填，最多 {{ MAX_IMAGES_PER_ACTIVITY }} 張）
      </label>
      <span class="text-xs text-muted">
        已選 {{ modelValue.length }} 張・剩餘可上傳 {{ remainingSlots }} 張
      </span>
    </div>

    <div
      v-if="hintText"
      class="rounded-2xl px-4 py-2.5 text-xs leading-relaxed border"
      :class="
        highlightHint
          ? 'border-wheat-border bg-wheat-bg text-wheat font-medium'
          : 'border-warm-border bg-oat/70 text-muted'
      "
    >
      {{ hintText }}
    </div>

    <div
      class="rounded-2xl border-2 border-dashed p-5 text-center transition-colors"
      :class="
        disabled || remainingSlots === 0
          ? 'border-warm-border bg-sage-mist/40 text-subtle'
          : 'border-warm-border bg-oat/50 hover:border-sage hover:bg-sage-pale/60 cursor-pointer'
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
      <p class="text-sm font-medium text-ink">
        {{
          remainingSlots === 0
            ? `已達 ${MAX_IMAGES_PER_ACTIVITY} 張上限`
            : '點擊選擇圖片（支援多選）'
        }}
      </p>
      <p class="mt-1 text-xs text-muted">
        支援 JPEG、PNG、WebP、GIF，單張上限 5 MB
      </p>
    </div>

    <div
      v-if="validationErrors.length > 0"
      class="rounded-2xl border border-terracotta-border bg-terracotta-bg px-4 py-2.5 space-y-1 text-xs text-terracotta"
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
        class="group relative overflow-hidden rounded-2xl border border-warm-border bg-cream"
      >
        <img
          :src="item.url"
          :alt="item.file.name"
          class="h-28 w-full object-cover bg-sage-mist/50"
        />
        <div class="p-2.5 text-[11px] text-muted truncate">
          <p class="font-medium text-ink truncate">{{ item.file.name }}</p>
          <p class="text-subtle">{{ formatFileSize(item.file.size) }}</p>
        </div>
        <button
          type="button"
          class="absolute top-1.5 right-1.5 rounded-full bg-ink/75 px-2 py-0.5 text-[11px] font-semibold text-cream hover:bg-terracotta transition-colors cursor-pointer"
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
