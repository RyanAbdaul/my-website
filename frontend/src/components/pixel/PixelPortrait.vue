<script setup lang="ts">
import { onBeforeUnmount, ref, watch } from 'vue'

/**
 * A photo that opens as chunky pixels and sharpens, once, into the real picture.
 * Cut-out photos stand free with a sticker outline; photos with a background get a frame.
 */
const props = defineProps<{ src: string; alt: string }>()
const emit = defineEmits<{ error: [] }>()

/** Art pixels across the picture at each step; the last step is followed by the photo itself. */
const STEPS = [12, 18, 28, 44, 72, 120]
const STEP_MS = 170

const canvas = ref<HTMLCanvasElement>()
const stage = ref<'loading' | 'pixels' | 'photo'>('loading')
const framed = ref(false)
let timer: ReturnType<typeof setTimeout> | undefined

function onLoad(event: Event) {
  const image = event.target as HTMLImageElement
  const context = canvas.value?.getContext('2d', { willReadFrequently: true })
  // The photo must always appear, so anything that prevents the effect goes straight to it.
  if (!context) return void (stage.value = 'photo')
  try {
    drawPixels(context, image, STEPS[0]!)
    framed.value = context.getImageData(0, 0, 1, 1).data[3]! > 200
  } catch {
    return void (stage.value = 'photo')
  }
  if (window.matchMedia('(prefers-reduced-motion: reduce)').matches) return void (stage.value = 'photo')
  stage.value = 'pixels'
  let step = 0
  const next = () => {
    step++
    if (step >= STEPS.length) return void (stage.value = 'photo')
    drawPixels(context, image, STEPS[step]!)
    timer = setTimeout(next, STEP_MS)
  }
  timer = setTimeout(next, STEP_MS * 2)
}

/** Draws the picture's centre square, like `object-fit: cover` does for the photo. */
function drawPixels(context: CanvasRenderingContext2D, image: HTMLImageElement, size: number) {
  const side = Math.min(image.naturalWidth, image.naturalHeight)
  context.canvas.width = context.canvas.height = size
  context.imageSmoothingQuality = 'high'
  context.drawImage(image, (image.naturalWidth - side) / 2, (image.naturalHeight - side) / 2, side, side, 0, 0, size, size)
  // Edge pixels are either there or not: half-transparent ones look blurry at this size.
  const pixels = context.getImageData(0, 0, size, size)
  for (let i = 3; i < pixels.data.length; i += 4) pixels.data[i] = pixels.data[i]! < 128 ? 0 : 255
  context.putImageData(pixels, 0, 0)
}

watch(() => props.src, () => {
  clearTimeout(timer)
  stage.value = 'loading'
})
onBeforeUnmount(() => clearTimeout(timer))
</script>

<template>
  <div class="portrait" :class="[stage, { framed }]">
    <img :key="src" :src="src" :alt="alt" width="500" height="500" fetchpriority="high" decoding="async" @load="onLoad" @error="emit('error')" />
    <canvas ref="canvas" aria-hidden="true" />
  </div>
</template>

<style scoped>
.portrait { position: relative; aspect-ratio: 1; filter: drop-shadow(4px 0 0 var(--color-ink)) drop-shadow(-4px 0 0 var(--color-ink)) drop-shadow(0 -4px 0 var(--color-ink)); }
.portrait.framed { filter: none; box-shadow: var(--outline); }
img, canvas { position: absolute; inset: 0; display: block; width: 100%; height: 100%; }
img { object-fit: cover; }
canvas { image-rendering: pixelated; visibility: hidden; }
.loading img, .pixels img { opacity: 0; }
.pixels canvas { visibility: visible; }
</style>
