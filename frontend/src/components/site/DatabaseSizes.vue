<script setup lang="ts">
import { t } from '@/lib/i18n'
import { NEON_SIZES } from '@/lib/services'

/** How big an external database is. */
defineProps<{ codes: string[] }>()
const size = defineModel<string>({ required: true })
</script>

<template>
  <div class="sizes" role="group" :aria-label="t('Storage')">
    <button v-for="item in NEON_SIZES.filter(({ code }) => codes.includes(code))" :key="item.code" type="button" class="s-chip" :aria-pressed="size === item.code" @click="size = item.code">{{ t('{n} GB', { n: item.gb }) }}</button>
  </div>
</template>

<style scoped>
.sizes { display: flex; flex-wrap: wrap; gap: .5rem; }
</style>
