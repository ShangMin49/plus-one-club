<script setup lang="ts">
import { ref } from 'vue'
import type { ActivityStatus, Registration } from '@/types/api'
import { formatDateTime } from '@/utils/format'

const props = defineProps<{
  registrations: Registration[]
  activityStatus: ActivityStatus
  isHostMode: boolean
  savedCancelCodes: Record<string, string>
  busyRegistrationId?: string | null
}>()

const emit = defineEmits<{
  toggleConfirm: [registration: Registration]
  cancelBySavedCode: [registration: Registration]
  cancelByManualCode: [registration: Registration, cancelCode: string]
  removeByHost: [registration: Registration]
}>()

const manualCancelTargetId = ref<string | null>(null)
const manualCancelCode = ref('')

function hasSavedCancelCode(registrationId: string): boolean {
  return Boolean(props.savedCancelCodes[registrationId])
}

function openManualCancel(registrationId: string): void {
  manualCancelTargetId.value = registrationId
  manualCancelCode.value = ''
}

function closeManualCancel(): void {
  manualCancelTargetId.value = null
  manualCancelCode.value = ''
}

function submitManualCancel(registration: Registration): void {
  const code = manualCancelCode.value.trim().toUpperCase()
  if (!code) {
    return
  }
  emit('cancelByManualCode', registration, code)
  closeManualCancel()
}
</script>

<template>
  <section class="rounded-3xl border border-warm-border bg-cream p-5 sm:p-6 shadow-xs space-y-4">
    <div class="flex items-center justify-between gap-2">
      <h2 class="text-base font-bold text-ink">
        跟團名單（{{ registrations.length }} 筆）
      </h2>
      <span
        v-if="isHostMode"
        class="inline-flex items-center rounded-full bg-sage-pale px-3 py-0.5 text-xs font-semibold text-sage-hover"
      >
        團主對帳模式已啟用
      </span>
    </div>

    <div
      v-if="registrations.length === 0"
      class="rounded-2xl border border-dashed border-warm-border bg-oat/70 px-4 py-10 text-center text-sm text-muted"
    >
      目前還沒有人跟團，快來搶頭香 +1 吧！
    </div>

    <ul
      v-else
      class="divide-y divide-warm-border/70"
    >
      <li
        v-for="(item, index) in registrations"
        :key="item.id"
        class="py-4 first:pt-1 last:pb-1 space-y-2.5"
      >
        <div class="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-3">
          <div class="space-y-1.5 min-w-0">
            <div class="flex flex-wrap items-center gap-2">
              <span
                class="inline-flex h-6 min-w-6 items-center justify-center rounded-full bg-sage text-cream px-1.5 text-[11px] font-bold"
              >
                {{ index + 1 }}
              </span>
              <span class="font-semibold text-ink">{{ item.participantName }}</span>
              <span
                class="inline-flex items-center rounded-full bg-sage-pale px-2.5 py-0.5 text-xs font-semibold text-sage-hover"
              >
                +{{ item.quantity }}
              </span>
              <span
                class="inline-flex items-center rounded-full px-2.5 py-0.5 text-xs font-medium"
                :class="
                  item.confirmed
                    ? 'bg-moss-bg text-moss ring-1 ring-inset ring-moss-border'
                    : 'bg-sage-mist/70 text-muted ring-1 ring-inset ring-warm-border'
                "
              >
                {{ item.confirmed ? '已確認' : '未確認' }}
              </span>
            </div>

            <p
              v-if="item.note"
              class="text-sm text-muted break-words pl-8"
            >
              備註：{{ item.note }}
            </p>
            <p class="text-xs text-subtle pl-8">
              報名時間：{{ formatDateTime(item.createdAt) }}
            </p>
          </div>

          <div class="flex flex-wrap items-center gap-2 shrink-0 pl-8 sm:pl-0">
            <!-- 團主操作：切換確認狀態與移除 -->
            <template v-if="isHostMode">
              <button
                type="button"
                class="rounded-full border px-3.5 py-1.5 text-xs font-semibold transition-colors cursor-pointer disabled:opacity-50"
                :class="
                  item.confirmed
                    ? 'border-warm-border bg-cream text-muted hover:bg-sage-mist/50'
                    : 'border-moss-border bg-moss-bg text-moss hover:bg-moss-border/60'
                "
                :disabled="busyRegistrationId === item.id"
                @click="emit('toggleConfirm', item)"
              >
                {{ item.confirmed ? '改為未確認' : '標記已確認' }}
              </button>
              <button
                type="button"
                class="rounded-full border border-terracotta-border bg-terracotta-bg px-3.5 py-1.5 text-xs font-semibold text-terracotta hover:bg-terracotta-border/60 transition-colors cursor-pointer disabled:opacity-50"
                :disabled="busyRegistrationId === item.id"
                @click="emit('removeByHost', item)"
              >
                移除
              </button>
            </template>

            <!-- 參加者操作：活動進行中可自行取消 -->
            <template v-else-if="activityStatus === 'OPEN'">
              <button
                v-if="hasSavedCancelCode(item.id)"
                type="button"
                class="rounded-full border border-terracotta-border bg-terracotta-bg px-3.5 py-1.5 text-xs font-semibold text-terracotta hover:bg-terracotta-border/60 transition-colors cursor-pointer disabled:opacity-50"
                :disabled="busyRegistrationId === item.id"
                @click="emit('cancelBySavedCode', item)"
              >
                取消 +1
              </button>
              <button
                v-else
                type="button"
                class="rounded-full border border-warm-border bg-cream px-3.5 py-1.5 text-xs font-medium text-muted hover:border-terracotta-border hover:text-terracotta transition-colors cursor-pointer disabled:opacity-50"
                :disabled="busyRegistrationId === item.id"
                @click="openManualCancel(item.id)"
              >
                輸入取消碼
              </button>
            </template>
          </div>
        </div>

        <!-- 手動輸入取消碼展開列 -->
        <form
          v-if="manualCancelTargetId === item.id"
          class="flex flex-col sm:flex-row items-stretch sm:items-center gap-2 rounded-2xl bg-oat/80 p-3 border border-warm-border"
          @submit.prevent="submitManualCancel(item)"
        >
          <input
            v-model="manualCancelCode"
            type="text"
            placeholder="請輸入 6 碼取消碼（如 A7B9C2）"
            class="flex-1 rounded-full border border-warm-border bg-cream px-3.5 py-1.5 text-xs uppercase tracking-wider text-ink focus:border-sage focus:outline-none"
          />
          <div class="flex items-center gap-2">
            <button
              type="submit"
              class="rounded-full bg-terracotta px-3.5 py-1.5 text-xs font-semibold text-cream hover:bg-terracotta-hover transition-colors cursor-pointer"
            >
              確認取消 +1
            </button>
            <button
              type="button"
              class="rounded-full border border-warm-border bg-cream px-3.5 py-1.5 text-xs font-medium text-muted hover:bg-sage-mist/50 transition-colors cursor-pointer"
              @click="closeManualCancel"
            >
              收合
            </button>
          </div>
        </form>
      </li>
    </ul>
  </section>
</template>
