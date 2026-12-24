<script setup lang="ts">
import { computed } from 'vue'
import PixelIcon from '@/components/pixel/PixelIcon.vue'
import PixelMascot from '@/components/pixel/PixelMascot.vue'
import { key, t } from '@/lib/i18n'
import type { RequestStatus } from '@/lib/types'

/** How far a project is. The boy stands on the block where the work is now. */
const props = defineProps<{ status: RequestStatus }>()
const STEPS = [key('Received'), key('Agreed'), key('Building'), key('Your review'), key('Delivered')]
/** Index of the step being worked on; everything before it is finished. */
const NOW: Record<RequestStatus, number> = { NEW: 1, CONTACTED: 1, AGREED: 2, IN_PROGRESS: 2, REVIEW: 3, DONE: 4, DECLINED: 0 }
const now = computed(() => NOW[props.status])
const done = (index: number) => index < now.value || props.status === 'DONE'
</script>

<template>
  <ol class="steps">
    <li v-for="(step, index) in STEPS" :key="step" :class="{ done: done(index), now: index === now }" :aria-current="index === now ? 'step' : undefined">
      <span v-if="index === now" class="boy"><PixelMascot :key="status" :pose="status === 'DONE' ? 'cheer' : status === 'IN_PROGRESS' ? 'read' : 'stand'" :scale="4" /></span>
      <span class="block"><PixelIcon :name="done(index) ? 'check' : index === now ? 'hourglass' : 'lock'" /></span>
      <span class="label">{{ t(step) }}</span>
    </li>
  </ol>
</template>

<style scoped>
.steps { list-style: none; margin: 0; padding: 6.5rem 0 0; display: grid; grid-template-columns: repeat(5, 1fr); font-family: var(--font-pixel); font-weight: 450; font-size: 1.35rem; line-height: 1.1; color: var(--color-muted-ink); text-align: center; }
li { position: relative; display: grid; justify-items: center; align-content: start; gap: .9rem; }
li.done, li.now { color: var(--color-ink); }
.boy { position: absolute; bottom: calc(100% + 4px); left: 50%; transform: translateX(-50%); line-height: 0; }
li:has(.boy) .boy { bottom: auto; top: -5.35rem; }
.block { position: relative; z-index: 1; display: grid; place-items: center; width: 3rem; height: 3rem; background: var(--color-surface-raised); box-shadow: var(--outline), inset 0 -4px 0 #23124a; }
li.now .block { --line-color: var(--color-gold); color: var(--color-gold); }
li.done .block { --line-color: #000; background: var(--color-gold); box-shadow: var(--outline), inset 0 -4px 0 #c07a12; color: #000; }
li + li::before { content: ''; position: absolute; top: 1.35rem; inset-inline-end: calc(50% + 2rem); inset-inline-start: calc(-50% + 2rem); height: 6px; background: repeating-linear-gradient(90deg, #6d55a3 0 6px, transparent 6px 14px); }
li.done + li::before { background: repeating-linear-gradient(90deg, var(--color-gold) 0 6px, transparent 6px 14px); }
@media (max-width: 560px) {
  .steps { font-size: 1.1rem; }
  .block { width: 2.4rem; height: 2.4rem; }
  li + li::before { top: 1.05rem; inset-inline-end: calc(50% + 1.5rem); inset-inline-start: calc(-50% + 1.5rem); }
}
</style>
