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
    class="group block rounded-2xl border border-slate-200 bg-white p-5 shadow-xs hover:border-indigo-300 hover:shadow-md transition-all"
  >
    <div class="flex items-start justify-between gap-3 mb-3">
      <div class="flex flex-wrap items-center gap-2">
        <CategoryBadge :category="activity.category" />
        <span
          class="inline-flex items-center rounded-full px-2.5 py-0.5 text-xs font-medium"
          :class="
            isOpen
              ? 'bg-emerald-50 text-emerald-700 ring-1 ring-inset ring-emerald-200'
              : 'bg-slate-100 text-slate-600 ring-1 ring-inset ring-slate-200'
          "
        >
          {{ statusLabel }}
        </span>
        <span
          v-if="isOpen && expired"
          class="inline-flex items-center rounded-full bg-amber-50 px-2.5 py-0.5 text-xs font-medium text-amber-700 ring-1 ring-inset ring-amber-200"
        >
          已截止
        </span>
        <span
          v-if="activity.imageCount > 0"
          class="inline-flex items-center rounded-full bg-indigo-50 px-2.5 py-0.5 text-xs font-medium text-indigo-700 ring-1 ring-inset ring-indigo-200"
        >
          附 {{ activity.imageCount }} 張菜單圖
        </span>
      </div>
    </div>

    <h3
      class="text-lg font-bold text-slate-900 group-hover:text-indigo-600 transition-colors line-clamp-2 mb-1.5"
    >
      {{ activity.title }}
    </h3>

    <p
      v-if="activity.description"
      class="text-sm text-slate-600 line-clamp-2 mb-4"
    >
      {{ activity.description }}
    </p>
    <p
      v-else
      class="text-sm text-slate-400 italic mb-4"
    >
      尚無補充說明
    </p>

    <ProgressBar
      :current-count="activity.currentCount"
      :max-capacity="activity.maxCapacity"
      class="mb-4"
    />

    <div class="flex flex-wrap items-center justify-between gap-2 pt-3 border-t border-slate-100 text-xs text-slate-500">
      <span>團主：<strong class="text-slate-700 font-medium">{{ activity.hostName }}</strong></span>
      <span>截止：{{ formatDateTime(activity.deadline) }}</span>
    </div>
  </RouterLink>
</template>
