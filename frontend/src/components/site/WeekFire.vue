<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import PixelMascot from '@/components/pixel/PixelMascot.vue'
import { api } from '@/lib/api'
import { FIRE_FPS, FIRE_H, FIRE_W, levelOf, newFire } from '@/lib/campfire'
import { plural, t } from '@/lib/i18n'
import { usePixelLoop } from '@/lib/pixelLoop'
import type { LearningWeek } from '@/lib/types'

/** The week as a campfire: it grows with every video and answer. Nothing is lost by missing a day. */
const week = ref<LearningWeek | null>(null)
const failed = ref(false)
const problem = ref('')
onMounted(() => api<LearningWeek>('/learning/week').then((found) => (week.value = found)).catch(() => (failed.value = true)))

const done = computed(() => (week.value ? week.value.videos + week.value.answers : 0))
const level = computed(() => (week.value ? levelOf(done.value, week.value.goal) : 0))
const reached = computed(() => !!week.value && done.value >= week.value.goal)

const canvas = ref<HTMLCanvasElement>()
const fire = newFire()
let warm = false
usePixelLoop(canvas, {
  width: FIRE_W, height: FIRE_H, fps: FIRE_FPS,
  step: () => fire.step(level.value),
  draw: (image, still) => {
    // One good picture for people who prefer no motion.
    if (still && !warm) for (let n = 0; n < 60; n++) fire.step(level.value)
    warm = still
    fire.draw(image)
  },
})

const words = computed(() => {
  if (reached.value) return t('You reached your goal this week. Look at it burn!')
  return done.value ? t('Every video you finish and every answer you send feeds the fire.') : t('Finish one video and the fire starts. A missed day never puts it out.')
})
let timer: ReturnType<typeof setTimeout> | undefined
/** Saved a moment after the last click. */
function change(by: number) {
  if (!week.value) return
  const before = week.value.goal
  week.value.goal = Math.min(50, Math.max(1, before + by))
  clearTimeout(timer)
  timer = setTimeout(async () => {
    try {
      await api('/learning/week', { method: 'PUT', body: JSON.stringify({ goal: week.value!.goal }) })
      problem.value = ''
    } catch (reason) {
      problem.value = reason instanceof Error ? reason.message : t('Could not save.')
    }
  }, 600)
}
</script>

<template>
  <section v-if="!failed" class="s-card week" :aria-label="t('This week')">
    <div class="camp" aria-hidden="true">
      <div class="s-ground floor" />
      <canvas ref="canvas" class="fire" :width="FIRE_W" :height="FIRE_H" />
      <PixelMascot class="boy" :pose="reached ? 'cheer' : 'read'" :scale="3" />
    </div>
    <div class="text">
      <h2 class="s-h3">{{ t('This week') }}</h2>
      <p v-if="week" class="count"><b>{{ done }}</b> {{ t('of {goal}', { goal: week.goal }) }}</p>
      <div v-else class="s-skeleton" style="height: 2.5rem; width: 8rem; margin-top: .6rem" />
      <p class="s-muted">{{ words }}</p>
      <div v-if="week" class="goal">
        <span class="s-small s-muted">{{ t('My goal for a week') }}</span>
        <button type="button" class="s-btn s-btn-sm" :disabled="week.goal <= 1" :aria-label="t('Lower the goal')" @click="change(-1)">−</button>
        <b aria-live="polite">{{ week.goal }}</b>
        <button type="button" class="s-btn s-btn-sm" :disabled="week.goal >= 50" :aria-label="t('Raise the goal')" @click="change(1)">+</button>
        <span v-if="week.total" class="s-small s-muted total">{{ t('{things} done since you started', { things: plural(week.total, 'thing') }) }}</span>
      </div>
      <p v-if="problem" class="s-error" role="alert">{{ problem }}</p>
    </div>
  </section>
</template>

<style scoped>
.week { display: grid; grid-template-columns: 19rem 1fr; }
.camp { position: relative; min-height: 14rem; overflow: hidden; border-inline-end: 4px solid var(--color-line); background: url('@/assets/pixel/sky.png') left 30% bottom 40px / 1280px 380px; image-rendering: pixelated; }
.floor { position: absolute; inset: auto 0 0; height: 40px; }
.fire { position: absolute; bottom: 36px; inset-inline-start: 7.6rem; width: 160px; height: 176px; image-rendering: pixelated; }
.boy { position: absolute; bottom: 40px; inset-inline-start: 1.6rem; }
.text { align-self: center; padding: 1.4rem clamp(1.15rem, 2.5vw, 2rem) 1.6rem; }
.text p { margin: .5rem 0 0; line-height: 1.55; }
.count { font-family: var(--font-pixel); font-size: 1.7rem; line-height: 1; }
.count b { color: var(--color-gold); font-size: 3.2rem; font-weight: 600; }
.goal { display: flex; flex-wrap: wrap; align-items: center; gap: .4rem .6rem; margin-top: 1rem; }
.goal b { min-width: 2ch; text-align: center; font-family: var(--font-pixel); font-size: 1.6rem; line-height: 1; }
.total { margin-inline-start: auto; }
@media (max-width: 760px) { .week { grid-template-columns: 1fr; } .camp { min-height: 13rem; border-inline-end: 0; border-bottom: 4px solid var(--color-line); } .total { margin-inline-start: 0; flex-basis: 100%; } }
</style>
