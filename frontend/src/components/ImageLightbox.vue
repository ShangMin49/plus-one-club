<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted } from 'vue'
import { getImageFullUrl } from '@/api'
import type { ActivityImage } from '@/types/api'

const props = defineProps<{
  open: boolean
  images: ActivityImage[]
  currentIndex: number
}>()

const emit = defineEmits<{
  close: []
  'update:currentIndex': [index: number]
}>()

const currentImage = computed<ActivityImage | null>(() => {
  if (props.images.length === 0) {
    return null
  }
  const safeIndex = Math.max(0, Math.min(props.currentIndex, props.images.length - 1))
  return props.images[safeIndex] ?? null
})

const hasMultiple = computed(() => props.images.length > 1)

function showPrev(): void {
  if (!hasMultiple.value) {
    return
  }
  const nextIndex = (props.currentIndex - 1 + props.images.length) % props.images.length
  emit('update:currentIndex', nextIndex)
}

function showNext(): void {
  if (!hasMultiple.value) {
    return
  }
  const nextIndex = (props.currentIndex + 1) % props.images.length
  emit('update:currentIndex', nextIndex)
}

function handleKeydown(event: KeyboardEvent): void {
  if (!props.open) {
    return
  }
  if (event.key === 'Escape') {
    emit('close')
  } else if (event.key === 'ArrowLeft') {
    showPrev()
  } else if (event.key === 'ArrowRight') {
    showNext()
  }
}

onMounted(() => {
  window.addEventListener('keydown', handleKeydown)
})

onBeforeUnmount(() => {
  window.removeEventListener('keydown', handleKeydown)
})
</script>

<template>
  <div
    v-if="open && currentImage"
    class="fixed inset-0 z-50 flex flex-col items-center justify-center bg-slate-950/90 p-4 backdrop-blur-xs"
    role="dialog"
    aria-modal="true"
    aria-label="菜單圖片放大檢視"
    @click.self="emit('close')"
  >
    <div class="w-full max-w-5xl flex items-center justify-between text-white mb-3 px-1">
      <div class="text-sm font-medium truncate pr-4">
        <span>{{ currentImage.originalFilename }}</span>
        <span class="ml-2 text-xs text-slate-300">
          （{{ currentIndex + 1 }} / {{ images.length }}）
        </span>
      </div>
      <button
        type="button"
        class="rounded-lg bg-white/10 px-3 py-1.5 text-xs font-semibold text-white hover:bg-white/20 transition-colors cursor-pointer"
        @click="emit('close')"
      >
        關閉 (ESC)
      </button>
    </div>

    <div class="relative flex items-center justify-center w-full max-w-5xl max-h-[80vh]">
      <button
        v-if="hasMultiple"
        type="button"
        class="absolute left-2 z-10 rounded-full bg-slate-900/75 px-3.5 py-2.5 text-lg font-bold text-white hover:bg-slate-800 transition-colors cursor-pointer"
        aria-label="上一張圖片"
        @click="showPrev"
      >
        ‹
      </button>

      <img
        :src="getImageFullUrl(currentImage.url)"
        :alt="currentImage.originalFilename"
        class="max-h-[78vh] max-w-full rounded-xl object-contain shadow-2xl"
      />

      <button
        v-if="hasMultiple"
        type="button"
        class="absolute right-2 z-10 rounded-full bg-slate-900/75 px-3.5 py-2.5 text-lg font-bold text-white hover:bg-slate-800 transition-colors cursor-pointer"
        aria-label="下一張圖片"
        @click="showNext"
      >
        ›
      </button>
    </div>

    <p
      v-if="hasMultiple"
      class="mt-3 text-xs text-slate-300"
    >
      可使用鍵盤 ← / → 切換圖片，或按 ESC 關閉
    </p>
  </div>
</template>
