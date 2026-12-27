<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { drawSmash, HEARTS, newSmash, SMASH_FPS, stepSmash, strike } from '@/lib/bugSmash'
import { t } from '@/lib/i18n'
import { usePixelLoop } from '@/lib/pixelLoop'
import { STAGE_H } from '@/lib/stage'
import PixelIcon from './PixelIcon.vue'

/** A small game for someone who got lost: tap left or right of him, or use the arrow keys. */
const BEST = 'bug-smash-best'
const box = ref<HTMLElement>()
const canvas = ref<HTMLCanvasElement>()
const zoom = ref(4)
const score = ref(0)
const hearts = ref(HEARTS)
const playing = ref(false)
const over = ref(false)
const best = ref(0)
try {
  best.value = Number(localStorage.getItem(BEST)) || 0
} catch {
  /* storage blocked: no best score */
}
let game = newSmash()

const { redraw, resize } = usePixelLoop(canvas, {
  width: 96, height: STAGE_H, fps: SMASH_FPS,
  // It is a game someone asked for, so it also runs for people who prefer less motion elsewhere; until then it stands still.
  step: (seconds) => {
    stepSmash(game, seconds, canvas.value!.width / 2)
    score.value = game.score
    hearts.value = game.hearts
    if (game.over && playing.value) finish()
  },
  draw: (image) => drawSmash(image, game),
})
function start() {
  game = newSmash(true)
  score.value = 0
  hearts.value = HEARTS
  playing.value = true
  over.value = false
  box.value?.focus()
}
function finish() {
  playing.value = false
  over.value = true
  if (score.value <= best.value) return
  best.value = score.value
  try {
    localStorage.setItem(BEST, String(best.value))
  } catch {
    /* storage blocked: it counts until the page closes */
  }
}
function onTap(event: PointerEvent) {
  if (!playing.value) return
  event.preventDefault()
  const { left, width } = box.value!.getBoundingClientRect()
  strike(game, event.clientX < left + width / 2 ? -1 : 1)
}
function onKey(event: KeyboardEvent) {
  if (!playing.value || (event.key !== 'ArrowLeft' && event.key !== 'ArrowRight')) return
  event.preventDefault()
  if (!event.repeat) strike(game, event.key === 'ArrowLeft' ? -1 : 1)
}
function fit() {
  zoom.value = Math.max(3, Math.min(5, Math.floor(box.value!.clientWidth / 150)))
  resize(Math.ceil(box.value!.clientWidth / zoom.value), STAGE_H)
  redraw()
}
let observer: ResizeObserver | undefined
onMounted(() => {
  fit()
  observer = new ResizeObserver(fit)
  observer.observe(box.value!)
})
onBeforeUnmount(() => observer?.disconnect())
const still = window.matchMedia('(prefers-reduced-motion: reduce)').matches
const words = computed(() => (over.value ? t('They got you! You smashed {score}.', { score: score.value }) : t('While you\'re here: smash some bugs?')))
</script>

<template>
  <div class="game">
    <div ref="box" class="stage" :class="{ playing }" tabindex="-1" role="group" :aria-label="t('Bug smashing game')" @pointerdown="onTap" @keydown="onKey">
      <canvas ref="canvas" :style="{ height: `${zoom * STAGE_H}px` }" aria-hidden="true" />
      <div v-if="playing || over" class="top">
        <span class="hearts" role="img" :aria-label="t('{hearts} hearts left', { hearts })"><i v-for="n in HEARTS" :key="n" :class="{ lost: n > hearts }" /></span>
        <b>{{ score }}</b>
      </div>
    </div>
    <div v-if="!still" class="ask">
      <p role="status">{{ playing ? t('Tap left or right of him, or use the arrow keys.') : words }}<span v-if="best && !playing" class="best">{{ t('Your best: {best}', { best }) }}</span></p>
      <button v-if="!playing" type="button" class="s-btn s-btn-primary" @click="start"><PixelIcon name="play" />{{ over ? t('Again') : t('Play the game') }}</button>
    </div>
  </div>
</template>

<style scoped>
/* Left is left in Arabic too: it is where the bug is. */
.stage { position: relative; direction: ltr; margin: var(--px); overflow: hidden; background: #190d33; box-shadow: var(--outline); outline: none; }
.stage.playing { touch-action: none; user-select: none; --line-color: var(--color-gold); }
canvas { display: block; image-rendering: pixelated; pointer-events: none; }
.top { position: absolute; inset: .6rem .8rem auto; display: flex; justify-content: space-between; align-items: center; font-family: var(--font-pixel); font-size: 2rem; line-height: 1; color: var(--color-gold); }
.hearts { display: flex; gap: 6px; }
.hearts i { width: 21px; height: 18px; background: #e5484d; clip-path: polygon(14% 0, 43% 0, 43% 17%, 57% 17%, 57% 0, 86% 0, 86% 17%, 100% 17%, 100% 50%, 86% 50%, 86% 67%, 71% 67%, 71% 83%, 57% 83%, 57% 100%, 43% 100%, 43% 83%, 29% 83%, 29% 67%, 14% 67%, 14% 50%, 0 50%, 0 17%, 14% 17%); }
.hearts i.lost { background: #46307a; }
.ask { display: grid; align-content: start; justify-items: center; gap: .75rem; min-height: 7.5rem; margin-top: 1.1rem; }
.best { margin-inline-start: .4em; }
.ask p { margin: 0; font-family: var(--font-pixel); font-weight: 450; font-size: 1.5rem; line-height: 1.2; text-align: center; text-wrap: balance; }
</style>
