<script setup lang="ts">
import { MASCOT, type MascotPose } from '@/lib/sprites'
import PixelSprite from './PixelSprite.vue'

/** The academy's boy as a small sprite. Decorative, so hidden from screen readers. */
withDefaults(defineProps<{ pose?: MascotPose; scale?: number }>(), { pose: 'stand', scale: 4 })
</script>

<template>
  <span class="mascot" :class="pose" aria-hidden="true">
    <PixelSprite :sprite="MASCOT[pose].open" :scale="scale" />
    <PixelSprite class="blink" :sprite="MASCOT[pose].shut" :scale="scale" />
  </span>
</template>

<style scoped>
.mascot { position: relative; display: inline-block; line-height: 0; pointer-events: none; }
.blink { position: absolute; inset: 0; opacity: 0; animation: blink 4.6s step-end infinite; }
@keyframes blink { 0%, 100% { opacity: 0; } 94% { opacity: 1; } 97% { opacity: 0; } }
.cheer { animation: hop .5s steps(4) 3; }
@keyframes hop { 50% { transform: translateY(-12px); } }
@media (prefers-reduced-motion: reduce) { .blink, .cheer { animation: none; } }
</style>
