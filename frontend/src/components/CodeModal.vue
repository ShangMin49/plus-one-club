<script setup lang="ts">
import { ref } from 'vue'
import { buildActivityInviteText, copyTextToClipboard } from '@/utils/share'

const props = defineProps<{
  open: boolean
  title: string
  description: string
  codeLabel: string
  code: string
  confirmText?: string
  warningMessage?: string | null
  shareUrl?: string | null
  shareTitle?: string | null
}>()

const emit = defineEmits<{
  close: []
}>()

const copiedCode = ref(false)
const copiedLink = ref(false)
const copiedInvite = ref(false)

async function copyCode(): Promise<void> {
  const ok = await copyTextToClipboard(props.code)
  copiedCode.value = ok
  if (ok) {
    window.setTimeout(() => {
      copiedCode.value = false
    }, 2000)
  }
}

async function copyShareLink(): Promise<void> {
  if (!props.shareUrl) {
    return
  }
  const ok = await copyTextToClipboard(props.shareUrl)
  copiedLink.value = ok
  if (ok) {
    window.setTimeout(() => {
      copiedLink.value = false
    }, 2000)
  }
}

async function copyInviteCopy(): Promise<void> {
  if (!props.shareUrl) {
    return
  }
  const inviteText = buildActivityInviteText(props.shareTitle ?? '', props.shareUrl)
  const ok = await copyTextToClipboard(inviteText)
  copiedInvite.value = ok
  if (ok) {
    window.setTimeout(() => {
      copiedInvite.value = false
    }, 2000)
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
            {{ copiedCode ? '已複製！' : '一鍵複製' }}
          </button>
        </div>
        <p class="text-xs text-slate-500">
          系統已自動將此驗證碼儲存在本機瀏覽器中，建議同步備份以免換裝置後遺失。
        </p>
      </div>

      <div
        v-if="shareUrl"
        class="rounded-xl border border-emerald-200 bg-emerald-50/70 p-4 space-y-3"
      >
        <div class="space-y-1">
          <p class="text-xs font-semibold text-emerald-800">活動分享連結（不含團主管理碼，可安心分享給群組）</p>
          <p class="rounded-lg border border-emerald-200 bg-white px-3 py-2 text-xs font-mono text-slate-700 break-all select-all">
            {{ shareUrl }}
          </p>
        </div>
        <div class="flex flex-wrap items-center gap-2">
          <button
            type="button"
            class="flex-1 rounded-lg border border-emerald-300 bg-white px-3 py-1.5 text-xs font-semibold text-emerald-800 hover:bg-emerald-100 transition-colors cursor-pointer"
            @click="copyShareLink"
          >
            {{ copiedLink ? '已複製連結！' : '複製活動連結' }}
          </button>
          <button
            type="button"
            class="flex-1 rounded-lg bg-emerald-600 px-3 py-1.5 text-xs font-semibold text-white hover:bg-emerald-700 transition-colors cursor-pointer"
            @click="copyInviteCopy"
          >
            {{ copiedInvite ? '已複製邀請文案！' : '複製揪團邀請文案' }}
          </button>
        </div>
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
