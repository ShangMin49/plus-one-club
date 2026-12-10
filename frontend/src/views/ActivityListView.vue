<script setup lang="ts">
import { onMounted, ref, watch } from 'vue'
import { RouterLink } from 'vue-router'
import { getErrorMessage, listActivities } from '@/api'
import ActivityCard from '@/components/ActivityCard.vue'
import type { ActivityCategory, ActivityStatus, ActivitySummary } from '@/types/api'
import { CATEGORY_OPTIONS } from '@/utils/format'

const selectedStatus = ref<ActivityStatus>('OPEN')
const selectedCategory = ref<ActivityCategory | 'ALL'>('ALL')
const activities = ref<ActivitySummary[]>([])
const loading = ref(false)
const errorMessage = ref<string | null>(null)

async function fetchActivities(): Promise<void> {
  loading.value = true
  errorMessage.value = null
  try {
    activities.value = await listActivities({
      status: selectedStatus.value,
      category: selectedCategory.value === 'ALL' ? undefined : selectedCategory.value,
    })
  } catch (error) {
    errorMessage.value = getErrorMessage(error, '無法載入活動列表，請確認後端服務是否已啟動')
  } finally {
    loading.value = false
  }
}

watch([selectedStatus, selectedCategory], () => {
  void fetchActivities()
})

onMounted(() => {
  void fetchActivities()
})
</script>

<template>
  <div class="space-y-6">
    <!-- 頂部 Hero 與狀態切換 -->
    <section class="flex flex-col sm:flex-row sm:items-end justify-between gap-4">
      <div>
        <h1 class="text-2xl sm:text-3xl font-bold tracking-tight text-ink">活動大廳</h1>
        <p class="mt-1.5 text-sm text-muted">
          免登入快速跟團 +1，即時掌握名額進度與對帳狀態。
        </p>
      </div>

      <div class="inline-flex rounded-full bg-sage-mist p-1 self-start sm:self-auto border border-warm-border/70">
        <button
          type="button"
          class="rounded-full px-4 py-1.5 text-sm font-semibold transition-all cursor-pointer"
          :class="
            selectedStatus === 'OPEN'
              ? 'bg-cream text-sage-hover shadow-xs'
              : 'text-muted hover:text-ink'
          "
          @click="selectedStatus = 'OPEN'"
        >
          進行中
        </button>
        <button
          type="button"
          class="rounded-full px-4 py-1.5 text-sm font-semibold transition-all cursor-pointer"
          :class="
            selectedStatus === 'CLOSED'
              ? 'bg-cream text-sage-hover shadow-xs'
              : 'text-muted hover:text-ink'
          "
          @click="selectedStatus = 'CLOSED'"
        >
          已結束
        </button>
      </div>
    </section>

    <!-- 分類篩選標籤 -->
    <section
      aria-label="活動分類篩選"
      class="flex flex-wrap items-center gap-2"
    >
      <button
        type="button"
        class="rounded-full border px-4 py-1.5 text-xs font-semibold transition-colors cursor-pointer"
        :class="
          selectedCategory === 'ALL'
            ? 'border-sage bg-sage text-cream shadow-xs'
            : 'border-warm-border bg-cream text-muted hover:border-sage-soft hover:text-ink'
        "
        @click="selectedCategory = 'ALL'"
      >
        全部
      </button>

      <button
        v-for="cat in CATEGORY_OPTIONS"
        :key="cat.value"
        type="button"
        class="rounded-full border px-4 py-1.5 text-xs font-semibold transition-colors cursor-pointer"
        :class="
          selectedCategory === cat.value
            ? 'border-sage bg-sage text-cream shadow-xs'
            : 'border-warm-border bg-cream text-muted hover:border-sage-soft hover:text-ink'
        "
        @click="selectedCategory = cat.value"
      >
        {{ cat.label }}
      </button>
    </section>

    <!-- 錯誤訊息 -->
    <div
      v-if="errorMessage"
      class="rounded-3xl border border-terracotta-border bg-terracotta-bg p-4 sm:p-5 flex flex-col sm:flex-row sm:items-center justify-between gap-3"
      role="alert"
    >
      <p class="text-sm text-terracotta">{{ errorMessage }}</p>
      <button
        type="button"
        class="self-start sm:self-auto rounded-full border border-terracotta-border bg-cream px-4 py-1.5 text-xs font-semibold text-terracotta hover:bg-terracotta-bg cursor-pointer"
        @click="fetchActivities"
      >
        重新整理
      </button>
    </div>

    <!-- 載入中 Skeleton -->
    <div
      v-else-if="loading"
      class="grid grid-cols-1 md:grid-cols-2 gap-4"
    >
      <div
        v-for="n in 4"
        :key="n"
        class="h-48 rounded-3xl border border-warm-border bg-cream p-5 animate-pulse space-y-3"
      >
        <div class="h-5 w-24 rounded-full bg-sage-mist" />
        <div class="h-6 w-3/4 rounded-full bg-sage-mist" />
        <div class="h-4 w-full rounded-full bg-sage-pale" />
        <div class="h-2.5 w-full rounded-full bg-sage-mist mt-6" />
      </div>
    </div>

    <!-- 空狀態 -->
    <div
      v-else-if="activities.length === 0"
      class="rounded-3xl border border-dashed border-warm-border bg-cream/90 px-6 py-14 text-center space-y-4"
    >
      <p class="text-base font-semibold text-ink">
        目前沒有符合條件的{{ selectedStatus === 'OPEN' ? '進行中' : '已結束' }}活動
      </p>
      <p class="text-sm text-muted">
        試著切換其他分類，或直接發起一個新揪團！
      </p>
      <RouterLink
        to="/create"
        class="inline-flex items-center gap-1.5 rounded-full bg-sage px-5 py-2.5 text-sm font-semibold text-cream hover:bg-sage-hover transition-colors shadow-xs"
      >
        <span>+</span>
        <span>發起新活動</span>
      </RouterLink>
    </div>

    <!-- 活動卡片列表 -->
    <div
      v-else
      class="grid grid-cols-1 md:grid-cols-2 gap-5"
    >
      <ActivityCard
        v-for="activity in activities"
        :key="activity.id"
        :activity="activity"
      />
    </div>
  </div>
</template>
