<script setup lang="ts">
import { computed } from 'vue'
import { price } from '@/lib/format'
import { key, t } from '@/lib/i18n'
import { lineName, total } from '@/lib/services'
import type { PriceLine, PricePeriod } from '@/lib/types'

/** The chosen plan and extras on a paper receipt, grouped by how often they are paid. */
const props = defineProps<{ lines: PriceLine[]; currency?: string }>()
const GROUPS: { period: PricePeriod; title: string }[] = [
  { period: 'MONTH', title: key('Every month') },
  { period: 'ONCE', title: key('Once') },
  { period: 'YEAR', title: key('Every year') },
]
const groups = computed(() => GROUPS.map((group) => ({ ...group, lines: props.lines.filter((line) => line.period === group.period), sum: total(props.lines, group.period) })).filter((group) => group.lines.length))
</script>

<template>
  <div class="receipt">
    <section v-for="group in groups" :key="group.period">
      <div class="sum"><b>{{ t(group.title) }}</b><b>{{ price(group.sum, currency) }}</b></div>
      <div v-for="line in group.lines" :key="line.code + line.en" class="line"><span dir="auto">{{ lineName(line) }}</span><span class="egp">{{ price(line.egp, currency) }}</span></div>
    </section>
    <div class="sum first" aria-live="polite"><b>{{ t('First payment') }}</b><b>{{ price(total(lines), currency) }}</b></div>
  </div>
</template>

<style scoped>
/* Paper, torn at the bottom in steps. */
.receipt { margin: 4px 4px 14px; padding: 1.25rem 1.15rem 1.4rem; background: #f2ecff; color: #2b1759; box-shadow: 0 -4px 0 #000, -4px 0 0 #000, 4px 0 0 #000; position: relative; }
.receipt::after { content: ''; position: absolute; inset: 100% -4px auto; height: 12px; background: repeating-linear-gradient(90deg, #f2ecff 0 12px, transparent 12px 24px); }
section { padding-bottom: .9rem; margin-bottom: .9rem; border-bottom: 3px dashed #b9a7dd; }
.sum, .line { display: flex; justify-content: space-between; gap: 1rem; }
.sum { font-family: var(--font-pixel); font-size: 1.5rem; line-height: 1.1; }
.sum b { font-weight: 600; }
.line { margin-top: .45rem; font-size: .92rem; line-height: 1.4; color: #56427f; }
.egp { white-space: nowrap; }
.first { font-size: 1.85rem; }
</style>
