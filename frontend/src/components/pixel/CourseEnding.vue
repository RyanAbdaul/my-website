<script setup lang="ts">
import { nextTick, onBeforeUnmount, onMounted, ref } from 'vue'
import { drawEnding, ENDING_FPS, PANEL_AT } from '@/lib/ending'
import { t } from '@/lib/i18n'
import { usePixelLoop } from '@/lib/pixelLoop'
import { FILM_W, STAGE_H } from '@/lib/stage'

/** The course is finished: a film on the whole screen, and then what to do with it. The slot holds the buttons. */
defineProps<{ title: string }>()
const emit = defineEmits<{ close: [] }>()

const still = window.matchMedia('(prefers-reduced-motion: reduce)').matches
const box = ref<HTMLElement>()
const panel = ref<HTMLElement>()
const canvas = ref<HTMLCanvasElement>()
/** On a phone held upright a dark copy of the film fills the rest. */
const around = ref<HTMLCanvasElement>()
const zoom = ref(4)
const done = ref(still)
let time = 0

async function finish() {
  if (done.value) return
  time = Math.max(time, PANEL_AT / ENDING_FPS)
  done.value = true
  await nextTick()
  panel.value?.querySelector<HTMLElement>('a, button')?.focus()
}
const { resize } = usePixelLoop(canvas, {
  width: FILM_W, height: STAGE_H, fps: ENDING_FPS,
  step: (seconds) => {
    time += seconds
    if (time * ENDING_FPS >= PANEL_AT) void finish()
  },
  draw: (image, motionless) => {
    drawEnding(image, motionless ? PANEL_AT : Math.floor(time * ENDING_FPS))
    const copy = around.value
    if (!copy) return
    if (copy.width !== image.width) copy.width = image.width
    copy.getContext('2d')?.putImageData(image, 0, 0)
  },
})
function fit() {
  zoom.value = Math.min(window.innerHeight / STAGE_H, window.innerWidth / FILM_W)
  resize(Math.max(FILM_W, Math.ceil(window.innerWidth / zoom.value - 0.01)), STAGE_H)
}
function onKey(event: KeyboardEvent) {
  if (event.key === 'Escape') {
    if (done.value) emit('close')
    else void finish()
  }
  if (event.key !== 'Tab' || !done.value) return
  // The page behind it can't be reached.
  const stops = [...panel.value!.querySelectorAll<HTMLElement>('a, button')]
  const edge = event.shiftKey ? stops[0] : stops.at(-1)
  if (document.activeElement === edge || !panel.value!.contains(document.activeElement)) {
    event.preventDefault()
    ;(event.shiftKey ? stops.at(-1) : stops[0])?.focus()
  }
}
let before: Element | null = null
onMounted(() => {
  before = document.activeElement
  fit()
  box.value?.focus()
  document.documentElement.style.overflow = 'hidden'
  window.addEventListener('resize', fit)
  window.addEventListener('keydown', onKey)
})
onBeforeUnmount(() => {
  document.documentElement.style.overflow = ''
  window.removeEventListener('resize', fit)
  window.removeEventListener('keydown', onKey)
  ;(before as HTMLElement | null)?.focus?.()
})
</script>

<template>
  <Teleport to="body">
    <div ref="box" class="film" role="dialog" aria-modal="true" :aria-label="t('You finished the course!')" tabindex="-1" @click="finish">
      <canvas ref="around" class="around" :height="STAGE_H" aria-hidden="true" />
      <canvas ref="canvas" class="picture" :style="{ height: `${zoom * STAGE_H}px` }" aria-hidden="true" />
      <button v-if="!done" type="button" class="s-btn s-btn-sm skip">{{ t('Skip') }}</button>
      <div v-else ref="panel" class="s-card panel" @click.stop>
        <h2 class="s-h2">{{ t('You finished the course!') }}</h2>
        <p class="name"><bdi>{{ title }}</bdi></p>
        <div class="row">
          <slot />
          <button type="button" class="s-btn" @click="emit('close')">{{ t('Close') }}</button>
        </div>
      </div>
    </div>
  </Teleport>
</template>

<style scoped>
.film { position: fixed; inset: 0; z-index: 1000; display: grid; place-items: center; overflow: hidden; background: #000; outline: none; }
canvas { display: block; image-rendering: pixelated; pointer-events: none; }
.around { position: absolute; inset: 0; width: 100%; height: 100%; object-fit: cover; filter: brightness(.35); }
.picture { position: relative; }
.skip { position: absolute; inset-inline-end: 1rem; bottom: 1rem; }
.panel { position: absolute; top: clamp(1rem, 6vh, 4rem); width: min(40rem, 100% - 2rem); box-sizing: border-box; padding: 1.25rem 1.5rem 1.5rem; text-align: center; animation: drop .4s steps(6); }
@keyframes drop { from { transform: translateY(-130%); } }
.name { margin: .6rem 0 0; color: var(--color-gold); font-family: var(--font-pixel); font-weight: 450; font-size: 1.5rem; line-height: 1.2; }
.row { display: flex; flex-wrap: wrap; justify-content: center; gap: .6rem; margin-top: 1.1rem; }
</style>
