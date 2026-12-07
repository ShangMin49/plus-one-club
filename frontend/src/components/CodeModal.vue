<script setup lang="ts">
import { ref } from 'vue'

const props = defineProps<{
  open: boolean
  title: string
  description: string
  codeLabel: string
  code: string
  confirmText?: string
  warningMessage?: string | null
}>()

const emit = defineEmits<{
  close: []
}>()

const copied = ref(false)

async function copyCode(): Promise<void> {
  try {
    await navigator.clipboard.writeText(props.code)
    copied.value = true
    window.setTimeout(() => {
      copied.value = false
    }, 2000)
  } catch {
    copied.value = false
  }
}
</script>

<template>
  <div
    v-if="open"
    class="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/50 p-4 backdrop-blur-xs"
    role="dialog"
    aria-modal="true"
  >
    <div class="w-full max-w-md rounded-2xl bg-white p-6 shadow-xl border border-slate-200 space-y-5">
      <div class="space-y-1.5">
        <h2 class="text-lg font-bold text-slate-900">{{ title }}</h2>
        <p class="text-sm text-slate-600 leading-relaxed">{{ description }}</p>
      </div>

      <div class="rounded-xl border border-indigo-200 bg-indigo-50/70 p-4 space-y-2">
        <p class="text-xs font-medium text-indigo-700">{{ codeLabel }}</p>
        <div class="flex items-center justify-between gap-3">
          <code class="text-2xl font-mono font-bold tracking-widest text-indigo-950 select-all">
            {{ code }}
          </code>
          <button
            type="button"
            class="rounded-lg border border-indigo-300 bg-white px-3 py-1.5 text-xs font-semibold text-indigo-700 hover:bg-indigo-100 transition-colors cursor-pointer"
            @click="copyCode"
          >
            {{ copied ? '已複製！' : '一鍵複製' }}
          </button>
        </div>
        <p class="text-xs text-slate-500">
          系統已自動將此驗證碼儲存在本機瀏覽器中，建議同步備份以免換裝置後遺失。
        </p>
      </div>

      <div
        v-if="warningMessage"
        class="rounded-xl border border-amber-200 bg-amber-50 px-4 py-3 text-xs text-amber-800 leading-relaxed"
        role="alert"
      >
        {{ warningMessage }}
      </div>

      <div class="flex justify-end">
        <button
          type="button"
          class="w-full sm:w-auto rounded-lg bg-indigo-600 px-5 py-2.5 text-sm font-semibold text-white hover:bg-indigo-700 transition-colors cursor-pointer"
          @click="emit('close')"
        >
          {{ confirmText ?? '我知道了' }}
        </button>
      </div>
    </div>
  </div>
</template>
