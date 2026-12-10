<script setup lang="ts">
import { computed } from 'vue'
import { calcProgressPercent } from '@/utils/format'

const props = defineProps<{
  currentCount: number
  maxCapacity?: number | null
  confirmedCount?: number
}>()

const hasLimit = computed(
  () => props.maxCapacity !== null && props.maxCapacity !== undefined && props.maxCapacity > 0,
)
const percent = computed(() => calcProgressPercent(props.currentCount, props.maxCapacity))
const isFull = computed(() => hasLimit.value && props.currentCount >= (props.maxCapacity ?? 0))
</script>

<template>
  <div class="space-y-2">
    <div class="flex items-center justify-between text-xs">
      <span class="font-medium text-muted">
        目前報名
        <strong class="text-ink">{{ currentCount }}</strong>
        <template v-if="hasLimit"> / {{ maxCapacity }} 份</template>
        <template v-else> 份（無上限）</template>
      </span>
      <span
        v-if="confirmedCount !== undefined"
        class="text-moss font-semibold"
      >
        已確認 {{ confirmedCount }}
      </span>
      <span
        v-else-if="hasLimit"
        class="font-semibold"
        :class="isFull ? 'text-terracotta' : 'text-sage-hover'"
      >
        {{ isFull ? '已額滿' : `${percent}%` }}
      </span>
    </div>

    <div
      v-if="hasLimit"
      class="h-2.5 w-full overflow-hidden rounded-full bg-sage-mist"
      role="progressbar"
      :aria-valuenow="percent"
      aria-valuemin="0"
      aria-valuemax="100"
    >
      <div
        class="h-full rounded-full transition-all duration-300"
        :class="isFull ? 'bg-terracotta' : 'bg-sage'"
        :style="{ width: `${percent}%` }"
      />
    </div>
    <div
      v-else
      class="h-2.5 w-full overflow-hidden rounded-full bg-sage-pale"
    >
      <div
        class="h-full rounded-full bg-sage/85 transition-all duration-300"
        :style="{ width: currentCount > 0 ? '100%' : '0%' }"
      />
    </div>
  </div>
</template>
