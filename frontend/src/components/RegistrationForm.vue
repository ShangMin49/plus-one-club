<script setup lang="ts">
import { computed, ref } from 'vue'
import type { CreateRegistrationRequest } from '@/types/api'

const props = defineProps<{
  disabled: boolean
  disabledReason?: string
  submitting: boolean
  errorMessage?: string | null
  remainingCapacity?: number | null
}>()

const emit = defineEmits<{
  submit: [payload: CreateRegistrationRequest]
}>()

const participantName = ref('')
const quantity = ref<number>(1)
const note = ref('')
const localValidationError = ref<string | null>(null)

const maxAllowed = computed(() => {
  if (props.remainingCapacity === null || props.remainingCapacity === undefined) {
    return undefined
  }
  return Math.max(1, props.remainingCapacity)
})

function handleSubmit(): void {
  localValidationError.value = null
  const trimmedName = participantName.value.trim()
  const trimmedNote = note.value.trim()

  if (!trimmedName) {
    localValidationError.value = '請輸入您的暱稱'
    return
  }
  if (trimmedName.length > 50) {
    localValidationError.value = '暱稱不可超過 50 字'
    return
  }
  if (!Number.isInteger(quantity.value) || quantity.value < 1) {
    localValidationError.value = '報名數量須為大於等於 1 的整數'
    return
  }
  if (trimmedNote.length > 255) {
    localValidationError.value = '備註不可超過 255 字'
    return
  }

  emit('submit', {
    participantName: trimmedName,
    quantity: quantity.value,
    note: trimmedNote.length > 0 ? trimmedNote : null,
  })
}

function resetForm(): void {
  participantName.value = ''
  quantity.value = 1
  note.value = ''
  localValidationError.value = null
}

defineExpose({ resetForm })
</script>

<template>
  <section class="rounded-2xl border border-slate-200 bg-white p-5 sm:p-6 shadow-xs space-y-4">
    <div class="flex items-center justify-between gap-2">
      <h2 class="text-base font-bold text-slate-900">我要 +1 報名</h2>
      <span
        v-if="remainingCapacity !== null && remainingCapacity !== undefined"
        class="text-xs font-medium"
        :class="remainingCapacity > 0 ? 'text-indigo-600' : 'text-rose-600'"
      >
        {{ remainingCapacity > 0 ? `剩餘名額：${remainingCapacity}` : '目前無剩餘名額' }}
      </span>
    </div>

    <div
      v-if="disabled"
      class="rounded-xl border border-slate-200 bg-slate-50 px-4 py-3 text-sm text-slate-600"
    >
      {{ disabledReason ?? '此活動目前無法報名。' }}
    </div>

    <form
      v-else
      class="space-y-4"
      novalidate
      @submit.prevent="handleSubmit"
    >
      <div class="grid grid-cols-1 sm:grid-cols-3 gap-4">
        <div class="sm:col-span-2">
          <label
            for="participant-name"
            class="block text-sm font-medium text-slate-700 mb-1"
          >
            參加者暱稱 <span class="text-rose-500">*</span>
          </label>
          <input
            id="participant-name"
            v-model="participantName"
            type="text"
            maxlength="50"
            placeholder="例如：小華"
            class="w-full rounded-lg border border-slate-300 px-3.5 py-2 text-sm text-slate-900 placeholder:text-slate-400 focus:border-indigo-500 focus:outline-none focus:ring-2 focus:ring-indigo-200"
            :disabled="submitting"
          />
        </div>

        <div>
          <label
            for="participant-quantity"
            class="block text-sm font-medium text-slate-700 mb-1"
          >
            數量 / 份數 <span class="text-rose-500">*</span>
          </label>
          <input
            id="participant-quantity"
            v-model.number="quantity"
            type="number"
            min="1"
            :max="maxAllowed"
            class="w-full rounded-lg border border-slate-300 px-3.5 py-2 text-sm text-slate-900 focus:border-indigo-500 focus:outline-none focus:ring-2 focus:ring-indigo-200"
            :disabled="submitting"
          />
        </div>
      </div>

      <div>
        <label
          for="participant-note"
          class="block text-sm font-medium text-slate-700 mb-1"
        >
          備註 / 點餐內容（選填）
        </label>
        <input
          id="participant-note"
          v-model="note"
          type="text"
          maxlength="255"
          placeholder="例如：四季春微糖去冰、素食、會晚 10 分鐘到"
          class="w-full rounded-lg border border-slate-300 px-3.5 py-2 text-sm text-slate-900 placeholder:text-slate-400 focus:border-indigo-500 focus:outline-none focus:ring-2 focus:ring-indigo-200"
          :disabled="submitting"
        />
      </div>

      <p
        v-if="localValidationError || errorMessage"
        class="rounded-lg border border-rose-200 bg-rose-50 px-3.5 py-2 text-sm text-rose-700"
        role="alert"
      >
        {{ localValidationError ?? errorMessage }}
      </p>

      <div class="flex justify-end">
        <button
          type="submit"
          class="w-full sm:w-auto rounded-lg bg-indigo-600 px-5 py-2.5 text-sm font-semibold text-white shadow-xs hover:bg-indigo-700 disabled:opacity-50 disabled:cursor-not-allowed transition-colors cursor-pointer"
          :disabled="submitting"
        >
          {{ submitting ? '送出中...' : '送出 +1 報名' }}
        </button>
      </div>
    </form>
  </section>
</template>
