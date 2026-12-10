<script setup lang="ts">
import { ref } from 'vue'
import { getImageFullUrl } from '@/api'
import ImageLightbox from '@/components/ImageLightbox.vue'
import type { ActivityImage } from '@/types/api'

defineProps<{
  images: ActivityImage[]
  isHostMode: boolean
  deletingImageId?: string | null
}>()

const emit = defineEmits<{
  deleteImage: [image: ActivityImage]
}>()

const lightboxOpen = ref(false)
const activeIndex = ref(0)

function openLightbox(index: number): void {
  activeIndex.value = index
  lightboxOpen.value = true
}
</script>

<template>
  <section
    v-if="images.length > 0"
    class="rounded-3xl border border-warm-border bg-cream p-5 sm:p-6 shadow-xs space-y-4"
  >
    <div class="flex items-center justify-between gap-2">
      <div>
        <h2 class="text-base font-bold text-ink">
          菜單 / 活動圖片（{{ images.length }} 張）
        </h2>
        <p class="text-xs text-muted mt-0.5">點擊圖片可放大檢視並左右切換。</p>
      </div>
    </div>

    <div class="grid grid-cols-2 sm:grid-cols-3 md:grid-cols-5 gap-3">
      <div
        v-for="(image, index) in images"
        :key="image.id"
        class="group relative overflow-hidden rounded-2xl border border-warm-border bg-oat/60"
      >
        <button
          type="button"
          class="block w-full text-left focus:outline-none focus:ring-2 focus:ring-sage cursor-pointer"
          @click="openLightbox(index)"
        >
          <img
            :src="getImageFullUrl(image.url)"
            :alt="image.originalFilename"
            loading="lazy"
            class="h-32 w-full object-cover group-hover:scale-105 transition-transform duration-200"
          />
          <div class="px-2.5 py-2 bg-cream border-t border-warm-border/70">
            <p class="text-[11px] text-muted truncate">{{ image.originalFilename }}</p>
          </div>
        </button>

        <button
          v-if="isHostMode"
          type="button"
          class="absolute top-1.5 right-1.5 rounded-full bg-terracotta/95 px-2.5 py-1 text-[11px] font-semibold text-cream hover:bg-terracotta-hover disabled:opacity-50 transition-colors cursor-pointer"
          :disabled="deletingImageId === image.id"
          aria-label="刪除活動圖片"
          @click.stop="emit('deleteImage', image)"
        >
          {{ deletingImageId === image.id ? '刪除中' : '刪除' }}
        </button>
      </div>
    </div>

    <ImageLightbox
      :open="lightboxOpen"
      :images="images"
      :current-index="activeIndex"
      @update:current-index="activeIndex = $event"
      @close="lightboxOpen = false"
    />
  </section>
</template>
