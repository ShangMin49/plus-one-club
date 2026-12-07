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
        <h1 class="text-2xl sm:text-3xl font-bold tracking-tight text-slate-900">活動大廳</h1>
        <p class="mt-1 text-sm text-slate-600">
          免登入快速跟團 +1，即時掌握名額進度與對帳狀態。
        </p>
      </div>

      <div class="inline-flex rounded-xl bg-slate-200/80 p-1 self-start sm:self-auto">
        <button
          type="button"
          class="rounded-lg px-4 py-1.5 text-sm font-semibold transition-all cursor-pointer"
          :class="
            selectedStatus === 'OPEN'
              ? 'bg-white text-indigo-700 shadow-xs'
              : 'text-slate-600 hover:text-slate-900'
          "
          @click="selectedStatus = 'OPEN'"
        >
          進行中
        </button>
        <button
          type="button"
          class="rounded-lg px-4 py-1.5 text-sm font-semibold transition-all cursor-pointer"
          :class="
            selectedStatus === 'CLOSED'
              ? 'bg-white text-indigo-700 shadow-xs'
              : 'text-slate-600 hover:text-slate-900'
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
        class="rounded-full border px-3.5 py-1.5 text-xs font-semibold transition-colors cursor-pointer"
        :class="
          selectedCategory === 'ALL'
            ? 'border-indigo-600 bg-indigo-600 text-white'
            : 'border-slate-200 bg-white text-slate-600 hover:border-indigo-300 hover:text-indigo-700'
        "
        @click="selectedCategory = 'ALL'"
      >
        全部
      </button>

      <button
        v-for="cat in CATEGORY_OPTIONS"
        :key="cat.value"
        type="button"
        class="rounded-full border px-3.5 py-1.5 text-xs font-semibold transition-colors cursor-pointer"
        :class="
          selectedCategory === cat.value
            ? 'border-indigo-600 bg-indigo-600 text-white'
            : 'border-slate-200 bg-white text-slate-600 hover:border-indigo-300 hover:text-indigo-700'
        "
        @click="selectedCategory = cat.value"
      >
        {{ cat.label }}
      </button>
    </section>

    <!-- 錯誤訊息 -->
    <div
      v-if="errorMessage"
      class="rounded-2xl border border-rose-200 bg-rose-50 p-4 flex flex-col sm:flex-row sm:items-center justify-between gap-3"
      role="alert"
    >
      <p class="text-sm text-rose-700">{{ errorMessage }}</p>
      <button
        type="button"
        class="self-start sm:self-auto rounded-lg border border-rose-300 bg-white px-3 py-1.5 text-xs font-semibold text-rose-700 hover:bg-rose-100 cursor-pointer"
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
        class="h-48 rounded-2xl border border-slate-200 bg-white p-5 animate-pulse space-y-3"
      >
        <div class="h-5 w-24 rounded-full bg-slate-200" />
        <div class="h-6 w-3/4 rounded bg-slate-200" />
        <div class="h-4 w-full rounded bg-slate-100" />
        <div class="h-2 w-full rounded-full bg-slate-200 mt-6" />
      </div>
    </div>

    <!-- 空狀態 -->
    <div
      v-else-if="activities.length === 0"
      class="rounded-2xl border border-dashed border-slate-300 bg-white px-6 py-14 text-center space-y-4"
    >
      <p class="text-base font-semibold text-slate-700">
        目前沒有符合條件的{{ selectedStatus === 'OPEN' ? '進行中' : '已結束' }}活動
      </p>
      <p class="text-sm text-slate-500">
        試著切換其他分類，或直接發起一個新揪團！
      </p>
      <RouterLink
        to="/create"
        class="inline-flex items-center gap-1.5 rounded-lg bg-indigo-600 px-4 py-2 text-sm font-semibold text-white hover:bg-indigo-700 transition-colors"
      >
        <span>+</span>
        <span>發起新活動</span>
      </RouterLink>
    </div>

    <!-- 活動卡片列表 -->
    <div
      v-else
      class="grid grid-cols-1 md:grid-cols-2 gap-4"
    >
      <ActivityCard
        v-for="activity in activities"
        :key="activity.id"
        :activity="activity"
      />
    </div>
  </div>
</template>
