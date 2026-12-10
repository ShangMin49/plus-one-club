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
    class="fixed inset-0 z-50 flex items-center justify-center bg-ink/45 p-4 backdrop-blur-xs"
    role="dialog"
    aria-modal="true"
  >
    <div class="w-full max-w-md rounded-3xl bg-cream p-6 shadow-xl border border-warm-border space-y-5">
      <div class="space-y-1.5">
        <h2 class="text-lg font-bold text-ink">{{ title }}</h2>
        <p class="text-sm text-muted leading-relaxed">{{ description }}</p>
      </div>

      <div class="rounded-2xl border border-sage-soft/70 bg-sage-pale p-4 space-y-2">
        <p class="text-xs font-medium text-sage-hover">{{ codeLabel }}</p>
        <div class="flex items-center justify-between gap-3">
          <code class="text-2xl font-mono font-bold tracking-widest text-ink select-all">
            {{ code }}
          </code>
          <button
            type="button"
            class="rounded-full border border-sage-soft bg-cream px-3.5 py-1.5 text-xs font-semibold text-sage-hover hover:bg-sage-mist/60 transition-colors cursor-pointer"
            @click="copyCode"
          >
            {{ copiedCode ? '已複製！' : '一鍵複製' }}
          </button>
        </div>
        <p class="text-xs text-muted">
          系統已自動將此驗證碼儲存在本機瀏覽器中，建議同步備份以免換裝置後遺失。
        </p>
      </div>

      <div
        v-if="shareUrl"
        class="rounded-2xl border border-moss-border bg-moss-bg/85 p-4 space-y-3"
      >
        <div class="space-y-1">
          <p class="text-xs font-semibold text-moss">活動分享連結（不含團主管理碼，可安心分享給群組）</p>
          <p class="rounded-xl border border-moss-border/80 bg-cream px-3 py-2 text-xs font-mono text-ink break-all select-all">
            {{ shareUrl }}
          </p>
        </div>
        <div class="flex flex-wrap items-center gap-2">
          <button
            type="button"
            class="flex-1 rounded-full border border-moss-border bg-cream px-3.5 py-1.5 text-xs font-semibold text-moss hover:bg-moss-bg transition-colors cursor-pointer"
            @click="copyShareLink"
          >
            {{ copiedLink ? '已複製連結！' : '複製活動連結' }}
          </button>
          <button
            type="button"
            class="flex-1 rounded-full bg-moss px-3.5 py-1.5 text-xs font-semibold text-cream hover:bg-moss-hover transition-colors cursor-pointer"
            @click="copyInviteCopy"
          >
            {{ copiedInvite ? '已複製邀請文案！' : '複製揪團邀請文案' }}
          </button>
        </div>
      </div>

      <div
        v-if="warningMessage"
        class="rounded-2xl border border-wheat-border bg-wheat-bg px-4 py-3 text-xs text-wheat leading-relaxed"
        role="alert"
      >
        {{ warningMessage }}
      </div>

      <div class="flex justify-end">
        <button
          type="button"
          class="w-full sm:w-auto rounded-full bg-sage px-6 py-2.5 text-sm font-semibold text-cream hover:bg-sage-hover transition-colors cursor-pointer"
          @click="emit('close')"
        >
          {{ confirmText ?? '我知道了' }}
        </button>
      </div>
    </div>
  </div>
</template>
