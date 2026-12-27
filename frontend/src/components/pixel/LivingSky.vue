<script setup lang="ts">
import { onBeforeUnmount, onMounted, ref } from 'vue'
import { lang } from '@/lib/i18n'
import { usePixelLoop } from '@/lib/pixelLoop'
import { drawSky, lightAt, paintSky, SKY_FPS } from '@/lib/sky'

/** Fills its place with the sky of the visitor's own time of day. Decorative. */
const PIXEL = 4
const canvas = ref<HTMLCanvasElement>()
let time = 0
let still = new Uint8ClampedArray()
let painted = ''

const hourNow = () => {
  const now = new Date()
  return now.getHours() + now.getMinutes() / 60
}
const { resize } = usePixelLoop(canvas, {
  width: 1, height: 1, fps: SKY_FPS,
  step: (seconds) => (time += seconds),
  draw: (image) => {
    const { width, height } = image
    const hour = hourNow()
    // The colours move so slowly that a new picture every few minutes is enough.
    const wanted = `${width} ${height} ${Math.floor(hour * 12)}`
    if (wanted !== painted) {
      still = paintSky(width, height, hour)
      painted = wanted
    }
    // The sun and moon keep away from the text: they pass over the big character, or on a phone stand beside his head.
    const phone = width * PIXEL <= 860
    const side = lightAt(hour).along < 0.5 ? 0.1 : 0.9
    const [from, to] = phone ? [side, side] : [0.58, 0.95]
    const place = lang.value === 'ar' ? { from: 1 - to, to: 1 - from } : { from, to }
    drawSky(image.data, still, { width, height, hour, time, ...place, ...(phone ? { top: 0.57, bottom: 0.66, floor: 0.77 } : { top: 0.08, bottom: 0.3, floor: 0.94 }) })
  },
})
let observer: ResizeObserver | undefined
onMounted(() => {
  const box = canvas.value!.parentElement!
  const fit = () => resize(Math.ceil(box.clientWidth / PIXEL), Math.ceil(canvas.value!.clientHeight / PIXEL))
  fit()
  observer = new ResizeObserver(fit)
  observer.observe(box)
})
onBeforeUnmount(() => observer?.disconnect())
</script>

<template>
  <canvas ref="canvas" class="sky" aria-hidden="true" />
</template>

<style scoped>
.sky { position: absolute; inset: 0; width: 100%; height: 100%; image-rendering: pixelated; pointer-events: none; }
</style>
