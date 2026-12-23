<script setup lang="ts">
import { onBeforeUnmount, onMounted, ref } from 'vue'
import { usePixelLoop } from '@/lib/pixelLoop'
import { drawSword, SWORD_H, SWORD_W } from '@/lib/sword3d'

/** The turning 3D sword. It leans with the mouse. */
const props = withDefaults(defineProps<{ animate?: boolean }>(), { animate: true })

const canvas = ref<HTMLCanvasElement>()
let time = 0
let lean = 0
let leanTarget = 0

usePixelLoop(canvas, {
  width: SWORD_W,
  height: SWORD_H,
  fps: 14,
  animate: () => props.animate,
  step: (seconds) => {
    time += seconds
    lean += (leanTarget - lean) * 0.25
  },
  draw: (image) => {
    // Slows down while the broad side faces the viewer, so the sword is recognisable most of the time.
    const roll = 0.35 + time * 0.9 - 0.42 * Math.sin(time * 1.8)
    drawSword(image, { roll, yaw: -0.3 + lean, pitch: -0.05, orbit: time * 1.1, lift: Math.round(Math.sin(time * 1.5) * 1.5) })
  },
})

function onPointer(event: PointerEvent) {
  if (event.pointerType === 'mouse') leanTarget = (event.clientX / window.innerWidth - 0.5) * 0.7
}
onMounted(() => window.addEventListener('pointermove', onPointer, { passive: true }))
onBeforeUnmount(() => window.removeEventListener('pointermove', onPointer))
</script>

<template>
  <canvas ref="canvas" class="sword" :width="SWORD_W" :height="SWORD_H" />
</template>

<style scoped>
.sword { display: block; width: 100%; height: auto; image-rendering: pixelated; user-select: none; }
</style>
