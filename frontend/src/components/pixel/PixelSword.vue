<script setup lang="ts">
import { onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { drawSword, SWORD_H, SWORD_W } from '@/lib/sword3d'

/** The turning 3D sword. It leans with the mouse, and rests while off screen or when motion is reduced. */
const props = withDefaults(defineProps<{ animate?: boolean }>(), { animate: true })

const FRAME_MS = 1000 / 14
const canvas = ref<HTMLCanvasElement>()
let context: CanvasRenderingContext2D | null = null
let image: ImageData | undefined
let observer: IntersectionObserver | undefined
let visible = true
let frame: number | undefined
let last = 0
let time = 0
let lean = 0
let leanTarget = 0

function draw() {
  if (!context || !image) return
  // Slows down while the broad side faces the viewer, so the sword is recognisable most of the time.
  const roll = 0.35 + time * 0.9 - 0.42 * Math.sin(time * 1.8)
  drawSword(image, { roll, yaw: -0.3 + lean, pitch: -0.05, orbit: time * 1.1, lift: Math.round(Math.sin(time * 1.5) * 1.5) })
  context.putImageData(image, 0, 0)
}
function tick(now: number) {
  frame = requestAnimationFrame(tick)
  if (now - last < FRAME_MS) return
  time += Math.min(now - last, 100) / 1000
  last = now
  lean += (leanTarget - lean) * 0.25
  draw()
}
function update() {
  const still = window.matchMedia('(prefers-reduced-motion: reduce)').matches
  const run = props.animate && visible && !still
  if (run && frame === undefined) frame = requestAnimationFrame(tick)
  if (!run && frame !== undefined) {
    cancelAnimationFrame(frame)
    frame = undefined
  }
  if (!run) draw()
}
function onPointer(event: PointerEvent) {
  if (event.pointerType === 'mouse') leanTarget = (event.clientX / window.innerWidth - 0.5) * 0.7
}

onMounted(() => {
  context = canvas.value!.getContext('2d')
  image = context?.createImageData(SWORD_W, SWORD_H)
  draw()
  observer = new IntersectionObserver((entries) => {
    visible = !!entries.at(-1)?.isIntersecting
    update()
  })
  observer.observe(canvas.value!)
  window.addEventListener('pointermove', onPointer, { passive: true })
})
watch(() => props.animate, update)
onBeforeUnmount(() => {
  if (frame !== undefined) cancelAnimationFrame(frame)
  observer?.disconnect()
  window.removeEventListener('pointermove', onPointer)
})
</script>

<template>
  <canvas ref="canvas" class="sword" :width="SWORD_W" :height="SWORD_H" />
</template>

<style scoped>
.sword { display: block; width: 100%; height: auto; image-rendering: pixelated; user-select: none; }
</style>
