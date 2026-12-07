<script setup lang="ts">
import { computed } from 'vue'
import type { ActivityCategory } from '@/types/api'
import { getCategoryMeta } from '@/utils/format'

const props = defineProps<{
  category: ActivityCategory
}>()

const meta = computed(() => getCategoryMeta(props.category))
</script>

<template>
  <span
    class="inline-flex items-center rounded-full border px-2.5 py-0.5 text-xs font-medium"
    :class="meta.badgeClass"
  >
    {{ meta.label }}
  </span>
</template>
