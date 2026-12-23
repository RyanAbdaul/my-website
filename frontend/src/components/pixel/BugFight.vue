<script setup lang="ts">
import { ref } from 'vue'
import { drawFight, FIGHT_FPS, FIGHT_H, FIGHT_STILL, FIGHT_W } from '@/lib/bugFight'
import { usePixelLoop } from '@/lib/pixelLoop'

/** The small boy fighting off bugs. Decorative; its bottom edge is the ground he stands on. */
const canvas = ref<HTMLCanvasElement>()
let time = 0
usePixelLoop(canvas, {
  width: FIGHT_W,
  height: FIGHT_H,
  fps: FIGHT_FPS,
  step: (seconds) => (time += seconds),
  draw: (image, still) => drawFight(image, still ? FIGHT_STILL : Math.floor(time * FIGHT_FPS)),
})
</script>

<template>
  <canvas ref="canvas" class="fight" :width="FIGHT_W" :height="FIGHT_H" aria-hidden="true" />
</template>

<style scoped>
.fight { display: block; height: auto; image-rendering: pixelated; pointer-events: none; }
</style>
