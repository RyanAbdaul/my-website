<script setup lang="ts">
import { computed, onBeforeUnmount, ref, watch } from 'vue'
import { PHOTO_PLACE, type PhotoPlace } from '@/lib/types'

/**
 * A photo that opens as chunky pixels and sharpens, once, into the real picture.
 * Cut-out photos stand free with a sticker outline and are never cropped; photos with a background get a square frame.
 */
const props = defineProps<{ src: string; alt: string; place?: PhotoPlace }>()
const emit = defineEmits<{ error: [] }>()

const placed = computed(() => {
  const { size, x, y } = props.place ?? PHOTO_PLACE
  return { width: `${size}%`, height: `${size}%`, left: `${x - size / 2}%`, top: `${y - size}%` }
})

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
    framed.value = hasBackground(context, image)
    drawPixels(context, image, STEPS[0]!)
  } catch {
    return void (stage.value = 'photo')
  }
  if (window.matchMedia('(prefers-reduced-motion: reduce)').matches) return void (stage.value = 'photo')
  stage.value = 'pixels'
  let step = 0
  const next = () => {
    step++
    // The pixels stay until the photo can be painted, so there is never a gap between them.
    if (step >= STEPS.length) return void image.decode().catch(() => undefined).then(() => (stage.value = 'photo'))
    drawPixels(context, image, STEPS[step]!)
    timer = setTimeout(next, STEP_MS)
  }
  timer = setTimeout(next, STEP_MS * 2)
}

/** A cut-out photo has nothing in its corner. */
function hasBackground(context: CanvasRenderingContext2D, image: HTMLImageElement) {
  context.canvas.width = context.canvas.height = 12
  context.drawImage(image, 0, 0, 12, 12)
  return context.getImageData(0, 0, 1, 1).data[3]! > 200
}

/** Draws the picture the way the photo itself is shown: a framed one fills the square, a cut-out one stands in it whole. */
function drawPixels(context: CanvasRenderingContext2D, image: HTMLImageElement, size: number) {
  const [width, height] = [image.naturalWidth, image.naturalHeight]
  const side = framed.value ? Math.min(width, height) : Math.max(width, height)
  context.canvas.width = context.canvas.height = size
  context.imageSmoothingQuality = 'high'
  const scale = size / side
  context.drawImage(image, (size - width * scale) / 2, framed.value ? (size - height * scale) / 2 : size - height * scale, width * scale, height * scale)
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
    <div class="placed" :style="placed">
      <img :key="src" :src="src" :alt="alt" width="500" height="500" fetchpriority="high" decoding="sync" @load="onLoad" @error="emit('error')" />
      <canvas ref="canvas" aria-hidden="true" />
    </div>
  </div>
</template>

<style scoped>
.portrait { position: relative; aspect-ratio: 1; filter: drop-shadow(4px 0 0 var(--color-ink)) drop-shadow(-4px 0 0 var(--color-ink)) drop-shadow(0 -4px 0 var(--color-ink)); }
.portrait.framed { filter: none; }
.framed .placed { box-shadow: var(--outline); }
.placed { position: absolute; }
img, canvas { position: absolute; inset: 0; display: block; width: 100%; height: 100%; }
img { object-fit: contain; object-position: 50% 100%; }
.framed img { object-fit: cover; object-position: 50% 50%; }
canvas { image-rendering: pixelated; visibility: hidden; }
.loading img, .pixels img { opacity: 0; }
.pixels canvas { visibility: visible; }
</style>
