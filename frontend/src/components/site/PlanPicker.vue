<script setup lang="ts">
import PixelSprite from '@/components/pixel/PixelSprite.vue'
import { price } from '@/lib/format'
import { t } from '@/lib/i18n'
import { MANAGED, PLAN_TEXTS, rack } from '@/lib/services'
import type { ServicePlan } from '@/lib/types'

/** The servers to choose from, small to big. */
defineProps<{
  plans: ServicePlan[]
  /** Shows what running it costs on top. */
  managed?: boolean
  /** The one a client already has. */
  current?: string | null
  /** The one that fits the chosen service. */
  recommended?: string | null
}>()
const plan = defineModel<string>({ required: true })
</script>

<template>
  <div class="plans" role="radiogroup" :aria-label="t('Choose a server')">
    <label v-for="(item, index) in plans" :key="item.code" class="s-card plan" :class="{ on: plan === item.code }">
      <input v-model="plan" type="radio" name="plan" :value="item.code" class="s-sr-only" />
      <span v-if="recommended === item.code" class="mark">{{ t('Recommended') }}</span>
      <PixelSprite :sprite="rack(index + 1)" :scale="4" />
      <span class="s-h3">{{ t(PLAN_TEXTS[item.code]?.name ?? item.code) }}</span>
      <span v-if="current === item.code" class="s-chip s-chip-ok">{{ t('You have this one') }}</span>
      <span class="cost"><b>{{ price(item.monthly) }}</b> {{ t('a month') }}</span>
      <span class="s-muted s-small">{{ t(PLAN_TEXTS[item.code]?.text ?? '') }}</span>
      <span class="specs s-small">
        <span>{{ t('{n} GB memory', { n: item.ramGb }) }}</span>
        <span>{{ t('{n} GB storage', { n: item.diskGb }) }}</span>
        <span>{{ t('{n} processor cores', { n: item.vcpu }) }}</span>
        <span v-if="managed && item.extras[MANAGED]" class="s-muted">{{ t('+ {price} a month for running it', { price: price(item.extras[MANAGED]) }) }}</span>
        <span v-if="item.setup && current !== item.code" class="s-muted">{{ t('+ {price} once to start the server', { price: price(item.setup) }) }}</span>
      </span>
    </label>
  </div>
</template>

<style scoped>
/* As many beside each other as fit, so it works in a narrow column too. */
.plans { display: grid; gap: 1.25rem; grid-template-columns: repeat(auto-fit, minmax(12.5rem, 1fr)); }
.plan { display: grid; align-content: start; justify-items: start; gap: .7rem; padding: 1.25rem 1rem 1.4rem; line-height: 1.5; cursor: var(--cursor-pointer); }
.plan:has(input:focus-visible) { outline: 3px solid var(--color-gold); outline-offset: 7px; }
.plan .s-h3 { margin-top: .5rem; }
.cost { font-family: var(--font-pixel); font-size: 1.25rem; line-height: 1; color: var(--color-muted-ink); }
.cost b { display: block; margin-bottom: .2rem; font-size: 2.3rem; font-weight: 600; color: var(--color-gold); white-space: nowrap; }
.specs { display: grid; gap: .2rem; padding-top: .7rem; width: 100%; border-top: 3px solid var(--color-tertiary); }
.plan { position: relative; }
.mark { position: absolute; top: 0; inset-inline-end: 0; padding: .2rem .7rem .3rem; background: var(--color-gold); color: #000; font-family: var(--font-pixel); font-weight: 600; font-size: 1.1rem; line-height: 1.1; }
.plan:hover { background: #321c68; }
.plan.on { --line-color: var(--color-gold); background: var(--color-surface-raised); }
@media (max-width: 560px) {
  .plans { grid-template-columns: 1fr; }
  .plan { grid-template-columns: auto 1fr; column-gap: 1.25rem; }
  .plan > svg { grid-row: 1 / 7; }
  .plan > :not(svg, input, .mark) { grid-column: 2; }
  .plan .s-h3 { margin-top: 0; }
}
</style>
