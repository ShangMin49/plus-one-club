<script setup lang="ts">
import { RouterLink } from 'vue-router'
</script>

<template>
  <header class="sticky top-0 z-30 border-b border-warm-border/80 bg-cream/90 backdrop-blur-md">
    <div class="max-w-5xl mx-auto px-4 sm:px-6 lg:px-8 h-16 flex items-center justify-between gap-4">
      <RouterLink
        to="/"
        class="flex items-center gap-2.5 text-ink hover:text-sage-hover transition-colors"
      >
        <span
          class="inline-flex h-9 w-9 items-center justify-center rounded-full bg-sage text-cream font-bold text-base shadow-xs"
        >
          +1
        </span>
        <div class="leading-tight">
          <span class="block font-bold text-base tracking-tight">Plus One Club</span>
          <span class="block text-[11px] text-muted">揪團俱樂部</span>
        </div>
      </RouterLink>

      <nav class="flex items-center gap-1.5 sm:gap-2.5">
        <RouterLink
          to="/"
          class="text-sm font-medium text-muted hover:text-ink hover:bg-sage-pale/70 px-3 py-1.5 rounded-full transition-colors"
          active-class="text-sage-hover bg-sage-pale font-semibold"
        >
          活動大廳
        </RouterLink>
        <RouterLink
          to="/templates"
          class="text-sm font-medium text-muted hover:text-ink hover:bg-sage-pale/70 px-3 py-1.5 rounded-full transition-colors"
          active-class="text-sage-hover bg-sage-pale font-semibold"
        >
          團購範本
        </RouterLink>
        <RouterLink
          to="/create"
          class="inline-flex items-center gap-1.5 rounded-full bg-sage px-4 py-2 text-sm font-semibold text-cream shadow-xs hover:bg-sage-hover transition-colors"
        >
          <span aria-hidden="true">+</span>
          <span>發起新活動</span>
        </RouterLink>
      </nav>
    </div>
  </header>
</template>
