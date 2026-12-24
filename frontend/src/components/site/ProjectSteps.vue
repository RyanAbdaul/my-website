<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import PixelIcon from '@/components/pixel/PixelIcon.vue'
import PixelMascot from '@/components/pixel/PixelMascot.vue'
import { key, t } from '@/lib/i18n'
import type { RequestStatus } from '@/lib/types'

/** How far a project is. The boy stands on the block where the work is now, and says what was finished last. */
const props = defineProps<{ status: RequestStatus; onHold?: boolean; say?: string }>()
const STEPS = [key('Received'), key('Agreed'), key('Building'), key('Your review'), key('Delivered')]
/** Index of the step being worked on; everything before it is finished. */
const NOW: Record<RequestStatus, number> = { NEW: 1, CONTACTED: 1, AGREED: 2, IN_PROGRESS: 2, REVIEW: 3, DONE: 4, DECLINED: 0 }
const now = computed(() => NOW[props.status])
const done = (index: number) => index < now.value || props.status === 'DONE'
/** Something was finished while they were watching. */
const news = ref(false)
watch(() => props.say, (text) => (news.value = !!text))
const pose = computed(() => (props.onHold ? 'stand' : props.status === 'DONE' || news.value ? 'cheer' : props.status === 'IN_PROGRESS' ? 'read' : 'stand'))
</script>

<template>
  <div class="progress">
    <div class="said" aria-live="polite" :style="{ '--at': now * 2 + 1 }"><p v-if="say" :key="say" class="bubble"><bdi>{{ say }}</bdi></p></div>
    <ol class="steps">
    <li v-for="(step, index) in STEPS" :key="step" :class="{ done: done(index), now: index === now }" :aria-current="index === now ? 'step' : undefined">
      <span v-if="index === now" class="boy"><PixelMascot :key="status + pose" :pose="pose" :scale="4" :quiet="!!say" /></span>
      <span class="block"><PixelIcon :name="done(index) ? 'check' : index === now ? (onHold ? 'pause' : 'hourglass') : 'lock'" /></span>
      <span class="label">{{ t(step) }}</span>
    </li>
  </ol>
  </div>
</template>

<style scoped>
.progress { width: 100%; }
/* The space on both sides is shared out like the steps are, so the tail always ends up right above his head. */
.said { display: flex; margin: 0 3px; }
.said::before { content: ''; flex: var(--at) 0 0; }
.said::after { content: ''; flex: calc(10 - var(--at)) 0 0; }
.bubble { --px: 3px; --tail: calc(var(--at) * 10%); position: relative; box-sizing: border-box; min-width: 7rem; max-width: min(24rem, 100%); margin: 3px 0 0; padding: .6rem 1rem .75rem; background: #f2ecff; color: #2b1759; box-shadow: var(--outline); font-family: var(--font-pixel); font-weight: 500; font-size: 1.5rem; line-height: 1.15; text-align: center; text-wrap: balance; overflow-wrap: anywhere; animation: pop .3s steps(4); }
.bubble::before, .bubble::after { content: ''; position: absolute; inset-inline-start: var(--tail); margin-inline-start: -3px; }
.bubble::before { bottom: -12px; width: 6px; height: 12px; background: #000; box-shadow: -6px -3px 0 #000, 6px -3px 0 #000; }
.bubble::after { bottom: -6px; width: 6px; height: 9px; background: #f2ecff; box-shadow: -3px -3px 0 #f2ecff, 3px -3px 0 #f2ecff; }
@keyframes pop { from { transform: scale(.6); } }
@media (prefers-reduced-motion: reduce) { .bubble { animation: none; } }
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
