<script setup lang="ts">
import { computed } from 'vue'
import { RouterLink } from 'vue-router'
import CategoryBadge from '@/components/CategoryBadge.vue'
import ProgressBar from '@/components/ProgressBar.vue'
import type { ActivitySummary } from '@/types/api'
import { formatDateTime, getStatusLabel, isDeadlinePassed } from '@/utils/format'

const props = defineProps<{
  activity: ActivitySummary
}>()

const expired = computed(() => isDeadlinePassed(props.activity.deadline))
const statusLabel = computed(() => getStatusLabel(props.activity.status))
const isOpen = computed(() => props.activity.status === 'OPEN')
</script>

<template>
  <RouterLink
    :to="`/activities/${activity.id}`"
    class="group block rounded-3xl border border-warm-border bg-cream p-5 sm:p-6 shadow-xs hover:border-sage-soft hover:shadow-md hover:-translate-y-0.5 transition-all"
  >
    <div class="flex items-start justify-between gap-3 mb-3.5">
      <div class="flex flex-wrap items-center gap-2">
        <CategoryBadge :category="activity.category" />
        <span
          class="inline-flex items-center rounded-full px-2.5 py-0.5 text-xs font-medium"
          :class="
            isOpen
              ? 'bg-moss-bg text-moss ring-1 ring-inset ring-moss-border'
              : 'bg-sage-mist/80 text-muted ring-1 ring-inset ring-warm-border'
          "
        >
          {{ statusLabel }}
        </span>
        <span
          v-if="isOpen && expired"
          class="inline-flex items-center rounded-full bg-wheat-bg px-2.5 py-0.5 text-xs font-medium text-wheat ring-1 ring-inset ring-wheat-border"
        >
          已截止
        </span>
        <span
          v-if="activity.imageCount > 0"
          class="inline-flex items-center rounded-full bg-sage-pale px-2.5 py-0.5 text-xs font-medium text-sage-hover ring-1 ring-inset ring-sage-soft/60"
        >
          附 {{ activity.imageCount }} 張菜單圖
        </span>
      </div>
    </div>

    <h3
      class="text-lg font-bold text-ink group-hover:text-sage-hover transition-colors line-clamp-2 mb-1.5"
    >
      {{ activity.title }}
    </h3>

    <p
      v-if="activity.description"
      class="text-sm text-muted line-clamp-2 mb-4 leading-relaxed"
    >
      {{ activity.description }}
    </p>
    <p
      v-else
      class="text-sm text-subtle italic mb-4"
    >
      尚無補充說明
    </p>

    <ProgressBar
      :current-count="activity.currentCount"
      :max-capacity="activity.maxCapacity"
      class="mb-4"
    />

    <div class="flex flex-wrap items-center justify-between gap-2 pt-3.5 border-t border-warm-border/70 text-xs text-muted">
      <span>團主：<strong class="text-ink font-medium">{{ activity.hostName }}</strong></span>
      <span>截止：{{ formatDateTime(activity.deadline) }}</span>
    </div>
  </RouterLink>
</template>
