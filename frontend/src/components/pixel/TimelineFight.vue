<script setup lang="ts">
import { onBeforeUnmount, onMounted, ref } from 'vue'
import { drawTrail, newTrail, stepTrail, TRAIL_FPS, TRAIL_W } from '@/lib/trailFight'

/**
 * Brings a timeline to life: its line fills with gold while the page scrolls, and the small boy walks along and fights
 * the bugs that climb up. It lies over the timeline next to it and changes nothing in it, so without this component
 * the timeline looks as it did. Visitors who prefer no motion see the plain timeline.
 */
const SCALE = 2
/** Room above the line, for him to stand on the first block, and below it, for the hole. */
const ABOVE = 64
const BELOW = 12
/** The height in the window he tries to stay at. */
const EYE_LEVEL = 0.55

const canvas = ref<HTMLCanvasElement>()
const filled = ref(0)
const moves = !window.matchMedia('(prefers-reduced-motion: reduce)').matches
let stop = () => {}

onMounted(() => {
  const list = canvas.value?.parentElement?.querySelector('ol')
  const context = canvas.value?.getContext('2d')
  if (!moves || !list || !context) return
  const blocks = [...list.querySelectorAll<HTMLElement>('.dot')]
  const art = (y: number) => (y + ABOVE) / SCALE
  const trail = newTrail(art(0))
  let image: ImageData
  let height = 0
  let request: number | undefined
  let last = 0

  const measure = () => {
    height = list.offsetHeight
    canvas.value!.width = TRAIL_W
    canvas.value!.height = Math.ceil((height + ABOVE + BELOW) / SCALE)
    image = context.createImageData(TRAIL_W, canvas.value!.height)
  }
  const tick = (now: number) => {
    request = requestAnimationFrame(tick)
    if (now - last < 1000 / TRAIL_FPS - 3) return
    last = now
    const { top } = list.getBoundingClientRect()
    const target = Math.min(height, Math.max(0, window.innerHeight * EYE_LEVEL - top))
    stepTrail(trail, art(target), art(height), Math.min(art(height), art(window.innerHeight - top + 20)))
    drawTrail(image, trail, art(height))
    context.putImageData(image, 0, 0)
    const reached = trail.feet * SCALE - ABOVE
    filled.value = Math.round(reached / 16) * 16
    for (const block of blocks) block.toggleAttribute('data-ahead', block.parentElement!.offsetTop - list.offsetTop > reached)
  }
  measure()
  const sizes = new ResizeObserver(measure)
  sizes.observe(list)
  const seen = new IntersectionObserver((entries) => {
    if (entries.at(-1)?.isIntersecting) request ??= requestAnimationFrame(tick)
    else if (request !== undefined) {
      cancelAnimationFrame(request)
      request = undefined
    }
  }, { rootMargin: '80px' })
  seen.observe(list)
  stop = () => {
    if (request !== undefined) cancelAnimationFrame(request)
    sizes.disconnect()
    seen.disconnect()
    for (const block of blocks) block.removeAttribute('data-ahead')
  }
})
onBeforeUnmount(() => stop())
</script>

<template>
  <template v-if="moves">
    <span class="filled" :style="{ height: `${filled}px` }" aria-hidden="true" />
    <canvas ref="canvas" class="fight" :style="{ top: `${-ABOVE}px`, width: `${TRAIL_W * SCALE}px` }" aria-hidden="true" />
  </template>
</template>

<style scoped>
.filled { position: absolute; top: 0; inset-inline-start: 7px; width: 6px; background: repeating-linear-gradient(var(--color-gold) 0 6px, transparent 6px 16px); }
.fight { position: absolute; z-index: 2; inset-inline-start: -20px; image-rendering: pixelated; pointer-events: none; }
</style>
<style>
/* A job he hasn't reached yet. */
.dot[data-ahead] { background: var(--color-secondary); box-shadow: 0 0 0 4px var(--color-line), 0 0 0 8px var(--color-canvas), inset 0 -4px 0 #2b1759; }
</style>
