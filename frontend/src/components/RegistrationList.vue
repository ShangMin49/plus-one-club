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
  <section class="rounded-2xl border border-slate-200 bg-white p-5 sm:p-6 shadow-xs space-y-4">
    <div class="flex items-center justify-between gap-2">
      <h2 class="text-base font-bold text-slate-900">
        跟團名單（{{ registrations.length }} 筆）
      </h2>
      <span
        v-if="isHostMode"
        class="inline-flex items-center rounded-full bg-indigo-50 px-2.5 py-0.5 text-xs font-medium text-indigo-700"
      >
        團主對帳模式已啟用
      </span>
    </div>

    <div
      v-if="registrations.length === 0"
      class="rounded-xl border border-dashed border-slate-200 bg-slate-50 px-4 py-10 text-center text-sm text-slate-500"
    >
      目前還沒有人跟團，快來搶頭香 +1 吧！
    </div>

    <ul
      v-else
      class="divide-y divide-slate-100"
    >
      <li
        v-for="(item, index) in registrations"
        :key="item.id"
        class="py-4 first:pt-1 last:pb-1 space-y-2.5"
      >
        <div class="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-3">
          <div class="space-y-1 min-w-0">
            <div class="flex flex-wrap items-center gap-2">
              <span class="text-xs font-mono text-slate-400">#{{ index + 1 }}</span>
              <span class="font-semibold text-slate-900">{{ item.participantName }}</span>
              <span
                class="inline-flex items-center rounded-md bg-indigo-50 px-2 py-0.5 text-xs font-semibold text-indigo-700"
              >
                +{{ item.quantity }}
              </span>
              <span
                class="inline-flex items-center rounded-full px-2.5 py-0.5 text-xs font-medium"
                :class="
                  item.confirmed
                    ? 'bg-emerald-50 text-emerald-700 ring-1 ring-inset ring-emerald-200'
                    : 'bg-slate-100 text-slate-600 ring-1 ring-inset ring-slate-200'
                "
              >
                {{ item.confirmed ? '已確認' : '未確認' }}
              </span>
            </div>

            <p
              v-if="item.note"
              class="text-sm text-slate-600 break-words"
            >
              備註：{{ item.note }}
            </p>
            <p class="text-xs text-slate-400">
              報名時間：{{ formatDateTime(item.createdAt) }}
            </p>
          </div>

          <div class="flex flex-wrap items-center gap-2 shrink-0">
            <!-- 團主操作：切換確認狀態與移除 -->
            <template v-if="isHostMode">
              <button
                type="button"
                class="rounded-lg border px-3 py-1.5 text-xs font-semibold transition-colors cursor-pointer disabled:opacity-50"
                :class="
                  item.confirmed
                    ? 'border-slate-300 bg-white text-slate-700 hover:bg-slate-50'
                    : 'border-emerald-300 bg-emerald-50 text-emerald-700 hover:bg-emerald-100'
                "
                :disabled="busyRegistrationId === item.id"
                @click="emit('toggleConfirm', item)"
              >
                {{ item.confirmed ? '改為未確認' : '標記已確認' }}
              </button>
              <button
                type="button"
                class="rounded-lg border border-rose-200 bg-rose-50 px-3 py-1.5 text-xs font-semibold text-rose-700 hover:bg-rose-100 transition-colors cursor-pointer disabled:opacity-50"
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
                class="rounded-lg border border-rose-200 bg-rose-50 px-3 py-1.5 text-xs font-semibold text-rose-700 hover:bg-rose-100 transition-colors cursor-pointer disabled:opacity-50"
                :disabled="busyRegistrationId === item.id"
                @click="emit('cancelBySavedCode', item)"
              >
                取消 +1
              </button>
              <button
                v-else
                type="button"
                class="rounded-lg border border-slate-200 bg-white px-3 py-1.5 text-xs font-medium text-slate-600 hover:border-rose-300 hover:text-rose-700 transition-colors cursor-pointer disabled:opacity-50"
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
          class="flex flex-col sm:flex-row items-stretch sm:items-center gap-2 rounded-xl bg-slate-50 p-3 border border-slate-200"
          @submit.prevent="submitManualCancel(item)"
        >
          <input
            v-model="manualCancelCode"
            type="text"
            placeholder="請輸入 6 碼取消碼（如 A7B9C2）"
            class="flex-1 rounded-lg border border-slate-300 bg-white px-3 py-1.5 text-xs uppercase tracking-wider text-slate-900 focus:border-indigo-500 focus:outline-none"
          />
          <div class="flex items-center gap-2">
            <button
              type="submit"
              class="rounded-lg bg-rose-600 px-3 py-1.5 text-xs font-semibold text-white hover:bg-rose-700 transition-colors cursor-pointer"
            >
              確認取消 +1
            </button>
            <button
              type="button"
              class="rounded-lg border border-slate-300 bg-white px-3 py-1.5 text-xs font-medium text-slate-600 hover:bg-slate-100 transition-colors cursor-pointer"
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
