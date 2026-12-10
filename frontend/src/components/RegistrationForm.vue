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
  <section class="rounded-3xl border border-warm-border bg-cream p-5 sm:p-6 shadow-xs space-y-4">
    <div class="flex items-center justify-between gap-2">
      <h2 class="text-base font-bold text-ink">我要 +1 報名</h2>
      <span
        v-if="remainingCapacity !== null && remainingCapacity !== undefined"
        class="inline-flex items-center rounded-full px-3 py-0.5 text-xs font-semibold"
        :class="
          remainingCapacity > 0
            ? 'bg-sage-pale text-sage-hover'
            : 'bg-terracotta-bg text-terracotta'
        "
      >
        {{ remainingCapacity > 0 ? `剩餘名額：${remainingCapacity}` : '目前無剩餘名額' }}
      </span>
    </div>

    <div
      v-if="disabled"
      class="rounded-2xl border border-warm-border bg-sage-mist/45 px-4 py-3.5 text-sm text-muted"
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
            class="block text-sm font-medium text-ink mb-1.5"
          >
            參加者暱稱 <span class="text-terracotta">*</span>
          </label>
          <input
            id="participant-name"
            v-model="participantName"
            type="text"
            maxlength="50"
            placeholder="例如：小華"
            class="w-full rounded-2xl border border-warm-border bg-oat/50 px-4 py-2.5 text-sm text-ink placeholder:text-subtle focus:bg-cream focus:border-sage focus:outline-none focus:ring-2 focus:ring-sage-soft/50 transition-colors"
            :disabled="submitting"
          />
        </div>

        <div>
          <label
            for="participant-quantity"
            class="block text-sm font-medium text-ink mb-1.5"
          >
            數量 / 份數 <span class="text-terracotta">*</span>
          </label>
          <input
            id="participant-quantity"
            v-model.number="quantity"
            type="number"
            min="1"
            :max="maxAllowed"
            class="w-full rounded-2xl border border-warm-border bg-oat/50 px-4 py-2.5 text-sm text-ink focus:bg-cream focus:border-sage focus:outline-none focus:ring-2 focus:ring-sage-soft/50 transition-colors"
            :disabled="submitting"
          />
        </div>
      </div>

      <div>
        <label
          for="participant-note"
          class="block text-sm font-medium text-ink mb-1.5"
        >
          備註 / 點餐內容（選填）
        </label>
        <input
          id="participant-note"
          v-model="note"
          type="text"
          maxlength="255"
          placeholder="例如：四季春微糖去冰、素食、會晚 10 分鐘到"
          class="w-full rounded-2xl border border-warm-border bg-oat/50 px-4 py-2.5 text-sm text-ink placeholder:text-subtle focus:bg-cream focus:border-sage focus:outline-none focus:ring-2 focus:ring-sage-soft/50 transition-colors"
          :disabled="submitting"
        />
      </div>

      <p
        v-if="localValidationError || errorMessage"
        class="rounded-2xl border border-terracotta-border bg-terracotta-bg px-4 py-2.5 text-sm text-terracotta"
        role="alert"
      >
        {{ localValidationError ?? errorMessage }}
      </p>

      <div class="flex justify-end">
        <button
          type="submit"
          class="w-full sm:w-auto rounded-full bg-sage px-6 py-2.5 text-sm font-semibold text-cream shadow-xs hover:bg-sage-hover disabled:opacity-50 disabled:cursor-not-allowed transition-colors cursor-pointer"
          :disabled="submitting"
        >
          {{ submitting ? '送出中...' : '送出 +1 報名' }}
        </button>
      </div>
    </form>
  </section>
</template>
