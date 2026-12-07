<script setup lang="ts">
import AppHeader from '@/components/AppHeader.vue'
</script>

<template>
  <div class="min-h-screen flex flex-col bg-slate-50 text-slate-900">
    <AppHeader />
    <main class="flex-1 w-full max-w-5xl mx-auto px-4 sm:px-6 lg:px-8 py-8">
      <RouterView />
    </main>
    <footer class="border-t border-slate-200 bg-white py-5 text-center text-xs text-slate-500">
      Plus One Club（+1 揪團俱樂部）— 免登入、快速開團與跟團對帳工具
    </footer>
  </div>
</template>
