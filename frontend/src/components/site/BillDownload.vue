<script setup lang="ts">
import { ref } from 'vue'
import PixelIcon from '@/components/pixel/PixelIcon.vue'
import { saveFile } from '@/lib/download'
import { billNumber } from '@/lib/format'
import { t } from '@/lib/i18n'
import type { Bill } from '@/lib/types'

/** Downloads a bill. Its `name` is only for someone's own account: a project link can be passed on. */
const props = defineProps<{ bill: Bill; primary?: boolean }>()
const emit = defineEmits<{ done: [] }>()
const busy = ref(false)
const failed = ref(false)

async function download() {
  busy.value = true
  failed.value = false
  try {
    const { billPdf } = await import('@/lib/bill')
    saveFile(await billPdf(props.bill), `${billNumber(props.bill.payments[0]!.id)}.pdf`)
    emit('done')
  } catch {
    failed.value = true
  } finally {
    busy.value = false
  }
}
</script>

<template>
  <div class="bill">
    <button class="s-btn s-btn-sm" :class="{ 's-btn-primary': primary }" :disabled="busy" @click="download"><PixelIcon name="download" />{{ busy ? t('One moment…') : t('Download the bill') }}</button>
    <p v-if="failed" class="s-error" role="alert">{{ t('The bill could not be made. Please try again.') }}</p>
  </div>
</template>

<style scoped>
.bill .s-error { margin: .6rem 0 0; }
</style>
