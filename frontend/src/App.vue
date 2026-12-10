<script setup lang="ts">
import AppHeader from '@/components/AppHeader.vue'
</script>

<template>
  <div class="relative min-h-screen flex flex-col bg-oat text-ink">
    <!-- 全局日系柔和有機色塊與手繪曲線背景裝飾 -->
    <div
      class="pointer-events-none fixed inset-0 -z-10 overflow-hidden"
      aria-hidden="true"
    >
      <svg
        class="absolute -top-24 -left-24 w-[440px] h-[440px] text-sage-mist/60"
        viewBox="0 0 400 400"
        fill="none"
      >
        <path
          d="M72.5 48.2C131.8 8.7 224.3 15.1 285.4 61.9C346.5 108.7 376.1 195.8 345.2 266.3C314.3 336.8 222.8 390.6 141.7 371.1C60.6 351.6 -10.1 258.8 5.2 176.2C20.5 93.6 13.2 87.7 72.5 48.2Z"
          fill="currentColor"
        />
      </svg>

      <svg
        class="absolute -bottom-28 -right-20 w-[480px] h-[480px] text-sage-pale/80"
        viewBox="0 0 420 420"
        fill="none"
      >
        <path
          d="M320.4 55.3C382.1 99.6 411.5 189.2 385.6 266.8C359.7 344.4 278.5 410 194.2 405.8C109.9 401.6 22.5 327.6 11.4 242.1C0.3 156.6 65.5 59.6 146.9 32.8C228.3 6 258.7 11 320.4 55.3Z"
          fill="currentColor"
        />
      </svg>

      <svg
        class="absolute top-1/4 right-0 w-72 h-72 text-sage/15"
        viewBox="0 0 280 280"
        fill="none"
      >
        <path
          d="M15 245C68 182 128 196 172 138C216 80 228 32 268 16"
          stroke="currentColor"
          stroke-width="2"
          stroke-linecap="round"
        />
        <path
          d="M42 262C94 205 152 216 196 160C236 108 248 64 276 48"
          stroke="currentColor"
          stroke-width="1.25"
          stroke-linecap="round"
          stroke-dasharray="4 6"
        />
      </svg>

      <svg
        class="absolute bottom-1/4 left-0 w-64 h-64 text-sage/15"
        viewBox="0 0 260 260"
        fill="none"
      >
        <path
          d="M-10 42C44 62 72 118 128 134C184 150 210 194 242 246"
          stroke="currentColor"
          stroke-width="1.75"
          stroke-linecap="round"
        />
      </svg>
    </div>

    <AppHeader />
    <main class="flex-1 w-full max-w-5xl mx-auto px-4 sm:px-6 lg:px-8 py-8 sm:py-10">
      <RouterView />
    </main>
    <footer class="border-t border-warm-border/80 bg-cream/85 backdrop-blur-xs py-6 text-center text-xs text-muted">
      Plus One Club（+1 揪團俱樂部）— 免登入、溫潤好用的日常開團與跟團對帳工具
    </footer>
  </div>
</template>
