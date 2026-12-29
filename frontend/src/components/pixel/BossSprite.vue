<script setup lang="ts">
import { computed } from 'vue'
import { artOf } from '@/lib/bosses'
import { spritePaths } from '@/lib/sprites'

/** One of the bosses, breathing. With an `ink` only its shape shows. Without a scale it fills its container's width. Decorative. */
const props = defineProps<{ boss: string; scale?: number; ink?: string; still?: boolean }>()
const art = computed(() => artOf(props.boss))
const size = computed(() => ({ width: art.value.frames[0][0]!.length, height: art.value.frames[0].length }))
/** In one colour the letters don't matter, so there is one path instead of twenty. */
const frames = computed(() => (props.still || props.ink ? [art.value.frames[0]] : art.value.frames).map((lines) =>
  spritePaths(props.ink ? lines.map((line) => line.replace(/[^.]/g, 'K')) : lines).map(({ key, d }) => ({ key, d, fill: props.ink ?? art.value.swap[key]! }))))
</script>

<template>
  <svg :viewBox="`0 0 ${size.width} ${size.height}`" :width="scale ? size.width * scale : undefined" :height="scale ? size.height * scale : undefined" shape-rendering="crispEdges" aria-hidden="true" focusable="false">
    <g v-for="(paths, frame) in frames" :key="frame" :class="{ [`frame${frame}`]: frames.length > 1 }"><path v-for="path in paths" :key="path.key" :d="path.d" :fill="path.fill" /></g>
  </svg>
</template>

<style scoped>
svg { display: block; flex: none; max-width: 100%; }
.frame0 { animation: first 1.2s step-end infinite; }
.frame1 { animation: second 1.2s step-end infinite; }
@keyframes first { 0% { visibility: visible; } 50% { visibility: hidden; } }
@keyframes second { 0% { visibility: hidden; } 50% { visibility: visible; } }
@media (prefers-reduced-motion: reduce) { .frame0 { animation: none; } .frame1 { animation: none; visibility: hidden; } }
</style>
