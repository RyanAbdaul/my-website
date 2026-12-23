<script setup lang="ts">
import { computed } from 'vue'
import { PALETTE, spritePaths, spriteSize } from '@/lib/sprites'

/** Draws a sprite at `scale` screen pixels per art pixel; without a scale it fills its container's width. */
const props = defineProps<{ sprite: string[]; scale?: number }>()
const size = computed(() => spriteSize(props.sprite))
const paths = computed(() => spritePaths(props.sprite))
</script>

<template>
  <svg
    :viewBox="`0 0 ${size.width} ${size.height}`"
    :width="scale ? size.width * scale : undefined"
    :height="scale ? size.height * scale : undefined"
    shape-rendering="crispEdges" aria-hidden="true" focusable="false"
  >
    <path v-for="path in paths" :key="path.key" :d="path.d" :fill="PALETTE[path.key]" />
  </svg>
</template>

<style scoped>
svg { display: block; flex: none; }
</style>
