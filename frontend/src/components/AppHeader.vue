<script setup lang="ts">
import { RouterLink } from 'vue-router'
</script>

<template>
  <header class="sticky top-0 z-30 border-b border-slate-200 bg-white/95 backdrop-blur">
    <div class="max-w-5xl mx-auto px-4 sm:px-6 lg:px-8 h-16 flex items-center justify-between gap-4">
      <RouterLink
        to="/"
        class="flex items-center gap-2.5 text-slate-900 hover:text-indigo-600 transition-colors"
      >
        <span
          class="inline-flex h-9 w-9 items-center justify-center rounded-xl bg-indigo-600 text-white font-bold text-base shadow-sm"
        >
          +1
        </span>
        <div class="leading-tight">
          <span class="block font-bold text-base tracking-tight">Plus One Club</span>
          <span class="block text-[11px] text-slate-500">揪團俱樂部</span>
        </div>
      </RouterLink>

      <nav class="flex items-center gap-1.5 sm:gap-3">
        <RouterLink
          to="/"
          class="text-sm font-medium text-slate-600 hover:text-indigo-600 px-2.5 sm:px-3 py-2 rounded-lg transition-colors"
          active-class="text-indigo-600 bg-indigo-50"
        >
          活動大廳
        </RouterLink>
        <RouterLink
          to="/templates"
          class="text-sm font-medium text-slate-600 hover:text-indigo-600 px-2.5 sm:px-3 py-2 rounded-lg transition-colors"
          active-class="text-indigo-600 bg-indigo-50"
        >
          團購範本
        </RouterLink>
        <RouterLink
          to="/create"
          class="inline-flex items-center gap-1.5 rounded-lg bg-indigo-600 px-3 sm:px-3.5 py-2 text-sm font-semibold text-white shadow-sm hover:bg-indigo-700 transition-colors"
        >
          <span aria-hidden="true">+</span>
          <span>發起新活動</span>
        </RouterLink>
      </nav>
    </div>
  </header>
</template>
