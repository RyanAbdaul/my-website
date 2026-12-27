<script setup lang="ts">
import { computed } from 'vue'
import { MONSTERS } from '@/lib/monsters'
import { monsterPaths } from '@/lib/worldArt'

/** One of the monsters, breathing. With an `ink` only its shape shows. Decorative. */
const props = withDefaults(defineProps<{ monster: number; scale?: number; ink?: string; still?: boolean }>(), { scale: 2 })
const art = computed(() => MONSTERS[props.monster]!.frames[0])
const size = computed(() => ({ width: art.value[0]!.length, height: art.value.length }))
const frames = computed(() => (props.still || props.ink ? [0] as const : [0, 1] as const).map((frame) => monsterPaths(props.monster, frame, props.ink)))
</script>

<template>
  <svg :viewBox="`0 0 ${size.width} ${size.height}`" :width="size.width * scale" :height="size.height * scale" shape-rendering="crispEdges" aria-hidden="true" focusable="false">
    <g v-for="(paths, frame) in frames" :key="frame" :class="{ [`frame${frame}`]: frames.length > 1 }"><path v-for="path in paths" :key="path.key" :d="path.d" :fill="path.fill" /></g>
  </svg>
</template>

<style scoped>
svg { display: block; flex: none; }
.frame0 { animation: first .9s step-end infinite; }
.frame1 { animation: second .9s step-end infinite; }
@keyframes first { 0% { visibility: visible; } 50% { visibility: hidden; } }
@keyframes second { 0% { visibility: hidden; } 50% { visibility: visible; } }
@media (prefers-reduced-motion: reduce) { .frame0 { animation: none; } .frame1 { animation: none; visibility: hidden; } }
</style>
